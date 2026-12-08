package com.mycompany.sinar_mart.service;

import com.mycompany.sinar_mart.config.DatabaseConfig;
import com.mycompany.sinar_mart.dao.AuditLogDAO;
import com.mycompany.sinar_mart.dao.BarangDAO;
import com.mycompany.sinar_mart.dao.TransaksiDAO;
import com.mycompany.sinar_mart.model.DetailTransaksi;
import com.mycompany.sinar_mart.model.Pengguna;
import com.mycompany.sinar_mart.model.Transaksi;
import java.io.IOException;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * LayananServer (Simulasi Server yang dapat dihidupkan/dimatikan dan mensimulasikan respons hilang).
 * Menjamin idempotensi melalui pemeriksaan kunci unik (idempotency_key) sehingga pengiriman ulang
 * TIDAK PERNAH menimbulkan transaksi ganda (Tugas 1 & Tugas 4).
 */
public class LayananServer {

    private static final LayananServer INSTANCE = new LayananServer();

    private boolean online = true;
    private boolean simulasiResponsHilang = false;
    private final Set<String> kunciDiterimaCache = Collections.synchronizedSet(new LinkedHashSet<>());
    private final List<String> serverLog = Collections.synchronizedList(new ArrayList<>());

    private final TransaksiDAO transaksiDAO = new TransaksiDAO();
    private final BarangDAO barangDAO = new BarangDAO();
    private final AuditLogDAO auditLogDAO = new AuditLogDAO();

    private LayananServer() {
    }

    public static LayananServer getInstance() {
        return INSTANCE;
    }

    public boolean isOnline() {
        return online;
    }

    public void setOnline(boolean online) {
        this.online = online;
        catatLog("Status LayananServer diubah menjadi: " + (online ? "ONLINE" : "OFFLINE"));
    }

    public boolean isSimulasiResponsHilang() {
        return simulasiResponsHilang;
    }

    public void setSimulasiResponsHilang(boolean simulasiResponsHilang) {
        this.simulasiResponsHilang = simulasiResponsHilang;
        catatLog("Mode Simulasi Respons Hilang: " + (simulasiResponsHilang ? "AKTIF" : "NONAKTIF"));
    }

    public List<String> getServerLog() {
        synchronized (serverLog) {
            return new ArrayList<>(serverLog);
        }
    }

    public void clearCacheForTest() {
        kunciDiterimaCache.clear();
        serverLog.clear();
    }

    private void catatLog(String pesan) {
        String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        serverLog.add("[" + ts + "] " + pesan);
    }

    /**
     * Menerima transaksi dari kasir/AntreanKirim dengan pemeriksaan kunci unik (idempotency_key).
     * Jika kunci sudah pernah diterima di DB atau cache, server mengabaikan pencatatan baru
     * dan mengembalikan transaksi yang sudah tersimpan (anti duplikat!).
     */
    public HasilKirim terimaTransaksi(Transaksi trx, Pengguna user) throws IOException, SQLException {
        if (!online) {
            catatLog("GAGAL TERIMA (" + trx.getKunciUnik() + "): Server sedang OFFLINE.");
            throw new IOException("Koneksi terputus (Server OFFLINE). Transaksi disimpan di antrean lokal.");
        }
        if (trx.getKunciUnik() == null || trx.getKunciUnik().isBlank()) {
            throw new IllegalArgumentException("Transaksi wajib memiliki kunci unik (idempotency key).");
        }

        try (Connection conn = DatabaseConfig.getConnection()) {
            conn.setAutoCommit(false);
            try {
                // Pemeriksaan kunci unik di database: abaikan jika sudah pernah diterima!
                Transaksi existing = transaksiDAO.findByIdempotencyKey(conn, trx.getKunciUnik());
                if (existing != null) {
                    kunciDiterimaCache.add(trx.getKunciUnik());
                    conn.rollback();
                    catatLog("DUPLIKAT DIABAIKAN: Kunci " + trx.getKunciUnik()
                            + " sudah tersimpan sebagai " + existing.getNomorTransaksi() + " (tidak dibuat transaksi ganda).");
                    return new HasilKirim(existing, true,
                            "Kunci unik sudah pernah diterima server (" + existing.getNomorTransaksi() + ") — duplikat diabaikan.");
                }

                // Kunci stok barang dan validasi ulang
                for (DetailTransaksi item : trx.getItems()) {
                    String sqlCheck = "SELECT nama_barang, stok, aktif FROM barang WHERE id = ? FOR UPDATE";
                    try (PreparedStatement ps = conn.prepareStatement(sqlCheck)) {
                        ps.setInt(1, item.getBarangId());
                        try (ResultSet rs = ps.executeQuery()) {
                            if (!rs.next() || !rs.getBoolean("aktif")) {
                                throw new IllegalArgumentException("Barang tidak aktif: " + item.getNamaBarangSnapshot());
                            }
                            int stok = rs.getInt("stok");
                            if (item.getQty() > stok) {
                                throw new IllegalArgumentException(
                                        String.format("Stok tidak mencukupi untuk '%s'! Diminta: %d, Tersedia: %d",
                                                rs.getString("nama_barang"), item.getQty(), stok));
                            }
                        }
                    }
                }

                // Generate nomor transaksi berurutan TRX-YYYYMMDD-XXXX
                String nomorTrx = transaksiDAO.generateNextNomorTransaksi(conn, LocalDate.now());

                int trxId;
                String sqlTrx = "INSERT INTO transaksi (nomor_transaksi, idempotency_key, shift_id, kasir_id, tanggal_waktu, "
                        + "subtotal, diskon_persen, diskon_nominal, alasan_diskon, total_bayar, metode_bayar, uang_diterima, kembalian, nomor_referensi, status) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'LUNAS')";
                try (PreparedStatement ps = conn.prepareStatement(sqlTrx, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, nomorTrx);
                    ps.setString(2, trx.getKunciUnik());
                    ps.setInt(3, trx.getShiftId());
                    ps.setInt(4, trx.getKasirId());
                    ps.setTimestamp(5, Timestamp.valueOf(trx.getTanggalWaktu() != null ? trx.getTanggalWaktu() : LocalDateTime.now()));
                    ps.setDouble(6, trx.getSubtotal());
                    ps.setDouble(7, trx.getDiskonPersen());
                    ps.setDouble(8, trx.getDiskonNominal());
                    ps.setString(9, trx.getAlasanDiskon());
                    ps.setDouble(10, trx.getTotalBayar());
                    ps.setString(11, trx.getMetodeBayar());
                    ps.setDouble(12, trx.getUangDiterima());
                    ps.setDouble(13, trx.getKembalian());
                    ps.setString(14, trx.getNomorReferensi());
                    ps.executeUpdate();
                    try (ResultSet rs = ps.getGeneratedKeys()) {
                        rs.next();
                        trxId = rs.getInt(1);
                    }
                }

                String sqlDet = "INSERT INTO detail_transaksi (transaksi_id, barang_id, kode_barang_snapshot, nama_barang_snapshot, qty, harga_beli_snapshot, harga_jual_snapshot, subtotal) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(sqlDet)) {
                    for (DetailTransaksi item : trx.getItems()) {
                        ps.setInt(1, trxId);
                        ps.setInt(2, item.getBarangId());
                        ps.setString(3, item.getKodeBarangSnapshot());
                        ps.setString(4, item.getNamaBarangSnapshot());
                        ps.setInt(5, item.getQty());
                        ps.setDouble(6, item.getHargaBeliSnapshot());
                        ps.setDouble(7, item.getHargaJualSnapshot());
                        ps.setDouble(8, item.getSubtotal());
                        ps.addBatch();

                        barangDAO.tambahStok(conn, item.getBarangId(), -item.getQty());
                    }
                    ps.executeBatch();
                }

                auditLogDAO.record(conn, user, "TRANSAKSI_LUNAS", "TRANSAKSI", nomorTrx,
                        String.format("Server menerima %s (kunci=%s) via %s, Total Rp%.0f",
                                nomorTrx, trx.getKunciUnik(), trx.getMetodeBayar(), trx.getTotalBayar()));

                conn.commit();
                kunciDiterimaCache.add(trx.getKunciUnik());

                Transaksi saved = transaksiDAO.findById(trxId);
                catatLog("TERSIMPAN BARU: " + nomorTrx + " (kunci=" + trx.getKunciUnik() + ", Total=" + KasirService.formatRupiah(saved.getTotalBayar()) + ")");

                // Simulasi skenario Bukti 1-2: server SUDAH menyimpan transaksi, tapi jaringan putus sebelum respons sampai ke kasir!
                if (simulasiResponsHilang) {
                    this.simulasiResponsHilang = false; // reset sekali pakai agar kirim ulang berikutnya berhasil terima respons
                    this.online = false;
                    catatLog("SIMULASI RESPONS HILANG: " + nomorTrx + " sudah masuk DB, tetapi koneksi terputus sebelum respons diterima kasir!");
                    throw new IOException("Koneksi terputus sebelum respons server diterima! Transaksi disimpan di antrean lokal untuk kirim ulang aman.");
                }

                return new HasilKirim(saved, false, "Transaksi berhasil disimpan ke server sebagai " + nomorTrx);
            } catch (IOException ex) {
                throw ex;
            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            }
        }
    }

    public static class HasilKirim {
        private final Transaksi transaksi;
        private final boolean duplikatDiabaikan;
        private final String pesan;

        public HasilKirim(Transaksi transaksi, boolean duplikatDiabaikan, String pesan) {
            this.transaksi = transaksi;
            this.duplikatDiabaikan = duplikatDiabaikan;
            this.pesan = pesan;
        }

        public Transaksi getTransaksi() { return transaksi; }
        public boolean isDuplikatDiabaikan() { return duplikatDiabaikan; }
        public String getPesan() { return pesan; }
    }
}
