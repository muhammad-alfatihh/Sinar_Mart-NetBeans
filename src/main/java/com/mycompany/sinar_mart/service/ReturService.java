package com.mycompany.sinar_mart.service;

import com.mycompany.sinar_mart.config.DatabaseConfig;
import com.mycompany.sinar_mart.config.SessionManager;
import com.mycompany.sinar_mart.dao.AuditLogDAO;
import com.mycompany.sinar_mart.dao.BarangDAO;
import com.mycompany.sinar_mart.dao.ReturDAO;
import com.mycompany.sinar_mart.dao.TransaksiDAO;
import com.mycompany.sinar_mart.model.*;
import java.sql.*;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Service Retur Pelanggan (P5, Aturan 7, Bukti Kejadian 4, Skenario 24 & 25).
 */
public class ReturService {

    public static final long MAKS_HARI_RETUR = 2;

    private final ReturDAO returDAO = new ReturDAO();
    private final TransaksiDAO transaksiDAO = new TransaksiDAO();
    private final BarangDAO barangDAO = new BarangDAO();
    private final AuditLogDAO auditLogDAO = new AuditLogDAO();

    public List<ReturPelanggan> getAllRetur() throws SQLException {
        SessionManager.requireAccess(SessionManager.MODUL_RETUR);
        return returDAO.findAll();
    }

    public List<KerugianBarang> getAllKerugian() throws SQLException {
        SessionManager.requireAccess(SessionManager.MODUL_RETUR);
        return returDAO.findAllKerugian();
    }

    /**
     * Skenario 24 & Aturan 7: Kasir mengajukan retur dengan validasi nomor struk & batas maksimal 2 hari.
     */
    public ReturPelanggan ajukanRetur(
            String nomorTransaksi,
            int barangId,
            int qtyRetur,
            String kondisiBarang,
            String jenisPenyelesaian,
            String alasan
    ) throws SQLException {
        SessionManager.requireAccess(SessionManager.MODUL_RETUR);
        Pengguna user = SessionManager.getCurrentUser();

        if (nomorTransaksi == null || nomorTransaksi.isBlank()) {
            throw new IllegalArgumentException("Nomor transaksi / struk wajib disertakan untuk proses retur (Aturan 7).");
        }
        if (qtyRetur <= 0) {
            throw new IllegalArgumentException("Jumlah barang retur harus lebih dari 0.");
        }
        if (alasan == null || alasan.isBlank()) {
            throw new IllegalArgumentException("Alasan retur wajib diisi.");
        }

        Transaksi trx = transaksiDAO.findByNomor(nomorTransaksi.trim());
        if (trx == null) {
            throw new IllegalArgumentException("Nomor transaksi '" + nomorTransaksi + "' tidak ditemukan / struk tidak sah.");
        }

        // Validasi batas waktu maksimal 2 hari (Aturan 7)
        long selisihHari = ChronoUnit.DAYS.between(trx.getTanggalWaktu().toLocalDate(), LocalDate.now());
        if (selisihHari > MAKS_HARI_RETUR) {
            throw new IllegalArgumentException(
                    String.format("Pengajuan retur DITOLAK! Batas waktu retur maksimal %d hari setelah pembelian (Transaksi ini sudah %d hari yang lalu).",
                            MAKS_HARI_RETUR, selisihHari));
        }

        // Cari item pada transaksi tersebut
        DetailTransaksi targetItem = null;
        for (DetailTransaksi d : trx.getItems()) {
            if (d.getBarangId() == barangId) {
                targetItem = d;
                break;
            }
        }
        if (targetItem == null) {
            throw new IllegalArgumentException("Barang tersebut tidak terdapat pada struk transaksi " + nomorTransaksi + ".");
        }

        try (Connection conn = DatabaseConfig.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int sudahDiretur = returDAO.countAlreadyReturnedQty(conn, trx.getId(), barangId);
                int sisaBisaRetur = targetItem.getQty() - sudahDiretur;
                if (qtyRetur > sisaBisaRetur) {
                    throw new IllegalArgumentException(
                            String.format("Jumlah retur (%d) melebihi sisa jumlah yang dapat diretur (%d).", qtyRetur, sisaBisaRetur));
                }

                String nomorRetur = returDAO.generateNextNomorRetur(conn, LocalDate.now());
                double nominalRefund = "PENGEMBALIAN_UANG".equals(jenisPenyelesaian)
                        ? (targetItem.getHargaJualSnapshot() * qtyRetur)
                        : 0.0;

                int returId;
                String sql = "INSERT INTO retur_pelanggan (nomor_retur, transaksi_id, barang_id, qty_retur, kondisi_barang, "
                        + "jenis_penyelesaian, nominal_refund, alasan, kasir_id, tanggal_pengajuan, status) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, NOW(), 'MENUNGGU_PERSETUJUAN')";
                try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, nomorRetur);
                    ps.setInt(2, trx.getId());
                    ps.setInt(3, barangId);
                    ps.setInt(4, qtyRetur);
                    ps.setString(5, kondisiBarang);
                    ps.setString(6, jenisPenyelesaian);
                    ps.setDouble(7, nominalRefund);
                    ps.setString(8, alasan.trim());
                    ps.setInt(9, user.getId());
                    ps.executeUpdate();
                    try (ResultSet rs = ps.getGeneratedKeys()) {
                        rs.next();
                        returId = rs.getInt(1);
                    }
                }

                auditLogDAO.record(conn, user, "AJUKAN_RETUR", "RETUR_PELANGGAN", nomorRetur,
                        String.format("Pengajuan retur %s dari %s (%s x%d, Kondisi: %s, Penyelesaian: %s) menunggu persetujuan Pemilik.",
                                nomorRetur, trx.getNomorTransaksi(), targetItem.getNamaBarangSnapshot(), qtyRetur, kondisiBarang, jenisPenyelesaian));

                conn.commit();
                return returDAO.findById(returId);
            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            }
        }
    }

    /**
     * Skenario 25 (Bukti Kejadian 4 & P5c-d): Otorisasi retur oleh Pemilik & pemisahan alur stok:
     * - Kondisi LAYAK_JUAL / SALAH_BELI -> masuk kembali ke stok jual.
     * - Kondisi RUSAK / KEDALUWARSA -> TIDAK masuk stok jual, melainkan dicatat ke kerugian_barang!
     * - Jika TUKAR_BARANG disetujui -> mengurangi stok 1 barang pengganti yang layak jual.
     */
    public ReturPelanggan prosesKeputusanPemilik(int returId, boolean setujui, String catatanPemilik) throws SQLException {
        Pengguna user = SessionManager.getCurrentUser();
        if (user == null || !"PEMILIK".equals(user.getRole())) {
            throw new SecurityException("Hanya Pemilik yang berwenang menyetujui atau menolak retur pelanggan.");
        }
        ReturPelanggan r = returDAO.findById(returId);
        if (r == null) {
            throw new IllegalArgumentException("Data retur tidak ditemukan.");
        }
        if (!"MENUNGGU_PERSETUJUAN".equals(r.getStatus())) {
            throw new IllegalArgumentException("Pengajuan retur ini sudah diproses sebelumnya.");
        }

        Barang barang = barangDAO.findById(r.getBarangId());

        try (Connection conn = DatabaseConfig.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String statusBaru = setujui ? "DISETUJUI" : "DITOLAK";
                String sql = "UPDATE retur_pelanggan SET status = ?, pemilik_id = ?, tanggal_keputusan = NOW(), catatan_pemilik = ? WHERE id = ?";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, statusBaru);
                    ps.setInt(2, user.getId());
                    ps.setString(3, catatanPemilik);
                    ps.setInt(4, returId);
                    ps.executeUpdate();
                }

                String ringkasanStok = "Tidak ada perubahan stok (ditolak).";
                if (setujui) {
                    boolean layakJual = "LAYAK_JUAL".equals(r.getKondisiBarang()) || "SALAH_BELI".equals(r.getKondisiBarang());
                    if (layakJual) {
                        barangDAO.tambahStok(conn, r.getBarangId(), r.getQtyRetur());
                        ringkasanStok = "Barang layak jual +" + r.getQtyRetur() + " dikembalikan ke stok jual.";
                    } else {
                        // RUSAK atau KEDALUWARSA -> TIDAK menambah stok jual, catat sebagai kerugian barang!
                        double nilaiKerugian = (barang != null ? barang.getHargaBeli() : 0) * r.getQtyRetur();
                        String sqlRugi = "INSERT INTO kerugian_barang (retur_pelanggan_id, barang_id, qty, nilai_kerugian, keterangan, tanggal_catat) "
                                + "VALUES (?, ?, ?, ?, ?, NOW())";
                        try (PreparedStatement ps = conn.prepareStatement(sqlRugi)) {
                            ps.setInt(1, returId);
                            ps.setInt(2, r.getBarangId());
                            ps.setInt(3, r.getQtyRetur());
                            ps.setDouble(4, nilaiKerugian);
                            ps.setString(5, "Retur " + r.getNomorRetur() + " (" + r.getKondisiBarang() + "): " + r.getAlasan());
                            ps.executeUpdate();
                        }
                        ringkasanStok = String.format("Barang %s TIDAK ditambahkan ke stok jual; dicatat sebagai Kerugian Barang Rp%.0f.",
                                r.getKondisiBarang(), nilaiKerugian);
                    }

                    // Jika tukar barang, stok dikurangi untuk barang pengganti yang diserahkan ke pembeli
                    if ("TUKAR_BARANG".equals(r.getJenisPenyelesaian())) {
                        if (barang != null && barang.getStok() < r.getQtyRetur()) {
                            throw new IllegalStateException("Stok barang pengganti tidak mencukupi untuk tukar barang.");
                        }
                        barangDAO.tambahStok(conn, r.getBarangId(), -r.getQtyRetur());
                        ringkasanStok += " Stok dikurangi -" + r.getQtyRetur() + " untuk barang pengganti.";
                    }
                }

                auditLogDAO.record(conn, user, setujui ? "SETUJUI_RETUR" : "TOLAK_RETUR", "RETUR_PELANGGAN", r.getNomorRetur(),
                        String.format("Retur %s %s oleh Pemilik. %s Catatan: %s",
                                r.getNomorRetur(), statusBaru, ringkasanStok, catatanPemilik == null ? "-" : catatanPemilik));

                conn.commit();
                return returDAO.findById(returId);
            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            }
        }
    }
}
