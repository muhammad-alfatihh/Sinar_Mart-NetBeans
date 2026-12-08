package com.mycompany.sinar_mart.dao;

import com.mycompany.sinar_mart.config.DatabaseConfig;
import com.mycompany.sinar_mart.model.*;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class PenggunaDAO {

    public Pengguna authenticate(String username, String passwordHash) throws SQLException {
        String sql = "SELECT id, username, nama_lengkap, role, pemasok_id, aktif "
                + "FROM pengguna WHERE username = ? AND password_hash = ? AND aktif = TRUE";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, passwordHash);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    public List<Pengguna> findAll() throws SQLException {
        List<Pengguna> list = new ArrayList<>();
        String sql = "SELECT id, username, nama_lengkap, role, pemasok_id, aktif FROM pengguna ORDER BY id";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public void insert(String username, String passwordHash, String namaLengkap, String role, Integer pemasokId) throws SQLException {
        String sql = "INSERT INTO pengguna (username, password_hash, nama_lengkap, role, pemasok_id, aktif) VALUES (?, ?, ?, ?, ?, TRUE)";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, passwordHash);
            ps.setString(3, namaLengkap);
            ps.setString(4, role);
            if (pemasokId != null) {
                ps.setInt(5, pemasokId);
            } else {
                ps.setNull(5, Types.INTEGER);
            }
            ps.executeUpdate();
        }
    }

    public void setAktif(int id, boolean aktif) throws SQLException {
        String sql = "UPDATE pengguna SET aktif = ? WHERE id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, aktif);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    private Pengguna mapRow(ResultSet rs) throws SQLException {
        int id = rs.getInt("id");
        String username = rs.getString("username");
        String nama = rs.getString("nama_lengkap");
        String role = rs.getString("role");
        int pid = rs.getInt("pemasok_id");
        Integer pemasokId = rs.wasNull() ? null : pid;
        boolean aktif = rs.getBoolean("aktif");

        return switch (role) {
            case "PEMILIK" -> new Pemilik(id, username, nama, aktif);
            case "ADMIN_GUDANG" -> new AdminGudang(id, username, nama, aktif);
            case "KASIR" -> new Kasir(id, username, nama, aktif);
            case "PEMASOK" -> new PemasokUser(id, username, nama, pemasokId, aktif);
            default -> throw new IllegalStateException("Role tidak dikenal: " + role);
        };
    }
}
