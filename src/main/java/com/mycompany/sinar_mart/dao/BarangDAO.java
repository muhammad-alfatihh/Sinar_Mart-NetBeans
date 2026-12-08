package com.mycompany.sinar_mart.dao;

import com.mycompany.sinar_mart.config.DatabaseConfig;
import com.mycompany.sinar_mart.model.Barang;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class BarangDAO {

    public List<Barang> findAll(boolean includeInactive) throws SQLException {
        List<Barang> list = new ArrayList<>();
        String sql = "SELECT * FROM barang" + (includeInactive ? "" : " WHERE aktif = TRUE") + " ORDER BY kode_barang";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public List<Barang> searchActive(String keyword) throws SQLException {
        List<Barang> list = new ArrayList<>();
        String sql = "SELECT * FROM barang WHERE aktif = TRUE AND (kode_barang LIKE ? OR nama_barang LIKE ? OR kategori LIKE ?) ORDER BY nama_barang";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            String k = "%" + keyword + "%";
            ps.setString(1, k);
            ps.setString(2, k);
            ps.setString(3, k);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public List<Barang> findStokMenipis() throws SQLException {
        List<Barang> list = new ArrayList<>();
        String sql = "SELECT * FROM barang WHERE aktif = TRUE AND stok <= stok_minimum ORDER BY (stok - stok_minimum) ASC, nama_barang";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public Barang findByKode(String kodeBarang) throws SQLException {
        String sql = "SELECT * FROM barang WHERE kode_barang = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, kodeBarang);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    public Barang findById(int id) throws SQLException {
        String sql = "SELECT * FROM barang WHERE id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    public boolean existsByKode(String kodeBarang, Integer excludeId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM barang WHERE kode_barang = ?" + (excludeId != null ? " AND id <> ?" : "");
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, kodeBarang);
            if (excludeId != null) {
                ps.setInt(2, excludeId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    public int insert(Barang b) throws SQLException {
        String sql = "INSERT INTO barang (kode_barang, nama_barang, kategori, satuan, harga_beli, harga_jual, stok, stok_minimum, otorisasi_harga_rendah, alasan_otorisasi_harga, aktif) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, b.getKodeBarang());
            ps.setString(2, b.getNamaBarang());
            ps.setString(3, b.getKategori());
            ps.setString(4, b.getSatuan());
            ps.setDouble(5, b.getHargaBeli());
            ps.setDouble(6, b.getHargaJual());
            ps.setInt(7, b.getStok());
            ps.setInt(8, b.getStokMinimum());
            ps.setBoolean(9, b.isOtorisasiHargaRendah());
            ps.setString(10, b.getAlasanOtorisasiHarga());
            ps.setBoolean(11, b.isAktif());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    b.setId(rs.getInt(1));
                    return b.getId();
                }
            }
        }
        return 0;
    }

    public void update(Barang b) throws SQLException {
        String sql = "UPDATE barang SET kode_barang=?, nama_barang=?, kategori=?, satuan=?, harga_beli=?, harga_jual=?, stok=?, stok_minimum=?, otorisasi_harga_rendah=?, alasan_otorisasi_harga=?, aktif=? WHERE id=?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, b.getKodeBarang());
            ps.setString(2, b.getNamaBarang());
            ps.setString(3, b.getKategori());
            ps.setString(4, b.getSatuan());
            ps.setDouble(5, b.getHargaBeli());
            ps.setDouble(6, b.getHargaJual());
            ps.setInt(7, b.getStok());
            ps.setInt(8, b.getStokMinimum());
            ps.setBoolean(9, b.isOtorisasiHargaRendah());
            ps.setString(10, b.getAlasanOtorisasiHarga());
            ps.setBoolean(11, b.isAktif());
            ps.setInt(12, b.getId());
            ps.executeUpdate();
        }
    }

    public void setAktif(int id, boolean aktif) throws SQLException {
        String sql = "UPDATE barang SET aktif = ? WHERE id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, aktif);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    public void tambahStok(Connection conn, int barangId, int delta) throws SQLException {
        String sql = "UPDATE barang SET stok = stok + ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, delta);
            ps.setInt(2, barangId);
            ps.executeUpdate();
        }
    }

    private Barang mapRow(ResultSet rs) throws SQLException {
        Barang b = new Barang();
        b.setId(rs.getInt("id"));
        b.setKodeBarang(rs.getString("kode_barang"));
        b.setNamaBarang(rs.getString("nama_barang"));
        b.setKategori(rs.getString("kategori"));
        b.setSatuan(rs.getString("satuan"));
        b.setHargaBeli(rs.getDouble("harga_beli"));
        b.setHargaJual(rs.getDouble("harga_jual"));
        b.setStok(rs.getInt("stok"));
        b.setStokMinimum(rs.getInt("stok_minimum"));
        b.setOtorisasiHargaRendah(rs.getBoolean("otorisasi_harga_rendah"));
        b.setAlasanOtorisasiHarga(rs.getString("alasan_otorisasi_harga"));
        b.setAktif(rs.getBoolean("aktif"));
        return b;
    }
}
