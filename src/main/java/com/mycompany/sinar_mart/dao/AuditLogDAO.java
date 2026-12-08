package com.mycompany.sinar_mart.dao;

import com.mycompany.sinar_mart.config.DatabaseConfig;
import com.mycompany.sinar_mart.model.AuditLog;
import com.mycompany.sinar_mart.model.Pengguna;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class AuditLogDAO {

    public void record(Pengguna user, String aksi, String entitas, String entitasId, String detail) {
        String sql = "INSERT INTO audit_log (pengguna_id, username, role, aksi, entitas, entitas_id, detail) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (user != null) {
                ps.setInt(1, user.getId());
                ps.setString(2, user.getUsername());
                ps.setString(3, user.getRole());
            } else {
                ps.setNull(1, Types.INTEGER);
                ps.setString(2, "SYSTEM");
                ps.setString(3, "SYSTEM");
            }
            ps.setString(4, aksi);
            ps.setString(5, entitas);
            ps.setString(6, entitasId);
            ps.setString(7, detail);
            ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Gagal mencatat audit log: " + e.getMessage());
        }
    }

    public void record(Connection conn, Pengguna user, String aksi, String entitas, String entitasId, String detail) throws SQLException {
        String sql = "INSERT INTO audit_log (pengguna_id, username, role, aksi, entitas, entitas_id, detail) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            if (user != null) {
                ps.setInt(1, user.getId());
                ps.setString(2, user.getUsername());
                ps.setString(3, user.getRole());
            } else {
                ps.setNull(1, Types.INTEGER);
                ps.setString(2, "SYSTEM");
                ps.setString(3, "SYSTEM");
            }
            ps.setString(4, aksi);
            ps.setString(5, entitas);
            ps.setString(6, entitasId);
            ps.setString(7, detail);
            ps.executeUpdate();
        }
    }

    public List<AuditLog> findRecent(int limit) throws SQLException {
        List<AuditLog> list = new ArrayList<>();
        String sql = "SELECT * FROM audit_log ORDER BY waktu DESC, id DESC LIMIT ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    AuditLog log = new AuditLog();
                    log.setId(rs.getInt("id"));
                    Timestamp ts = rs.getTimestamp("waktu");
                    if (ts != null) log.setWaktu(ts.toLocalDateTime());
                    int uid = rs.getInt("pengguna_id");
                    log.setPenggunaId(rs.wasNull() ? null : uid);
                    log.setUsername(rs.getString("username"));
                    log.setRole(rs.getString("role"));
                    log.setAksi(rs.getString("aksi"));
                    log.setEntitas(rs.getString("entitas"));
                    log.setEntitasId(rs.getString("entitas_id"));
                    log.setDetail(rs.getString("detail"));
                    list.add(log);
                }
            }
        }
        return list;
    }
}
