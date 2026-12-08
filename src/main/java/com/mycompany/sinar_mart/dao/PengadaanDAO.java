package com.mycompany.sinar_mart.dao;

import com.mycompany.sinar_mart.config.DatabaseConfig;
import com.mycompany.sinar_mart.model.*;
import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class PengadaanDAO {

    public String generateNextNomorPo(Connection conn, LocalDate tanggal) throws SQLException {
        String prefix = "PO-" + tanggal.format(DateTimeFormatter.ofPattern("yyyyMMdd")) + "-";
        String sql = "SELECT nomor_po FROM pesanan_pembelian WHERE nomor_po LIKE ? ORDER BY nomor_po DESC LIMIT 1 FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, prefix + "%");
            try (ResultSet rs = ps.executeQuery()) {
                int nextSeq = 1;
                if (rs.next()) {
                    String last = rs.getString(1);
                    nextSeq = Integer.parseInt(last.substring(prefix.length())) + 1;
                }
                return prefix + String.format("%04d", nextSeq);
            }
        }
    }

    public List<PesananPembelian> findAllPo(Integer pemasokIdFilter) throws SQLException {
        List<PesananPembelian> list = new ArrayList<>();
        String sql = "SELECT po.*, p.nama_pemasok, u.nama_lengkap AS nama_admin "
                + "FROM pesanan_pembelian po "
                + "JOIN pemasok p ON po.pemasok_id = p.id "
                + "JOIN pengguna u ON po.admin_gudang_id = u.id "
                + (pemasokIdFilter != null ? "WHERE po.pemasok_id = ? " : "")
                + "ORDER BY po.tanggal_po DESC, po.id DESC";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (pemasokIdFilter != null) {
                ps.setInt(1, pemasokIdFilter);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    PesananPembelian po = mapPo(rs);
                    po.setItems(findPoDetails(conn, po.getId()));
                    list.add(po);
                }
            }
        }
        return list;
    }

    public PesananPembelian findPoByIdOrNomor(String key) throws SQLException {
        String sql = "SELECT po.*, p.nama_pemasok, u.nama_lengkap AS nama_admin "
                + "FROM pesanan_pembelian po "
                + "JOIN pemasok p ON po.pemasok_id = p.id "
                + "JOIN pengguna u ON po.admin_gudang_id = u.id "
                + "WHERE po.nomor_po = ? OR CAST(po.id AS CHAR) = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, key);
            ps.setString(2, key);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    PesananPembelian po = mapPo(rs);
                    po.setItems(findPoDetails(conn, po.getId()));
                    return po;
                }
            }
        }
        return null;
    }

    public List<DetailPesananPembelian> findPoDetails(Connection conn, int poId) throws SQLException {
        List<DetailPesananPembelian> items = new ArrayList<>();
        String sql = "SELECT d.*, b.kode_barang, b.nama_barang FROM detail_pesanan_pembelian d "
                + "JOIN barang b ON d.barang_id = b.id WHERE d.po_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, poId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    DetailPesananPembelian d = new DetailPesananPembelian();
                    d.setId(rs.getInt("id"));
                    d.setPoId(rs.getInt("po_id"));
                    d.setBarangId(rs.getInt("barang_id"));
                    d.setKodeBarang(rs.getString("kode_barang"));
                    d.setNamaBarang(rs.getString("nama_barang"));
                    d.setQtyPesan(rs.getInt("qty_pesan"));
                    d.setHargaBeli(rs.getDouble("harga_beli"));
                    d.setSubtotal(rs.getDouble("subtotal"));
                    items.add(d);
                }
            }
        }
        return items;
    }

    public List<PenerimaanBarang> findAllPenerimaan(Integer pemasokIdFilter, String statusVerifikasiFilter) throws SQLException {
        List<PenerimaanBarang> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
                "SELECT pb.*, po.nomor_po, p.nama_pemasok, u.nama_lengkap AS nama_admin "
                + "FROM penerimaan_barang pb "
                + "JOIN pesanan_pembelian po ON pb.po_id = po.id "
                + "JOIN pemasok p ON pb.pemasok_id = p.id "
                + "JOIN pengguna u ON pb.admin_gudang_id = u.id WHERE 1=1 ");
        if (pemasokIdFilter != null) sql.append("AND pb.pemasok_id = ? ");
        if (statusVerifikasiFilter != null) sql.append("AND pb.status_verifikasi = ? ");
        sql.append("ORDER BY pb.tanggal_terima DESC, pb.id DESC");

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            int idx = 1;
            if (pemasokIdFilter != null) ps.setInt(idx++, pemasokIdFilter);
            if (statusVerifikasiFilter != null) ps.setString(idx, statusVerifikasiFilter);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    PenerimaanBarang pb = mapPenerimaan(rs);
                    pb.setItems(findDetailPenerimaan(conn, pb.getId()));
                    list.add(pb);
                }
            }
        }
        return list;
    }

    public PenerimaanBarang findPenerimaanById(int id) throws SQLException {
        String sql = "SELECT pb.*, po.nomor_po, p.nama_pemasok, u.nama_lengkap AS nama_admin "
                + "FROM penerimaan_barang pb "
                + "JOIN pesanan_pembelian po ON pb.po_id = po.id "
                + "JOIN pemasok p ON pb.pemasok_id = p.id "
                + "JOIN pengguna u ON pb.admin_gudang_id = u.id WHERE pb.id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    PenerimaanBarang pb = mapPenerimaan(rs);
                    pb.setItems(findDetailPenerimaan(conn, pb.getId()));
                    return pb;
                }
            }
        }
        return null;
    }

    public List<DetailPenerimaanBarang> findDetailPenerimaan(Connection conn, int penerimaanId) throws SQLException {
        List<DetailPenerimaanBarang> list = new ArrayList<>();
        String sql = "SELECT d.*, b.kode_barang, b.nama_barang FROM detail_penerimaan_barang d "
                + "JOIN barang b ON d.barang_id = b.id WHERE d.penerimaan_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, penerimaanId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    DetailPenerimaanBarang d = new DetailPenerimaanBarang();
                    d.setId(rs.getInt("id"));
                    d.setPenerimaanId(rs.getInt("penerimaan_id"));
                    d.setBarangId(rs.getInt("barang_id"));
                    d.setKodeBarang(rs.getString("kode_barang"));
                    d.setNamaBarang(rs.getString("nama_barang"));
                    d.setQtyFaktur(rs.getInt("qty_faktur"));
                    d.setQtyBaik(rs.getInt("qty_baik"));
                    d.setQtyRusak(rs.getInt("qty_rusak"));
                    d.setHargaBeli(rs.getDouble("harga_beli"));
                    d.setKeteranganKondisi(rs.getString("keterangan_kondisi"));
                    d.setStokSudahDitambah(rs.getBoolean("stok_sudah_ditambah"));
                    list.add(d);
                }
            }
        }
        return list;
    }

    public List<ReturPemasok> findAllReturPemasok(Integer pemasokIdFilter) throws SQLException {
        List<ReturPemasok> list = new ArrayList<>();
        String sql = "SELECT rp.*, pb.nomor_faktur, p.nama_pemasok, b.nama_barang "
                + "FROM retur_pemasok rp "
                + "JOIN penerimaan_barang pb ON rp.penerimaan_id = pb.id "
                + "JOIN pemasok p ON rp.pemasok_id = p.id "
                + "JOIN barang b ON rp.barang_id = b.id "
                + (pemasokIdFilter != null ? "WHERE rp.pemasok_id = ? " : "")
                + "ORDER BY rp.tanggal_retur DESC";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (pemasokIdFilter != null) ps.setInt(1, pemasokIdFilter);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ReturPemasok r = new ReturPemasok();
                    r.setId(rs.getInt("id"));
                    r.setPenerimaanId(rs.getInt("penerimaan_id"));
                    r.setNomorFaktur(rs.getString("nomor_faktur"));
                    r.setPemasokId(rs.getInt("pemasok_id"));
                    r.setNamaPemasok(rs.getString("nama_pemasok"));
                    r.setBarangId(rs.getInt("barang_id"));
                    r.setNamaBarang(rs.getString("nama_barang"));
                    r.setQtyRetur(rs.getInt("qty_retur"));
                    r.setAlasan(rs.getString("alasan"));
                    r.setStatus(rs.getString("status"));
                    Timestamp ts = rs.getTimestamp("tanggal_retur");
                    if (ts != null) r.setTanggalRetur(ts.toLocalDateTime());
                    r.setDisetujuiOleh(rs.getInt("disetujui_oleh"));
                    list.add(r);
                }
            }
        }
        return list;
    }

    private PesananPembelian mapPo(ResultSet rs) throws SQLException {
        PesananPembelian po = new PesananPembelian();
        po.setId(rs.getInt("id"));
        po.setNomorPo(rs.getString("nomor_po"));
        po.setPemasokId(rs.getInt("pemasok_id"));
        po.setNamaPemasok(rs.getString("nama_pemasok"));
        po.setAdminGudangId(rs.getInt("admin_gudang_id"));
        po.setNamaAdminGudang(rs.getString("nama_admin"));
        Timestamp ts = rs.getTimestamp("tanggal_po");
        if (ts != null) po.setTanggalPo(ts.toLocalDateTime());
        po.setTotalEstimasi(rs.getDouble("total_estimasi"));
        po.setStatus(rs.getString("status"));
        po.setCatatan(rs.getString("catatan"));
        return po;
    }

    private PenerimaanBarang mapPenerimaan(ResultSet rs) throws SQLException {
        PenerimaanBarang pb = new PenerimaanBarang();
        pb.setId(rs.getInt("id"));
        pb.setNomorFaktur(rs.getString("nomor_faktur"));
        pb.setPoId(rs.getInt("po_id"));
        pb.setNomorPo(rs.getString("nomor_po"));
        pb.setPemasokId(rs.getInt("pemasok_id"));
        pb.setNamaPemasok(rs.getString("nama_pemasok"));
        pb.setAdminGudangId(rs.getInt("admin_gudang_id"));
        pb.setNamaAdminGudang(rs.getString("nama_admin"));
        Timestamp tt = rs.getTimestamp("tanggal_terima");
        if (tt != null) pb.setTanggalTerima(tt.toLocalDateTime());
        pb.setMetodeBayar(rs.getString("metode_bayar"));
        Date jt = rs.getDate("tanggal_jatuh_tempo");
        if (jt != null) pb.setTanggalJatuhTempo(jt.toLocalDate());
        pb.setStatusBayar(rs.getString("status_bayar"));
        Timestamp tl = rs.getTimestamp("tanggal_lunas");
        if (tl != null) pb.setTanggalLunas(tl.toLocalDateTime());
        pb.setTotalTagihan(rs.getDouble("total_tagihan"));
        pb.setStatusVerifikasi(rs.getString("status_verifikasi"));
        int pid = rs.getInt("pemilik_verifikasi_id");
        pb.setPemilikVerifikasiId(rs.wasNull() ? null : pid);
        Timestamp tv = rs.getTimestamp("tanggal_verifikasi");
        if (tv != null) pb.setTanggalVerifikasi(tv.toLocalDateTime());
        pb.setCatatanPenerimaan(rs.getString("catatan_penerimaan"));
        pb.setCatatanPemilik(rs.getString("catatan_pemilik"));
        return pb;
    }
}
