package com.mycompany.sinar_mart.service;

import com.mycompany.sinar_mart.config.DatabaseConfig;
import com.mycompany.sinar_mart.config.SessionManager;
import com.mycompany.sinar_mart.dao.*;
import com.mycompany.sinar_mart.model.*;
import java.io.IOException;
import java.sql.*;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Service Penjualan Kasir, Pembayaran (Tunai/NonTunai), Shift, AntreanKirim (JSON lokal),
 * LayananServer (Online/Offline/Respons Hilang + Idempotensi), dan Penandaan Duplikat.
 */
public class KasirService {

    public static final double BATAS_DISKON_OTOMATIS = 100000.0;
    public static final double PERSEN_DISKON_OTOMATIS = 5.0;

    private final ShiftDAO shiftDAO = new ShiftDAO();
    private final TransaksiDAO transaksiDAO = new TransaksiDAO();
    private final BarangDAO barangDAO = new BarangDAO();
    private final AuditLogDAO auditLogDAO = new AuditLogDAO();

    private final LayananServer layananServer = LayananServer.getInstance();
    private final AntreanKirim antreanKirim = AntreanKirim.getInstance();

    public LayananServer getLayananServer() {
        return layananServer;
    }

    public AntreanKirim getAntreanKirim() {
        return antreanKirim;
    }

    public List<Transaksi> getOfflineQueue() {
        List<Transaksi> pending = new ArrayList<>();
        for (Transaksi t : antreanKirim.getRiwayatLokal()) {
            if ("Menunggu kirim".equals(t.getStatusKirim())) {
                pending.add(t);
            }
        }
        return pending;
    }

    public ShiftKasir bukaShift(String namaShift, double modalAwal) throws SQLException {
        SessionManager.requireAccess(SessionManager.MODUL_SHIFT);
        Pengguna user = SessionManager.getCurrentUser();
        if (modalAwal < 0) {
            throw new IllegalArgumentException("Modal awal tidak boleh negatif.");
        }
        ShiftKasir existing = shiftDAO.findActiveShiftByKasir(user.getId());
        if (existing != null) {
            throw new IllegalStateException(
                    "Kasir masih memiliki shift aktif (" + existing.getNamaShift() + ", dibuka "
                    + existing.getWaktuBuka().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
                    + "). Tutup shift tersebut sebelum membuka shift baru.");
        }
        int id = shiftDAO.openShift(user.getId(), namaShift, modalAwal);
        ShiftKasir shift = shiftDAO.findById(id);
        SessionManager.setActiveShift(shift);
        auditLogDAO.record(user, "BUKA_SHIFT", "SHIFT", String.valueOf(id),
                String.format("Shift %s dibuka oleh %s dengan modal awal Rp%.0f", namaShift, user.getNamaLengkap(), modalAwal));
        return shift;
    }

    public ShiftKasir getActiveShift() throws SQLException {
        Pengguna user = SessionManager.getCurrentUser();
        if (user == null) return null;
        ShiftKasir s = shiftDAO.findActiveShiftByKasir(user.getId());
        SessionManager.setActiveShift(s);
        return s;
    }

    public void tambahCatatanKasShift(int shiftId, LocalDateTime waktuCatat, double nominal, String tujuan, boolean disetujuiPemilik) throws SQLException {
        SessionManager.requireAccess(SessionManager.MODUL_SHIFT);
        if (nominal <= 0) {
            throw new IllegalArgumentException("Nominal catatan kas harus lebih dari 0.");
        }
        CatatanKasShift c = new CatatanKasShift();
        c.setShiftId(shiftId);
        c.setWaktuCatat(waktuCatat);
        c.setNominal(nominal);
        c.setTujuan(tujuan);
        c.setDisetujuiPemilik(disetujuiPemilik);
        boolean lengkap = (waktuCatat != null) && (tujuan != null && !tujuan.isBlank()) && disetujuiPemilik;
        c.setStatusKlarifikasi(lengkap ? "TERVERIFIKASI" : "PERLU_KLARIFIKASI");
        shiftDAO.insertCatatanKas(c);

        auditLogDAO.record(SessionManager.getCurrentUser(), "CATAT_KAS_SHIFT", "SHIFT", String.valueOf(shiftId),
                String.format("Catatan kas Rp%.0f (Tujuan: %s, Status: %s)", nominal,
                        (tujuan == null || tujuan.isBlank()) ? "KOSONG" : tujuan, c.getStatusKlarifikasi()));
    }

    public ShiftKasir tutupShift(int shiftId, double uangFisik, String catatanKasir) throws SQLException {
        SessionManager.requireAccess(SessionManager.MODUL_SHIFT);
        Pengguna user = SessionManager.getCurrentUser();
        if (uangFisik < 0) {
            throw new IllegalArgumentException("Uang fisik tidak boleh negatif.");
        }
        ShiftKasir shift = shiftDAO.findById(shiftId);
        if (shift == null) {
            throw new IllegalArgumentException("Shift tidak ditemukan.");
        }
        if (shift.isTerkunci() || "TERTUTUP".equals(shift.getStatus())) {
            throw new IllegalStateException("Shift sudah ditutup dan terkunci, tidak dapat diubah.");
        }

        double uangSeharusnya = shift.hitungUangSeharusnya();
        double selisih = uangFisik - uangSeharusnya;

        shift.setUangSeharusnya(uangSeharusnya);
        shift.setUangFisik(uangFisik);
        shift.setSelisih(selisih);
        shift.setCatatanKasir(catatanKasir);

        shiftDAO.closeShift(shift);
        SessionManager.setActiveShift(null);

        auditLogDAO.record(user, "TUTUP_SHIFT", "SHIFT", String.valueOf(shiftId),
                String.format("Shift %s ditutup & dikunci. Seharusnya: Rp%.0f, Fisik: Rp%.0f, Selisih: Rp%.0f",
                        shift.getNamaShift(), uangSeharusnya, uangFisik, selisih));
        return shiftDAO.findById(shiftId);
    }

    public void klarifikasiCatatanKas(int catatanId, boolean setujui, String catatanKlarifikasi) throws SQLException {
        Pengguna user = SessionManager.getCurrentUser();
        if (user == null || !"PEMILIK".equals(user.getRole())) {
            throw new SecurityException("Hanya Pemilik yang dapat mengklarifikasi catatan kas shift.");
        }
        shiftDAO.klarifikasiCatatan(catatanId, user.getId(), catatanKlarifikasi, setujui);
        auditLogDAO.record(user, "KLARIFIKASI_KAS_SHIFT", "CATATAN_KAS", String.valueOf(catatanId),
                "Klarifikasi Pemilik (" + (setujui ? "Disetujui" : "Tidak Disetujui") + "): " + catatanKlarifikasi);
    }

    public double hitungDiskonPersen(double subtotal, Double diskonManualPersen, Pengguna user) {
        if (diskonManualPersen != null && diskonManualPersen > 0) {
            if (user == null || !"PEMILIK".equals(user.getRole())) {
                throw new SecurityException("Diskon manual selain aturan otomatis 5% hanya dapat diberikan oleh Pemilik.");
            }
            if (diskonManualPersen > 100) {
                throw new IllegalArgumentException("Diskon tidak boleh lebih dari 100%.");
            }
            return diskonManualPersen;
        }
        return subtotal > BATAS_DISKON_OTOMATIS ? PERSEN_DISKON_OTOMATIS : 0.0;
    }

    public Transaksi prosesTransaksi(
            List<DetailTransaksi> keranjang,
            String metodeBayar,
            double uangDiterima,
            String nomorReferensi,
            Double diskonManualPersen,
            String alasanDiskonManual,
            String idempotencyKey,
            boolean simulasiOffline
    ) throws SQLException {
        return prosesTransaksi(keranjang, metodeBayar, uangDiterima, nomorReferensi,
                diskonManualPersen, alasanDiskonManual, idempotencyKey, simulasiOffline, true);
    }

    /**
     * Memproses transaksi melalui objek Transaksi, Pembayaran (Tunai/NonTunai), AntreanKirim, dan LayananServer.
     * Parameter buktiNonTunaiLunas menegakkan P4c & Skenario 21 (konfirmasi bukti bayar QRIS/Transfer sebelum status Lunas).
     */
    public Transaksi prosesTransaksi(
            List<DetailTransaksi> keranjang,
            String metodeBayar,
            double uangDiterima,
            String nomorReferensi,
            Double diskonManualPersen,
            String alasanDiskonManual,
            String idempotencyKey,
            boolean simulasiOffline,
            boolean buktiNonTunaiLunas
    ) throws SQLException {
        SessionManager.requireAccess(SessionManager.MODUL_KASIR);
        Pengguna user = SessionManager.getCurrentUser();

        ShiftKasir shift = shiftDAO.findActiveShiftByKasir(user.getId());
        if (shift == null) {
            throw new IllegalStateException("Shift kasir belum dibuka! Silakan buka shift terlebih dahulu.");
        }
        if (keranjang == null || keranjang.isEmpty()) {
            throw new IllegalArgumentException("Keranjang belanja masih kosong.");
        }

        // Bangun objek Transaksi OOP dan validasi stok Barang
        Transaksi trx = new Transaksi();
        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            trx.setIdempotencyKey(idempotencyKey);
        }
        trx.setShiftId(shift.getId());
        trx.setKasirId(user.getId());
        trx.setNamaKasir(user.getNamaLengkap());

        for (DetailTransaksi item : keranjang) {
            Barang b = barangDAO.findById(item.getBarangId());
            if (b == null || !b.isAktif()) {
                throw new IllegalArgumentException("Barang '" + item.getNamaBarangSnapshot() + "' tidak ditemukan atau nonaktif.");
            }
            trx.tambahBarang(b, item.getQty());
        }

        // Hitung subtotal, diskon (Aturan 3), dan total
        double subtotal = trx.hitungSubtotal();
        double diskonPersen = hitungDiskonPersen(subtotal, diskonManualPersen, user);
        double diskonNominal = Math.round(subtotal * (diskonPersen / 100.0));
        trx.setDiskonPersen(diskonPersen);
        trx.setDiskonNominal(diskonNominal);
        trx.setTotalBayar(subtotal - diskonNominal);
        if (diskonManualPersen != null && diskonManualPersen > 0) {
            trx.setAlasanDiskon("Diskon Pemilik " + diskonPersen + "%: " + (alasanDiskonManual == null ? "-" : alasanDiskonManual));
        } else if (diskonPersen > 0) {
            trx.setAlasanDiskon("Diskon otomatis 5% (> Rp100.000)");
        }

        // Gunakan hierarki Pembayaran (Tunai / NonTunai) untuk memvalidasi & melunasi Transaksi
        Pembayaran pembayaran;
        if ("TUNAI".equals(metodeBayar)) {
            pembayaran = new Tunai(uangDiterima);
        } else if ("QRIS".equals(metodeBayar) || "TRANSFER".equals(metodeBayar)) {
            pembayaran = new NonTunai(metodeBayar, nomorReferensi, buktiNonTunaiLunas);
        } else {
            throw new IllegalArgumentException("Metode pembayaran tidak valid: " + metodeBayar);
        }

        // Validasi pembayaran (menghormati diskon manual pemilik bila ada)
        double totalFinal = trx.getTotalBayar();
        if ("TUNAI".equals(metodeBayar)) {
            if (uangDiterima < totalFinal) {
                throw new IllegalArgumentException(
                        String.format("Pembayaran tunai kurang! Total: %s, Uang diterima: %s",
                                formatRupiah(totalFinal), formatRupiah(uangDiterima)));
            }
            pembayaran.tandaiLunas();
            trx.setMetodeBayar("TUNAI");
            trx.setUangDiterima(uangDiterima);
            trx.setKembalian(uangDiterima - totalFinal);
            trx.setStatus("LUNAS");
        } else {
            pembayaran.validasi(trx);
            pembayaran.tandaiLunas();
            trx.setMetodeBayar(pembayaran.getMetode());
            trx.setUangDiterima(totalFinal);
            trx.setKembalian(0);
            trx.setNomorReferensi(pembayaran.getNomorReferensi());
            trx.setStatus("LUNAS");
        }
        trx.setStrukDicetak(true);

        // Jika offline (baik via parameter maupun status LayananServer) -> simpan ke AntreanKirim JSON lokal
        if (simulasiOffline || !layananServer.isOnline()) {
            antreanKirim.tambahKeAntrean(trx);
            return trx;
        }

        // Kirim ke LayananServer (jika koneksi terputus / respons hilang, masuk antrean lokal untuk kirim ulang aman!)
        try {
            LayananServer.HasilKirim hasil = layananServer.terimaTransaksi(trx, user);
            Transaksi saved = hasil.getTransaksi();
            saved.setStrukDicetak(true);
            antreanKirim.catatRiwayatLokal(saved, "Terkirim");
            return saved;
        } catch (IOException ioEx) {
            // Respons hilang atau koneksi tiba-tiba putus -> simpan ke antrean lokal dengan kunci unik yang sama!
            antreanKirim.tambahKeAntrean(trx);
            return trx;
        }
    }

    /**
     * Mengirim ulang seluruh antrean lokal ke LayananServer secara aman (idempoten).
     */
    public List<Transaksi> sinkronkanAntreanOffline() throws SQLException {
        Pengguna user = SessionManager.getCurrentUser();
        boolean wasOffline = !layananServer.isOnline();
        if (wasOffline) {
            layananServer.setOnline(true);
        }
        try {
            List<LayananServer.HasilKirim> hasil = antreanKirim.kirimSemua(layananServer, user);
            List<Transaksi> synced = new ArrayList<>();
            for (LayananServer.HasilKirim h : hasil) {
                synced.add(h.getTransaksi());
            }
            return synced;
        } catch (SQLException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new SQLException("Gagal sinkronisasi antrean: " + ex.getMessage(), ex);
        }
    }

    public void ubahAtauHapusTransaksiLunas(int transaksiId) {
        throw new UnsupportedOperationException(
                "Transaksi yang sudah lunas terkunci dan tidak boleh diubah atau dihapus (Aturan 6). Gunakan modul Retur untuk koreksi.");
    }

    public void tandaiStatusDuplikat(int transaksiId, String statusDuplikat, String alasan) throws SQLException {
        Pengguna user = SessionManager.getCurrentUser();
        if (user == null || !"PEMILIK".equals(user.getRole())) {
            throw new SecurityException("Hanya Pemilik yang berwenang menandai status duplikat transaksi.");
        }
        if (alasan == null || alasan.isBlank()) {
            throw new IllegalArgumentException("Alasan penandaan wajib diisi.");
        }
        Transaksi trx = transaksiDAO.findById(transaksiId);
        if (trx == null) {
            throw new IllegalArgumentException("Transaksi tidak ditemukan.");
        }
        try (Connection conn = DatabaseConfig.getConnection()) {
            conn.setAutoCommit(false);
            try {
                transaksiDAO.updateStatusDuplikat(conn, transaksiId, statusDuplikat, alasan.trim(), user.getId());
                auditLogDAO.record(conn, user, "TANDAI_" + statusDuplikat, "TRANSAKSI", trx.getNomorTransaksi(),
                        String.format("Transaksi %s ditandai '%s' (tanpa mengubah/menghapus transaksi lunas). Alasan: %s",
                                trx.getNomorTransaksi(), statusDuplikat, alasan.trim()));
                conn.commit();
            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            }
        }
    }

    public static String formatStruk(Transaksi t) {
        StringBuilder sb = new StringBuilder();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        sb.append("        TOKO SINAR MART\n");
        sb.append("   Jl. Mawar No. 12, Kota Contoh\n");
        sb.append("----------------------------------\n");
        sb.append(String.format("No   : %s\n", t.getNomorTransaksi()));
        sb.append(String.format("Tgl  : %s\n", t.getTanggalWaktu() != null ? t.getTanggalWaktu().format(fmt) : "-"));
        sb.append(String.format("Kasir: %s\n", t.getNamaKasir() != null ? t.getNamaKasir() : "-"));
        sb.append("----------------------------------\n");
        for (DetailTransaksi d : t.getItems()) {
            String nama = d.getNamaBarangSnapshot();
            if (nama.length() > 15) nama = nama.substring(0, 15);
            sb.append(String.format("%-15s %2d x %6s %7s\n",
                    nama, d.getQty(), formatAngka(d.getHargaJualSnapshot()), formatAngka(d.getSubtotal())));
        }
        sb.append("----------------------------------\n");
        sb.append(String.format("%-18s %15s\n", "Subtotal", formatAngka(t.getSubtotal())));
        if (t.getDiskonNominal() > 0) {
            String lblDiskon = String.format("Diskon %.0f%%", t.getDiskonPersen());
            sb.append(String.format("%-18s %15s\n", lblDiskon, "-" + formatAngka(t.getDiskonNominal())));
        }
        sb.append(String.format("%-18s %15s\n", "TOTAL", formatAngka(t.getTotalBayar())));
        if ("TUNAI".equals(t.getMetodeBayar())) {
            sb.append(String.format("%-18s %15s\n", "Tunai", formatAngka(t.getUangDiterima())));
            sb.append(String.format("%-18s %15s\n", "Kembali", formatAngka(t.getKembalian())));
        } else {
            sb.append(String.format("%-18s %15s\n", t.getMetodeBayar(), formatAngka(t.getTotalBayar())));
            sb.append(String.format("Ref  : %s\n", t.getNomorReferensi() == null ? "-" : t.getNomorReferensi()));
            sb.append(String.format("%-18s %15s\n", "Status", "LUNAS"));
        }
        sb.append("----------------------------------\n");
        sb.append("  Terima kasih, selamat belanja\n");
        return sb.toString();
    }

    public static String formatAngka(double val) {
        DecimalFormatSymbols sym = new DecimalFormatSymbols(Locale.of("id", "ID"));
        sym.setGroupingSeparator('.');
        sym.setDecimalSeparator(',');
        DecimalFormat df = new DecimalFormat("#,##0", sym);
        return df.format(val);
    }

    public static String formatRupiah(double val) {
        return "Rp" + formatAngka(val);
    }
}
