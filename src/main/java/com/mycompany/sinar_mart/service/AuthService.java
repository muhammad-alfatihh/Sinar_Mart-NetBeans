package com.mycompany.sinar_mart.service;

import com.mycompany.sinar_mart.config.SessionManager;
import com.mycompany.sinar_mart.dao.AuditLogDAO;
import com.mycompany.sinar_mart.dao.PenggunaDAO;
import com.mycompany.sinar_mart.dao.ShiftDAO;
import com.mycompany.sinar_mart.model.Pengguna;
import com.mycompany.sinar_mart.model.ShiftKasir;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.SQLException;
import java.util.List;

public class AuthService {

    private final PenggunaDAO penggunaDAO = new PenggunaDAO();
    private final ShiftDAO shiftDAO = new ShiftDAO();
    private final AuditLogDAO auditLogDAO = new AuditLogDAO();

    public static String sha256(String raw) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(raw.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException("Gagal hashing password", e);
        }
    }

    public Pengguna login(String username, String password) throws SQLException {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            throw new IllegalArgumentException("Username dan password wajib diisi.");
        }
        Pengguna user = penggunaDAO.authenticate(username.trim(), sha256(password));
        if (user == null) {
            throw new IllegalArgumentException("Username atau password salah, atau akun tidak aktif.");
        }
        SessionManager.setCurrentUser(user);
        if ("KASIR".equals(user.getRole()) || "PEMILIK".equals(user.getRole())) {
            ShiftKasir active = shiftDAO.findActiveShiftByKasir(user.getId());
            SessionManager.setActiveShift(active);
        }
        auditLogDAO.record(user, "LOGIN", "PENGGUNA", String.valueOf(user.getId()),
                "Login berhasil sebagai " + user.getRoleDisplayName());
        return user;
    }

    public void logout() {
        Pengguna user = SessionManager.getCurrentUser();
        if (user != null) {
            auditLogDAO.record(user, "LOGOUT", "PENGGUNA", String.valueOf(user.getId()),
                    "Logout dari aplikasi");
        }
        SessionManager.logout();
    }

    public List<Pengguna> getAllUsers() throws SQLException {
        SessionManager.requireAccess(SessionManager.MODUL_PENGGUNA);
        return penggunaDAO.findAll();
    }

    public void createUser(String username, String password, String namaLengkap, String role, Integer pemasokId) throws SQLException {
        SessionManager.requireAccess(SessionManager.MODUL_PENGGUNA);
        if (username == null || username.isBlank() || password == null || password.length() < 4) {
            throw new IllegalArgumentException("Username wajib diisi dan password minimal 4 karakter.");
        }
        if ("PEMASOK".equals(role) && pemasokId == null) {
            throw new IllegalArgumentException("Akun Pemasok wajib ditautkan ke salah satu data pemasok.");
        }
        penggunaDAO.insert(username.trim(), sha256(password), namaLengkap.trim(), role, pemasokId);
        auditLogDAO.record(SessionManager.getCurrentUser(), "TAMBAH_PENGGUNA", "PENGGUNA", username.trim(),
                "Menambah akun baru " + username + " (" + role + ")");
    }
}
