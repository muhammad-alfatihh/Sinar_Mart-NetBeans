package com.mycompany.sinar_mart.dao;

import com.mycompany.sinar_mart.config.DatabaseConfig;
import com.mycompany.sinar_mart.model.CatatanKasShift;
import com.mycompany.sinar_mart.model.ShiftKasir;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class ShiftDAO {

    public ShiftKasir findActiveShiftByKasir(int kasirId) throws SQLException {
        String sql = "SELECT s.*, u.nama_lengkap AS nama_kasir FROM shift_kasir s "
                + "JOIN pengguna u ON s.kasir_id = u.id "
                + "WHERE s.kasir_id = ? AND s.status = 'TERBUKA' ORDER BY s.waktu_buka DESC LIMIT 1";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, kasirId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    ShiftKasir shift = mapRow(rs);
                    recomputeLiveTotals(conn, shift);
                    return shift;
                }
            }
        }
        return null;
    }

    public List<ShiftKasir> findAll(Integer kasirIdFilter) throws SQLException {
        List<ShiftKasir> list = new ArrayList<>();
        String sql = "SELECT s.*, u.nama_lengkap AS nama_kasir FROM shift_kasir s "
                + "JOIN pengguna u ON s.kasir_id = u.id "
                + (kasirIdFilter != null ? "WHERE s.kasir_id = ? " : "")
                + "ORDER BY s.waktu_buka DESC";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (kasirIdFilter != null) {
                ps.setInt(1, kasirIdFilter);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ShiftKasir shift = mapRow(rs);
                    if ("TERBUKA".equals(shift.getStatus())) {
                        recomputeLiveTotals(conn, shift);
                    }
                    list.add(shift);
                }
            }
        }
        return list;
    }

    public ShiftKasir findById(int shiftId) throws SQLException {
        String sql = "SELECT s.*, u.nama_lengkap AS nama_kasir FROM shift_kasir s "
                + "JOIN pengguna u ON s.kasir_id = u.id WHERE s.id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, shiftId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    ShiftKasir shift = mapRow(rs);
                    if ("TERBUKA".equals(shift.getStatus())) {
                        recomputeLiveTotals(conn, shift);
                    }
                    return shift;
                }
            }
        }
        return null;
    }

    public int openShift(int kasirId, String namaShift, double modalAwal) throws SQLException {
        String sql = "INSERT INTO shift_kasir (kasir_id, nama_shift, waktu_buka, modal_awal, uang_seharusnya, status, terkunci) "
                + "VALUES (?, ?, NOW(), ?, ?, 'TERBUKA', FALSE)";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, kasirId);
            ps.setString(2, namaShift);
            ps.setDouble(3, modalAwal);
            ps.setDouble(4, modalAwal);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        return 0;
    }

    public void closeShift(ShiftKasir shift) throws SQLException {
        String sql = "UPDATE shift_kasir SET waktu_tutup = NOW(), total_tunai = ?, total_qris = ?, total_transfer = ?, "
                + "total_retur_tunai = ?, jumlah_transaksi = ?, uang_seharusnya = ?, uang_fisik = ?, selisih = ?, "
                + "catatan_kasir = ?, status = 'TERTUTUP', terkunci = TRUE WHERE id = ? AND terkunci = FALSE";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDouble(1, shift.getTotalTunai());
            ps.setDouble(2, shift.getTotalQris());
            ps.setDouble(3, shift.getTotalTransfer());
            ps.setDouble(4, shift.getTotalReturTunai());
            ps.setInt(5, shift.getJumlahTransaksi());
            ps.setDouble(6, shift.getUangSeharusnya());
            ps.setDouble(7, shift.getUangFisik());
            ps.setDouble(8, shift.getSelisih());
            ps.setString(9, shift.getCatatanKasir());
            ps.setInt(10, shift.getId());
            int updated = ps.executeUpdate();
            if (updated == 0) {
                throw new SQLException("Shift sudah terkunci dan tidak dapat diubah.");
            }
        }
    }

    public void insertCatatanKas(CatatanKasShift catatan) throws SQLException {
        String sql = "INSERT INTO catatan_kas_shift (shift_id, waktu_catat, nominal, tujuan, disetujui_pemilik, pemilik_id, status_klarifikasi, catatan_klarifikasi) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, catatan.getShiftId());
            if (catatan.getWaktuCatat() != null) {
                ps.setTimestamp(2, Timestamp.valueOf(catatan.getWaktuCatat()));
            } else {
                ps.setNull(2, Types.TIMESTAMP);
            }
            ps.setDouble(3, catatan.getNominal());
            ps.setString(4, catatan.getTujuan());
            ps.setBoolean(5, catatan.isDisetujuiPemilik());
            if (catatan.getPemilikId() != null) {
                ps.setInt(6, catatan.getPemilikId());
            } else {
                ps.setNull(6, Types.INTEGER);
            }
            ps.setString(7, catatan.getStatusKlarifikasi());
            ps.setString(8, catatan.getCatatanKlarifikasi());
            ps.executeUpdate();
        }
    }

    public List<CatatanKasShift> findCatatanByShift(int shiftId) throws SQLException {
        List<CatatanKasShift> list = new ArrayList<>();
        String sql = "SELECT * FROM catatan_kas_shift WHERE shift_id = ? ORDER BY id DESC";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, shiftId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    CatatanKasShift c = new CatatanKasShift();
                    c.setId(rs.getInt("id"));
                    c.setShiftId(rs.getInt("shift_id"));
                    Timestamp ts = rs.getTimestamp("waktu_catat");
                    c.setWaktuCatat(ts != null ? ts.toLocalDateTime() : null);
                    c.setNominal(rs.getDouble("nominal"));
                    c.setTujuan(rs.getString("tujuan"));
                    c.setDisetujuiPemilik(rs.getBoolean("disetujui_pemilik"));
                    int pid = rs.getInt("pemilik_id");
                    c.setPemilikId(rs.wasNull() ? null : pid);
                    c.setStatusKlarifikasi(rs.getString("status_klarifikasi"));
                    c.setCatatanKlarifikasi(rs.getString("catatan_klarifikasi"));
                    list.add(c);
                }
            }
        }
        return list;
    }

    public void klarifikasiCatatan(int catatanId, int pemilikId, String catatanKlarifikasi, boolean setujui) throws SQLException {
        String sql = "UPDATE catatan_kas_shift SET disetujui_pemilik = ?, pemilik_id = ?, status_klarifikasi = 'DIKLARIFIKASI', catatan_klarifikasi = ? WHERE id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, setujui);
            ps.setInt(2, pemilikId);
            ps.setString(3, catatanKlarifikasi);
            ps.setInt(4, catatanId);
            ps.executeUpdate();
        }
    }

    private void recomputeLiveTotals(Connection conn, ShiftKasir shift) throws SQLException {
        String sql = "SELECT "
                + "COUNT(*) AS jml, "
                + "COALESCE(SUM(CASE WHEN metode_bayar = 'TUNAI' THEN total_bayar ELSE 0 END), 0) AS tunai, "
                + "COALESCE(SUM(CASE WHEN metode_bayar = 'QRIS' THEN total_bayar ELSE 0 END), 0) AS qris, "
                + "COALESCE(SUM(CASE WHEN metode_bayar = 'TRANSFER' THEN total_bayar ELSE 0 END), 0) AS transfer "
                + "FROM transaksi WHERE shift_id = ? AND status_duplikat <> 'DIDUGA_DUPLIKAT'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, shift.getId());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    shift.setJumlahTransaksi(rs.getInt("jml"));
                    shift.setTotalTunai(rs.getDouble("tunai"));
                    shift.setTotalQris(rs.getDouble("qris"));
                    shift.setTotalTransfer(rs.getDouble("transfer"));
                }
            }
        }
        String sqlRetur = "SELECT COALESCE(SUM(r.nominal_refund), 0) AS total_retur "
                + "FROM retur_pelanggan r JOIN transaksi t ON r.transaksi_id = t.id "
                + "WHERE t.shift_id = ? AND r.status = 'DISETUJUI' AND r.jenis_penyelesaian = 'PENGEMBALIAN_UANG'";
        try (PreparedStatement ps = conn.prepareStatement(sqlRetur)) {
            ps.setInt(1, shift.getId());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    shift.setTotalReturTunai(rs.getDouble("total_retur"));
                }
            }
        }
        shift.setUangSeharusnya(shift.hitungUangSeharusnya());
    }

    private ShiftKasir mapRow(ResultSet rs) throws SQLException {
        ShiftKasir s = new ShiftKasir();
        s.setId(rs.getInt("id"));
        s.setKasirId(rs.getInt("kasir_id"));
        s.setNamaKasir(rs.getString("nama_kasir"));
        s.setNamaShift(rs.getString("nama_shift"));
        Timestamp tb = rs.getTimestamp("waktu_buka");
        if (tb != null) s.setWaktuBuka(tb.toLocalDateTime());
        Timestamp tt = rs.getTimestamp("waktu_tutup");
        if (tt != null) s.setWaktuTutup(tt.toLocalDateTime());
        s.setModalAwal(rs.getDouble("modal_awal"));
        s.setTotalTunai(rs.getDouble("total_tunai"));
        s.setTotalQris(rs.getDouble("total_qris"));
        s.setTotalTransfer(rs.getDouble("total_transfer"));
        s.setTotalReturTunai(rs.getDouble("total_retur_tunai"));
        s.setJumlahTransaksi(rs.getInt("jumlah_transaksi"));
        s.setUangSeharusnya(rs.getDouble("uang_seharusnya"));
        double uf = rs.getDouble("uang_fisik");
        s.setUangFisik(rs.wasNull() ? null : uf);
        double sel = rs.getDouble("selisih");
        s.setSelisih(rs.wasNull() ? null : sel);
        s.setCatatanKasir(rs.getString("catatan_kasir"));
        s.setStatus(rs.getString("status"));
        s.setTerkunci(rs.getBoolean("terkunci"));
        return s;
    }
}
