package com.mycompany.sinar_mart.dao;

import com.mycompany.sinar_mart.config.DatabaseConfig;
import com.mycompany.sinar_mart.model.KerugianBarang;
import com.mycompany.sinar_mart.model.ReturPelanggan;
import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class ReturDAO {

    public String generateNextNomorRetur(Connection conn, LocalDate tanggal) throws SQLException {
        String prefix = "RTR-" + tanggal.format(DateTimeFormatter.ofPattern("yyyyMMdd")) + "-";
        String sql = "SELECT nomor_retur FROM retur_pelanggan WHERE nomor_retur LIKE ? ORDER BY nomor_retur DESC LIMIT 1 FOR UPDATE";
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

    public int countAlreadyReturnedQty(Connection conn, int transaksiId, int barangId) throws SQLException {
        String sql = "SELECT COALESCE(SUM(qty_retur), 0) FROM retur_pelanggan "
                + "WHERE transaksi_id = ? AND barang_id = ? AND status IN ('MENUNGGU_PERSETUJUAN', 'DISETUJUI')";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, transaksiId);
            ps.setInt(2, barangId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public List<ReturPelanggan> findAll() throws SQLException {
        List<ReturPelanggan> list = new ArrayList<>();
        String sql = "SELECT r.*, t.nomor_transaksi, b.nama_barang, u.nama_lengkap AS nama_kasir "
                + "FROM retur_pelanggan r "
                + "JOIN transaksi t ON r.transaksi_id = t.id "
                + "JOIN barang b ON r.barang_id = b.id "
                + "JOIN pengguna u ON r.kasir_id = u.id "
                + "ORDER BY r.tanggal_pengajuan DESC, r.id DESC";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public ReturPelanggan findById(int id) throws SQLException {
        String sql = "SELECT r.*, t.nomor_transaksi, b.nama_barang, u.nama_lengkap AS nama_kasir "
                + "FROM retur_pelanggan r "
                + "JOIN transaksi t ON r.transaksi_id = t.id "
                + "JOIN barang b ON r.barang_id = b.id "
                + "JOIN pengguna u ON r.kasir_id = u.id WHERE r.id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapRow(rs);
            }
        }
        return null;
    }

    public List<KerugianBarang> findAllKerugian() throws SQLException {
        List<KerugianBarang> list = new ArrayList<>();
        String sql = "SELECT k.*, r.nomor_retur, b.nama_barang FROM kerugian_barang k "
                + "JOIN retur_pelanggan r ON k.retur_pelanggan_id = r.id "
                + "JOIN barang b ON k.barang_id = b.id ORDER BY k.tanggal_catat DESC";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                KerugianBarang k = new KerugianBarang();
                k.setId(rs.getInt("id"));
                k.setReturPelangganId(rs.getInt("retur_pelanggan_id"));
                k.setNomorRetur(rs.getString("nomor_retur"));
                k.setBarangId(rs.getInt("barang_id"));
                k.setNamaBarang(rs.getString("nama_barang"));
                k.setQty(rs.getInt("qty"));
                k.setNilaiKerugian(rs.getDouble("nilai_kerugian"));
                k.setKeterangan(rs.getString("keterangan"));
                Timestamp ts = rs.getTimestamp("tanggal_catat");
                if (ts != null) k.setTanggalCatat(ts.toLocalDateTime());
                list.add(k);
            }
        }
        return list;
    }

    private ReturPelanggan mapRow(ResultSet rs) throws SQLException {
        ReturPelanggan r = new ReturPelanggan();
        r.setId(rs.getInt("id"));
        r.setNomorRetur(rs.getString("nomor_retur"));
        r.setTransaksiId(rs.getInt("transaksi_id"));
        r.setNomorTransaksi(rs.getString("nomor_transaksi"));
        r.setBarangId(rs.getInt("barang_id"));
        r.setNamaBarang(rs.getString("nama_barang"));
        r.setQtyRetur(rs.getInt("qty_retur"));
        r.setKondisiBarang(rs.getString("kondisi_barang"));
        r.setJenisPenyelesaian(rs.getString("jenis_penyelesaian"));
        r.setNominalRefund(rs.getDouble("nominal_refund"));
        r.setAlasan(rs.getString("alasan"));
        r.setKasirId(rs.getInt("kasir_id"));
        r.setNamaKasir(rs.getString("nama_kasir"));
        Timestamp tp = rs.getTimestamp("tanggal_pengajuan");
        if (tp != null) r.setTanggalPengajuan(tp.toLocalDateTime());
        r.setStatus(rs.getString("status"));
        int pid = rs.getInt("pemilik_id");
        r.setPemilikId(rs.wasNull() ? null : pid);
        Timestamp tk = rs.getTimestamp("tanggal_keputusan");
        if (tk != null) r.setTanggalKeputusan(tk.toLocalDateTime());
        r.setCatatanPemilik(rs.getString("catatan_pemilik"));
        return r;
    }
}
