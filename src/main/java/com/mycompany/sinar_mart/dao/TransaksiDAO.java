package com.mycompany.sinar_mart.dao;

import com.mycompany.sinar_mart.config.DatabaseConfig;
import com.mycompany.sinar_mart.model.DetailTransaksi;
import com.mycompany.sinar_mart.model.Transaksi;
import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO Transaksi Penjualan.
 * Menjamin Aturan 5 (nomor TRX-YYYYMMDD-XXXX), Aturan 6 (immutable/tanpa edit atau hapus),
 * dan kunci idempoten untuk mencegah transaksi ganda saat sinkronisasi ulang.
 */
public class TransaksiDAO {

    public String generateNextNomorTransaksi(Connection conn, LocalDate tanggal) throws SQLException {
        String prefix = "TRX-" + tanggal.format(DateTimeFormatter.ofPattern("yyyyMMdd")) + "-";
        String sql = "SELECT nomor_transaksi FROM transaksi WHERE nomor_transaksi LIKE ? ORDER BY nomor_transaksi DESC LIMIT 1 FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, prefix + "%");
            try (ResultSet rs = ps.executeQuery()) {
                int nextSeq = 1;
                if (rs.next()) {
                    String last = rs.getString(1);
                    String seqStr = last.substring(prefix.length());
                    nextSeq = Integer.parseInt(seqStr) + 1;
                }
                return prefix + String.format("%04d", nextSeq);
            }
        }
    }

    public Transaksi findByIdempotencyKey(Connection conn, String idempotencyKey) throws SQLException {
        if (idempotencyKey == null || idempotencyKey.isBlank()) return null;
        String sql = "SELECT t.*, u.nama_lengkap AS nama_kasir FROM transaksi t "
                + "JOIN pengguna u ON t.kasir_id = u.id WHERE t.idempotency_key = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idempotencyKey);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Transaksi trx = mapHeader(rs);
                    trx.setItems(findDetails(conn, trx.getId()));
                    return trx;
                }
            }
        }
        return null;
    }

    public Transaksi findByNomor(String nomorTransaksi) throws SQLException {
        String sql = "SELECT t.*, u.nama_lengkap AS nama_kasir FROM transaksi t "
                + "JOIN pengguna u ON t.kasir_id = u.id WHERE t.nomor_transaksi = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nomorTransaksi);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Transaksi trx = mapHeader(rs);
                    trx.setItems(findDetails(conn, trx.getId()));
                    return trx;
                }
            }
        }
        return null;
    }

    public Transaksi findById(int id) throws SQLException {
        String sql = "SELECT t.*, u.nama_lengkap AS nama_kasir FROM transaksi t "
                + "JOIN pengguna u ON t.kasir_id = u.id WHERE t.id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Transaksi trx = mapHeader(rs);
                    trx.setItems(findDetails(conn, trx.getId()));
                    return trx;
                }
            }
        }
        return null;
    }

    public List<Transaksi> findAll(int limit) throws SQLException {
        List<Transaksi> list = new ArrayList<>();
        String sql = "SELECT t.*, u.nama_lengkap AS nama_kasir FROM transaksi t "
                + "JOIN pengguna u ON t.kasir_id = u.id ORDER BY t.tanggal_waktu DESC, t.id DESC LIMIT ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapHeader(rs));
                }
            }
        }
        return list;
    }

    /**
     * Mendeteksi pasangan transaksi berpotensi duplikat (Bukti Kejadian 2):
     * total sama, kasir sama, selisih waktu <= 5 menit, tanpa idempotency_key.
     */
    public List<Integer> findPotentialDuplicateIds() throws SQLException {
        List<Integer> ids = new ArrayList<>();
        String sql = "SELECT DISTINCT t1.id FROM transaksi t1 "
                + "JOIN transaksi t2 ON t1.id <> t2.id "
                + "AND t1.kasir_id = t2.kasir_id "
                + "AND t1.total_bayar = t2.total_bayar "
                + "AND ABS(TIMESTAMPDIFF(SECOND, t1.tanggal_waktu, t2.tanggal_waktu)) <= 300 "
                + "AND (t1.idempotency_key IS NULL OR t2.idempotency_key IS NULL)";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                ids.add(rs.getInt(1));
            }
        }
        return ids;
    }

    /**
     * Hanya menandai status review duplikat + alasan tanpa mengubah/menghapus transaksi lunas (Aturan 6 & Skenario 23).
     */
    public void updateStatusDuplikat(Connection conn, int transaksiId, String statusDuplikat, String alasan, int userId) throws SQLException {
        String sql = "UPDATE transaksi SET status_duplikat = ?, alasan_duplikat = ?, ditandai_oleh = ?, ditandai_pada = NOW() WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, statusDuplikat);
            ps.setString(2, alasan);
            ps.setInt(3, userId);
            ps.setInt(4, transaksiId);
            ps.executeUpdate();
        }
    }

    public List<DetailTransaksi> findDetails(Connection conn, int transaksiId) throws SQLException {
        List<DetailTransaksi> items = new ArrayList<>();
        String sql = "SELECT * FROM detail_transaksi WHERE transaksi_id = ? ORDER BY id";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, transaksiId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    DetailTransaksi d = new DetailTransaksi();
                    d.setId(rs.getInt("id"));
                    d.setTransaksiId(rs.getInt("transaksi_id"));
                    d.setBarangId(rs.getInt("barang_id"));
                    d.setKodeBarangSnapshot(rs.getString("kode_barang_snapshot"));
                    d.setNamaBarangSnapshot(rs.getString("nama_barang_snapshot"));
                    d.setQty(rs.getInt("qty"));
                    d.setHargaBeliSnapshot(rs.getDouble("harga_beli_snapshot"));
                    d.setHargaJualSnapshot(rs.getDouble("harga_jual_snapshot"));
                    d.setSubtotal(rs.getDouble("subtotal"));
                    items.add(d);
                }
            }
        }
        return items;
    }

    public List<DetailTransaksi> findDetails(int transaksiId) throws SQLException {
        try (Connection conn = DatabaseConfig.getConnection()) {
            return findDetails(conn, transaksiId);
        }
    }

    private Transaksi mapHeader(ResultSet rs) throws SQLException {
        Transaksi t = new Transaksi();
        t.setId(rs.getInt("id"));
        t.setNomorTransaksi(rs.getString("nomor_transaksi"));
        t.setIdempotencyKey(rs.getString("idempotency_key"));
        t.setShiftId(rs.getInt("shift_id"));
        t.setKasirId(rs.getInt("kasir_id"));
        t.setNamaKasir(rs.getString("nama_kasir"));
        Timestamp ts = rs.getTimestamp("tanggal_waktu");
        if (ts != null) t.setTanggalWaktu(ts.toLocalDateTime());
        t.setSubtotal(rs.getDouble("subtotal"));
        t.setDiskonPersen(rs.getDouble("diskon_persen"));
        t.setDiskonNominal(rs.getDouble("diskon_nominal"));
        t.setAlasanDiskon(rs.getString("alasan_diskon"));
        t.setTotalBayar(rs.getDouble("total_bayar"));
        t.setMetodeBayar(rs.getString("metode_bayar"));
        t.setUangDiterima(rs.getDouble("uang_diterima"));
        t.setKembalian(rs.getDouble("kembalian"));
        t.setNomorReferensi(rs.getString("nomor_referensi"));
        t.setStatus(rs.getString("status"));
        t.setStatusDuplikat(rs.getString("status_duplikat"));
        t.setAlasanDuplikat(rs.getString("alasan_duplikat"));
        int uid = rs.getInt("ditandai_oleh");
        t.setDitandaiOleh(rs.wasNull() ? null : uid);
        Timestamp dt = rs.getTimestamp("ditandai_pada");
        if (dt != null) t.setDitandaiPada(dt.toLocalDateTime());
        return t;
    }
}
