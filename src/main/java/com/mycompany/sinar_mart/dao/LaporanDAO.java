package com.mycompany.sinar_mart.dao;

import com.mycompany.sinar_mart.config.DatabaseConfig;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;

public class LaporanDAO {

    public Map<String, Object> getRingkasanPenjualan(LocalDate dari, LocalDate sampai) throws SQLException {
        Map<String, Object> res = new LinkedHashMap<>();
        String sql = "SELECT "
                + "COUNT(*) AS jumlah_transaksi, "
                + "COALESCE(SUM(total_bayar), 0) AS total_omzet, "
                + "COALESCE(SUM(diskon_nominal), 0) AS total_diskon, "
                + "COALESCE(SUM(CASE WHEN metode_bayar = 'TUNAI' THEN total_bayar ELSE 0 END), 0) AS total_tunai, "
                + "COALESCE(SUM(CASE WHEN metode_bayar = 'QRIS' THEN total_bayar ELSE 0 END), 0) AS total_qris, "
                + "COALESCE(SUM(CASE WHEN metode_bayar = 'TRANSFER' THEN total_bayar ELSE 0 END), 0) AS total_transfer "
                + "FROM transaksi "
                + "WHERE DATE(tanggal_waktu) BETWEEN ? AND ? AND status_duplikat <> 'DIDUGA_DUPLIKAT'";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, java.sql.Date.valueOf(dari));
            ps.setDate(2, java.sql.Date.valueOf(sampai));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    res.put("jumlah_transaksi", rs.getInt("jumlah_transaksi"));
                    res.put("total_omzet", rs.getDouble("total_omzet"));
                    res.put("total_diskon", rs.getDouble("total_diskon"));
                    res.put("total_tunai", rs.getDouble("total_tunai"));
                    res.put("total_qris", rs.getDouble("total_qris"));
                    res.put("total_transfer", rs.getDouble("total_transfer"));
                }
            }
        }
        return res;
    }

    public List<Object[]> getBarangTerlaris(LocalDate dari, LocalDate sampai) throws SQLException {
        List<Object[]> rows = new ArrayList<>();
        String sql = "SELECT d.kode_barang_snapshot, d.nama_barang_snapshot, SUM(d.qty) AS total_qty, SUM(d.subtotal) AS total_penjualan "
                + "FROM detail_transaksi d "
                + "JOIN transaksi t ON d.transaksi_id = t.id "
                + "WHERE DATE(t.tanggal_waktu) BETWEEN ? AND ? AND t.status_duplikat <> 'DIDUGA_DUPLIKAT' "
                + "GROUP BY d.barang_id, d.kode_barang_snapshot, d.nama_barang_snapshot "
                + "ORDER BY total_qty DESC, total_penjualan DESC";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, java.sql.Date.valueOf(dari));
            ps.setDate(2, java.sql.Date.valueOf(sampai));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new Object[]{
                            rs.getString("kode_barang_snapshot"),
                            rs.getString("nama_barang_snapshot"),
                            rs.getInt("total_qty"),
                            rs.getDouble("total_penjualan")
                    });
                }
            }
        }
        return rows;
    }

    /**
     * Laporan Laba Kotor per Barang (Skenario 28):
     * Laba Kotor = (Harga Jual - Harga Beli) * Qty terjual
     */
    public List<Object[]> getLabaKotorPerBarang(LocalDate dari, LocalDate sampai) throws SQLException {
        List<Object[]> rows = new ArrayList<>();
        String sql = "SELECT d.kode_barang_snapshot, d.nama_barang_snapshot, "
                + "SUM(d.qty) AS qty_terjual, "
                + "AVG(d.harga_beli_snapshot) AS harga_beli, "
                + "AVG(d.harga_jual_snapshot) AS harga_jual, "
                + "SUM(d.qty * d.harga_jual_snapshot) AS total_penjualan, "
                + "SUM(d.qty * d.harga_beli_snapshot) AS total_hpp, "
                + "SUM(d.qty * (d.harga_jual_snapshot - d.harga_beli_snapshot)) AS laba_kotor "
                + "FROM detail_transaksi d "
                + "JOIN transaksi t ON d.transaksi_id = t.id "
                + "WHERE DATE(t.tanggal_waktu) BETWEEN ? AND ? AND t.status_duplikat <> 'DIDUGA_DUPLIKAT' "
                + "GROUP BY d.barang_id, d.kode_barang_snapshot, d.nama_barang_snapshot "
                + "ORDER BY laba_kotor DESC";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, java.sql.Date.valueOf(dari));
            ps.setDate(2, java.sql.Date.valueOf(sampai));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    double totalJual = rs.getDouble("total_penjualan");
                    double laba = rs.getDouble("laba_kotor");
                    double margin = totalJual > 0 ? (laba / totalJual) * 100.0 : 0.0;
                    rows.add(new Object[]{
                            rs.getString("kode_barang_snapshot"),
                            rs.getString("nama_barang_snapshot"),
                            rs.getInt("qty_terjual"),
                            rs.getDouble("harga_beli"),
                            rs.getDouble("harga_jual"),
                            totalJual,
                            rs.getDouble("total_hpp"),
                            laba,
                            margin
                    });
                }
            }
        }
        return rows;
    }

    public double getTotalKerugianBarang(LocalDate dari, LocalDate sampai) throws SQLException {
        String sql = "SELECT COALESCE(SUM(nilai_kerugian), 0) FROM kerugian_barang WHERE DATE(tanggal_catat) BETWEEN ? AND ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, java.sql.Date.valueOf(dari));
            ps.setDate(2, java.sql.Date.valueOf(sampai));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getDouble(1) : 0.0;
            }
        }
    }

    public Map<String, Integer> getDashboardCounters() throws SQLException {
        Map<String, Integer> map = new LinkedHashMap<>();
        try (Connection conn = DatabaseConfig.getConnection()) {
            map.put("stok_menipis", queryInt(conn, "SELECT COUNT(*) FROM barang WHERE aktif = TRUE AND stok <= stok_minimum"));
            map.put("penerimaan_pending", queryInt(conn, "SELECT COUNT(*) FROM penerimaan_barang WHERE status_verifikasi = 'MENUNGGU_VERIFIKASI_PEMILIK'"));
            map.put("retur_pending", queryInt(conn, "SELECT COUNT(*) FROM retur_pelanggan WHERE status = 'MENUNGGU_PERSETUJUAN'"));
            map.put("utang_belum_lunas", queryInt(conn, "SELECT COUNT(*) FROM penerimaan_barang WHERE status_bayar = 'BELUM_LUNAS'"));
            map.put("catatan_perlu_klarifikasi", queryInt(conn, "SELECT COUNT(*) FROM catatan_kas_shift WHERE status_klarifikasi = 'PERLU_KLARIFIKASI'"));
            map.put("transaksi_hari_ini", queryInt(conn, "SELECT COUNT(*) FROM transaksi WHERE DATE(tanggal_waktu) = CURDATE() AND status_duplikat <> 'DIDUGA_DUPLIKAT'"));
        }
        return map;
    }

    private int queryInt(Connection conn, String sql) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }
}
