package com.mycompany.sinar_mart.service;

import com.mycompany.sinar_mart.config.DatabaseConfig;
import com.mycompany.sinar_mart.config.SessionManager;
import com.mycompany.sinar_mart.dao.AuditLogDAO;
import com.mycompany.sinar_mart.dao.BarangDAO;
import com.mycompany.sinar_mart.dao.PemasokDAO;
import com.mycompany.sinar_mart.dao.PengadaanDAO;
import com.mycompany.sinar_mart.model.*;
import java.sql.*;
import java.time.LocalDate;
import java.util.List;

/**
 * Service Pengadaan Barang Masuk & Portal Pemasok (P2, Bukti Kejadian 3, Skenario 9-13, 30-31).
 */
public class PengadaanService {

    private final PengadaanDAO pengadaanDAO = new PengadaanDAO();
    private final PemasokDAO pemasokDAO = new PemasokDAO();
    private final BarangDAO barangDAO = new BarangDAO();
    private final AuditLogDAO auditLogDAO = new AuditLogDAO();

    public List<Pemasok> getAllPemasok() throws SQLException {
        return pemasokDAO.findAll(true);
    }

    public List<PesananPembelian> getPoList() throws SQLException {
        Pengguna user = SessionManager.getCurrentUser();
        if (user == null) throw new SecurityException(SessionManager.ACCESS_DENIED_MESSAGE);
        if ("PEMASOK".equals(user.getRole())) {
            return pengadaanDAO.findAllPo(user.getPemasokId());
        }
        SessionManager.requireAccess(SessionManager.MODUL_PENGADAAN);
        return pengadaanDAO.findAllPo(null);
    }

    /**
     * Skenario 31: Cek detail PO dengan proteksi isolasi antar pemasok.
     */
    public PesananPembelian getPoDetailProtected(String idOrNomorPo) throws SQLException {
        Pengguna user = SessionManager.getCurrentUser();
        if (user == null) throw new SecurityException(SessionManager.ACCESS_DENIED_MESSAGE);

        PesananPembelian po = pengadaanDAO.findPoByIdOrNomor(idOrNomorPo.trim());
        if (po == null) {
            throw new IllegalArgumentException("Data PO tidak ditemukan: " + idOrNomorPo);
        }
        if ("PEMASOK".equals(user.getRole())) {
            SessionManager.requirePemasokOwnership(po.getPemasokId());
        } else {
            SessionManager.requireAccess(SessionManager.MODUL_PENGADAAN);
        }
        return po;
    }

    public List<PenerimaanBarang> getPenerimaanList(String statusVerifikasiFilter) throws SQLException {
        Pengguna user = SessionManager.getCurrentUser();
        if (user == null) throw new SecurityException(SessionManager.ACCESS_DENIED_MESSAGE);
        if ("PEMASOK".equals(user.getRole())) {
            return pengadaanDAO.findAllPenerimaan(user.getPemasokId(), statusVerifikasiFilter);
        }
        SessionManager.requireAccess(SessionManager.MODUL_PENGADAAN);
        return pengadaanDAO.findAllPenerimaan(null, statusVerifikasiFilter);
    }

    public List<ReturPemasok> getReturPemasokList() throws SQLException {
        Pengguna user = SessionManager.getCurrentUser();
        if (user == null) throw new SecurityException(SessionManager.ACCESS_DENIED_MESSAGE);
        if ("PEMASOK".equals(user.getRole())) {
            return pengadaanDAO.findAllReturPemasok(user.getPemasokId());
        }
        SessionManager.requireAccess(SessionManager.MODUL_PENGADAAN);
        return pengadaanDAO.findAllReturPemasok(null);
    }

    /**
     * Skenario 10: Pembuatan Purchase Order (PO) oleh Admin Gudang / Pemilik.
     */
    public PesananPembelian buatPurchaseOrder(int pemasokId, List<DetailPesananPembelian> items, String catatan) throws SQLException {
        SessionManager.requireAccess(SessionManager.MODUL_PENGADAAN);
        Pengguna user = SessionManager.getCurrentUser();
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("Minimal satu barang harus dipilih untuk membuat PO.");
        }

        double total = 0;
        for (DetailPesananPembelian item : items) {
            if (item.getQtyPesan() <= 0) {
                throw new IllegalArgumentException("Jumlah pesanan harus lebih dari 0.");
            }
            item.setSubtotal(item.getQtyPesan() * item.getHargaBeli());
            total += item.getSubtotal();
        }

        try (Connection conn = DatabaseConfig.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String nomorPo = pengadaanDAO.generateNextNomorPo(conn, LocalDate.now());
                int poId;
                String sqlPo = "INSERT INTO pesanan_pembelian (nomor_po, pemasok_id, admin_gudang_id, tanggal_po, total_estimasi, status, catatan) "
                        + "VALUES (?, ?, ?, NOW(), ?, 'MENUNGGU_PENERIMAAN', ?)";
                try (PreparedStatement ps = conn.prepareStatement(sqlPo, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, nomorPo);
                    ps.setInt(2, pemasokId);
                    ps.setInt(3, user.getId());
                    ps.setDouble(4, total);
                    ps.setString(5, catatan);
                    ps.executeUpdate();
                    try (ResultSet rs = ps.getGeneratedKeys()) {
                        rs.next();
                        poId = rs.getInt(1);
                    }
                }

                String sqlDet = "INSERT INTO detail_pesanan_pembelian (po_id, barang_id, qty_pesan, harga_beli, subtotal) VALUES (?, ?, ?, ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(sqlDet)) {
                    for (DetailPesananPembelian item : items) {
                        ps.setInt(1, poId);
                        ps.setInt(2, item.getBarangId());
                        ps.setInt(3, item.getQtyPesan());
                        ps.setDouble(4, item.getHargaBeli());
                        ps.setDouble(5, item.getSubtotal());
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }

                auditLogDAO.record(conn, user, "BUAT_PO", "PO", nomorPo,
                        String.format("PO %s diterbitkan ke pemasok ID=%d (%d item, estimasi Rp%.0f)", nomorPo, pemasokId, items.size(), total));

                conn.commit();
                return pengadaanDAO.findPoByIdOrNomor(nomorPo);
            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            }
        }
    }

    /**
     * Skenario 11 & 13 (Bukti Kejadian 3): Pencatatan barang masuk beserta kondisi fisik (baik/rusak)
     * dan metode bayar (TUNAI / UTANG_DAGANG).
     * Jika terdapat barang rusak (qty_rusak > 0) atau selisih dengan faktur, stok BELUM ditambahkan
     * dan status menjadi MENUNGGU_VERIFIKASI_PEMILIK.
     */
    public PenerimaanBarang catatPenerimaanBarang(
            int poId,
            String nomorFaktur,
            List<DetailPenerimaanBarang> items,
            String metodeBayar,
            LocalDate tanggalJatuhTempo,
            String catatanPenerimaan
    ) throws SQLException {
        SessionManager.requireAccess(SessionManager.MODUL_PENGADAAN);
        Pengguna user = SessionManager.getCurrentUser();

        if (nomorFaktur == null || nomorFaktur.isBlank()) {
            throw new IllegalArgumentException("Nomor faktur pembelian wajib diisi.");
        }
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("Detail barang diterima tidak boleh kosong.");
        }
        if ("UTANG_DAGANG".equals(metodeBayar) && tanggalJatuhTempo == null) {
            throw new IllegalArgumentException("Tanggal jatuh tempo wajib diisi untuk metode Utang Dagang.");
        }

        PesananPembelian po = pengadaanDAO.findPoByIdOrNomor(String.valueOf(poId));
        if (po == null) {
            throw new IllegalArgumentException("PO tidak ditemukan.");
        }
        if (!"MENUNGGU_PENERIMAAN".equals(po.getStatus())) {
            throw new IllegalArgumentException("PO ini sudah diproses penerimaan sebelumnya (status: " + po.getStatus() + ").");
        }

        boolean adaMasalah = false;
        double totalTagihan = 0;
        for (DetailPenerimaanBarang d : items) {
            if (d.getQtyBaik() < 0 || d.getQtyRusak() < 0 || d.getQtyFaktur() <= 0) {
                throw new IllegalArgumentException("Jumlah faktur, baik, dan rusak tidak valid.");
            }
            if (d.getQtyBaik() + d.getQtyRusak() != d.getQtyFaktur()) {
                throw new IllegalArgumentException("Jumlah Baik + Rusak harus sama dengan Jumlah Faktur (" + d.getQtyFaktur() + ").");
            }
            if (d.getQtyRusak() > 0) {
                adaMasalah = true;
            }
            totalTagihan += d.getQtyFaktur() * d.getHargaBeli();
        }

        String statusVerifikasi = adaMasalah ? "MENUNGGU_VERIFIKASI_PEMILIK" : "TERVERIFIKASI";
        String statusPoBaru = adaMasalah ? "MENUNGGU_VERIFIKASI_PEMILIK" : "SELESAI";
        String statusBayar = "TUNAI".equals(metodeBayar) ? "LUNAS" : "BELUM_LUNAS";

        try (Connection conn = DatabaseConfig.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int penerimaanId;
                String sqlPb = "INSERT INTO penerimaan_barang (nomor_faktur, po_id, pemasok_id, admin_gudang_id, tanggal_terima, "
                        + "metode_bayar, tanggal_jatuh_tempo, status_bayar, tanggal_lunas, total_tagihan, status_verifikasi, catatan_penerimaan) "
                        + "VALUES (?, ?, ?, ?, NOW(), ?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(sqlPb, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, nomorFaktur.trim());
                    ps.setInt(2, poId);
                    ps.setInt(3, po.getPemasokId());
                    ps.setInt(4, user.getId());
                    ps.setString(5, metodeBayar);
                    if ("UTANG_DAGANG".equals(metodeBayar)) {
                        ps.setDate(6, java.sql.Date.valueOf(tanggalJatuhTempo));
                    } else {
                        ps.setNull(6, Types.DATE);
                    }
                    ps.setString(7, statusBayar);
                    if ("LUNAS".equals(statusBayar)) {
                        ps.setTimestamp(8, new Timestamp(System.currentTimeMillis()));
                    } else {
                        ps.setNull(8, Types.TIMESTAMP);
                    }
                    ps.setDouble(9, totalTagihan);
                    ps.setString(10, statusVerifikasi);
                    ps.setString(11, catatanPenerimaan);
                    ps.executeUpdate();
                    try (ResultSet rs = ps.getGeneratedKeys()) {
                        rs.next();
                        penerimaanId = rs.getInt(1);
                    }
                }

                String sqlDet = "INSERT INTO detail_penerimaan_barang (penerimaan_id, barang_id, qty_faktur, qty_baik, qty_rusak, harga_beli, keterangan_kondisi, stok_sudah_ditambah) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(sqlDet)) {
                    for (DetailPenerimaanBarang d : items) {
                        boolean tambahStokLangsung = !adaMasalah;
                        ps.setInt(1, penerimaanId);
                        ps.setInt(2, d.getBarangId());
                        ps.setInt(3, d.getQtyFaktur());
                        ps.setInt(4, d.getQtyBaik());
                        ps.setInt(5, d.getQtyRusak());
                        ps.setDouble(6, d.getHargaBeli());
                        ps.setString(7, d.getKeteranganKondisi());
                        ps.setBoolean(8, tambahStokLangsung);
                        ps.addBatch();

                        if (tambahStokLangsung && d.getQtyBaik() > 0) {
                            barangDAO.tambahStok(conn, d.getBarangId(), d.getQtyBaik());
                        }
                    }
                    ps.executeBatch();
                }

                try (PreparedStatement ps = conn.prepareStatement("UPDATE pesanan_pembelian SET status = ? WHERE id = ?")) {
                    ps.setString(1, statusPoBaru);
                    ps.setInt(2, poId);
                    ps.executeUpdate();
                }

                auditLogDAO.record(conn, user, "CATAT_PENERIMAAN", "PENERIMAAN", String.valueOf(penerimaanId),
                        String.format("Faktur %s (PO %s) - Metode: %s (%s), Verifikasi: %s. %s",
                                nomorFaktur, po.getNomorPo(), metodeBayar, statusBayar, statusVerifikasi,
                                adaMasalah ? "Terdapat barang rusak, stok ditahan menunggu verifikasi Pemilik." : "Semua barang baik, stok langsung ditambahkan."));

                conn.commit();
                return pengadaanDAO.findPenerimaanById(penerimaanId);
            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            }
        }
    }

    /**
     * Skenario 12 (Bukti Kejadian 3): Verifikasi & keputusan Pemilik atas penerimaan bermasalah.
     * Jika disetujui: qty_baik ditambahkan ke stok jual, qty_rusak masuk daftar retur_pemasok.
     */
    public void verifikasiPenerimaanBermasalah(int penerimaanId, boolean setujuiMasukStokDanReturRusak, String catatanPemilik) throws SQLException {
        Pengguna user = SessionManager.getCurrentUser();
        if (user == null || !"PEMILIK".equals(user.getRole())) {
            throw new SecurityException("Hanya Pemilik yang berwenang memverifikasi penerimaan barang bermasalah.");
        }
        PenerimaanBarang pb = pengadaanDAO.findPenerimaanById(penerimaanId);
        if (pb == null) {
            throw new IllegalArgumentException("Data penerimaan tidak ditemukan.");
        }
        if (!"MENUNGGU_VERIFIKASI_PEMILIK".equals(pb.getStatusVerifikasi())) {
            throw new IllegalArgumentException("Penerimaan ini sudah diverifikasi sebelumnya.");
        }

        try (Connection conn = DatabaseConfig.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String newVerifStatus = setujuiMasukStokDanReturRusak ? "TERVERIFIKASI" : "DITOLAK";
                String newPoStatus = setujuiMasukStokDanReturRusak ? "SELESAI" : "DIBATALKAN";

                String sqlUpd = "UPDATE penerimaan_barang SET status_verifikasi = ?, pemilik_verifikasi_id = ?, tanggal_verifikasi = NOW(), catatan_pemilik = ? WHERE id = ?";
                try (PreparedStatement ps = conn.prepareStatement(sqlUpd)) {
                    ps.setString(1, newVerifStatus);
                    ps.setInt(2, user.getId());
                    ps.setString(3, catatanPemilik);
                    ps.setInt(4, penerimaanId);
                    ps.executeUpdate();
                }

                if (setujuiMasukStokDanReturRusak) {
                    String sqlDetUpd = "UPDATE detail_penerimaan_barang SET stok_sudah_ditambah = TRUE WHERE id = ?";
                    String sqlRetur = "INSERT INTO retur_pemasok (penerimaan_id, pemasok_id, barang_id, qty_retur, alasan, status, tanggal_retur, disetujui_oleh) "
                            + "VALUES (?, ?, ?, ?, ?, 'DIAJUKAN', NOW(), ?)";
                    for (DetailPenerimaanBarang d : pb.getItems()) {
                        if (!d.isStokSudahDitambah() && d.getQtyBaik() > 0) {
                            barangDAO.tambahStok(conn, d.getBarangId(), d.getQtyBaik());
                            try (PreparedStatement ps = conn.prepareStatement(sqlDetUpd)) {
                                ps.setInt(1, d.getId());
                                ps.executeUpdate();
                            }
                        }
                        if (d.getQtyRusak() > 0) {
                            try (PreparedStatement ps = conn.prepareStatement(sqlRetur)) {
                                ps.setInt(1, penerimaanId);
                                ps.setInt(2, pb.getPemasokId());
                                ps.setInt(3, d.getBarangId());
                                ps.setInt(4, d.getQtyRusak());
                                String alasan = (d.getKeteranganKondisi() != null && !d.getKeteranganKondisi().isBlank())
                                        ? d.getKeteranganKondisi() : "Barang diterima dalam kondisi rusak/penyok";
                                ps.setString(5, alasan);
                                ps.setInt(6, user.getId());
                                ps.executeUpdate();
                            }
                        }
                    }
                }

                try (PreparedStatement ps = conn.prepareStatement("UPDATE pesanan_pembelian SET status = ? WHERE id = ?")) {
                    ps.setString(1, newPoStatus);
                    ps.setInt(2, pb.getPoId());
                    ps.executeUpdate();
                }

                auditLogDAO.record(conn, user, "VERIFIKASI_PENERIMAAN", "PENERIMAAN", String.valueOf(penerimaanId),
                        String.format("Pemilik memverifikasi Faktur %s -> %s. Catatan: %s",
                                pb.getNomorFaktur(), newVerifStatus, catatanPemilik == null ? "-" : catatanPemilik));

                conn.commit();
            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            }
        }
    }

    /**
     * Skenario 13 (P2e): Melunasi Utang Dagang dan mencatatnya ke Jejak Perubahan (Audit Log).
     */
    public void lunasiUtangDagang(int penerimaanId, String catatanPelunasan) throws SQLException {
        SessionManager.requireAccess(SessionManager.MODUL_PENGADAAN);
        Pengguna user = SessionManager.getCurrentUser();

        PenerimaanBarang pb = pengadaanDAO.findPenerimaanById(penerimaanId);
        if (pb == null) {
            throw new IllegalArgumentException("Data penerimaan tidak ditemukan.");
        }
        if ("LUNAS".equals(pb.getStatusBayar())) {
            throw new IllegalArgumentException("Tagihan ini sudah berstatus LUNAS.");
        }

        try (Connection conn = DatabaseConfig.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String sql = "UPDATE penerimaan_barang SET status_bayar = 'LUNAS', tanggal_lunas = NOW() WHERE id = ?";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setInt(1, penerimaanId);
                    ps.executeUpdate();
                }
                auditLogDAO.record(conn, user, "PELUNASAN_UTANG_DAGANG", "PENERIMAAN", pb.getNomorFaktur(),
                        String.format("Status pembayaran Faktur %s (%s, Rp%.0f) diubah BELUM_LUNAS -> LUNAS. Catatan: %s",
                                pb.getNomorFaktur(), pb.getNamaPemasok(), pb.getTotalTagihan(),
                                catatanPelunasan == null ? "-" : catatanPelunasan));
                conn.commit();
            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            }
        }
    }
}
