package com.mycompany.sinar_mart.dao;

import com.mycompany.sinar_mart.config.DatabaseConfig;
import com.mycompany.sinar_mart.model.Pemasok;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class PemasokDAO {

    public List<Pemasok> findAll(boolean onlyActive) throws SQLException {
        List<Pemasok> list = new ArrayList<>();
        String sql = "SELECT * FROM pemasok" + (onlyActive ? " WHERE aktif = TRUE" : "") + " ORDER BY kode_pemasok";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public Pemasok findById(int id) throws SQLException {
        String sql = "SELECT * FROM pemasok WHERE id = ?";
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

    public void insert(Pemasok p) throws SQLException {
        String sql = "INSERT INTO pemasok (kode_pemasok, nama_pemasok, kontak, telepon, alamat, kategori_produk, aktif) VALUES (?, ?, ?, ?, ?, ?, TRUE)";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, p.getKodePemasok());
            ps.setString(2, p.getNamaPemasok());
            ps.setString(3, p.getKontak());
            ps.setString(4, p.getTelepon());
            ps.setString(5, p.getAlamat());
            ps.setString(6, p.getKategoriProduk());
            ps.executeUpdate();
        }
    }

    private Pemasok mapRow(ResultSet rs) throws SQLException {
        Pemasok p = new Pemasok();
        p.setId(rs.getInt("id"));
        p.setKodePemasok(rs.getString("kode_pemasok"));
        p.setNamaPemasok(rs.getString("nama_pemasok"));
        p.setKontak(rs.getString("kontak"));
        p.setTelepon(rs.getString("telepon"));
        p.setAlamat(rs.getString("alamat"));
        p.setKategoriProduk(rs.getString("kategori_produk"));
        p.setAktif(rs.getBoolean("aktif"));
        return p;
    }
}
