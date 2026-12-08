package com.mycompany.sinar_mart.service;

import com.mycompany.sinar_mart.model.DetailTransaksi;
import com.mycompany.sinar_mart.model.Pengguna;
import com.mycompany.sinar_mart.model.Transaksi;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Kelas AntreanKirim - Mengelola riwayat transaksi lokal kasir (Menunggu kirim / Terkirim),
 * penyimpanan lokal ke berkas JSON (data/antrean_lokal.json), dan sinkronisasi aman ke LayananServer (Tugas 1 & 4).
 */
public class AntreanKirim {

    private static final Path DEFAULT_JSON_PATH = Paths.get("data", "antrean_lokal.json");
    private static final AntreanKirim INSTANCE = new AntreanKirim();

    private final List<Transaksi> riwayatLokal = new ArrayList<>();
    private final List<String> logKirim = new ArrayList<>();
    private Path storagePath = DEFAULT_JSON_PATH;

    private AntreanKirim() {
    }

    public static AntreanKirim getInstance() {
        return INSTANCE;
    }

    public void setStoragePath(Path path) {
        this.storagePath = path;
    }

    public Path getStoragePath() {
        return storagePath;
    }

    public synchronized void clear() {
        riwayatLokal.clear();
        logKirim.clear();
        simpanKeJson();
    }

    /**
     * Menambahkan transaksi ke riwayat lokal (dengan status "Menunggu kirim" atau "Terkirim")
     * dan menyimpannya ke berkas JSON lokal tanpa menduplikasi kunci unik yang sama.
     */
    public synchronized void catatRiwayatLokal(Transaksi trx, String statusKirim) {
        trx.setStatusKirim(statusKirim);
        for (int i = 0; i < riwayatLokal.size(); i++) {
            if (Objects.equals(riwayatLokal.get(i).getKunciUnik(), trx.getKunciUnik())) {
                riwayatLokal.set(i, trx);
                simpanKeJson();
                return;
            }
        }
        riwayatLokal.add(trx);
        simpanKeJson();
    }

    /**
     * Menambahkan transaksi offline ke antrean lokal dengan status "Menunggu kirim".
     */
    public synchronized void tambahKeAntrean(Transaksi trx) {
        if (trx.getNomorTransaksi() == null || trx.getNomorTransaksi().isBlank()) {
            String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
            trx.setNomorTransaksi("LOKAL-" + ts + "-" + (riwayatLokal.size() + 1));
        }
        catatRiwayatLokal(trx, "Menunggu kirim");
        logKirim.add("Antre offline: " + trx.getNomorTransaksi() + " (kunci=" + trx.getKunciUnik() + ") tersimpan ke " + storagePath);
    }

    public synchronized List<Transaksi> getRiwayatLokal() {
        return new ArrayList<>(riwayatLokal);
    }

    public synchronized int jumlahMenungguKirim() {
        int count = 0;
        for (Transaksi t : riwayatLokal) {
            if ("Menunggu kirim".equals(t.getStatusKirim())) {
                count++;
            }
        }
        return count;
    }

    public synchronized List<String> getLogKirim() {
        return new ArrayList<>(logKirim);
    }

    /**
     * Mengirim semua transaksi berstatus "Menunggu kirim" ke LayananServer secara idempoten.
     */
    public synchronized List<LayananServer.HasilKirim> kirimSemua(LayananServer server, Pengguna user) throws Exception {
        if (!server.isOnline()) {
            throw new IOException("Tidak dapat mengirim antrean: LayananServer masih OFFLINE.");
        }
        List<LayananServer.HasilKirim> hasilList = new ArrayList<>();
        for (int i = 0; i < riwayatLokal.size(); i++) {
            Transaksi t = riwayatLokal.get(i);
            if ("Menunggu kirim".equals(t.getStatusKirim())) {
                LayananServer.HasilKirim hasil = server.terimaTransaksi(t, user);
                Transaksi serverTrx = hasil.getTransaksi();
                serverTrx.setStatusKirim("Terkirim");
                serverTrx.setStrukDicetak(true);
                riwayatLokal.set(i, serverTrx);
                logKirim.add((hasil.isDuplikatDiabaikan() ? "[IDEMPOTEN/AMAN] " : "[TERKIRIM] ")
                        + serverTrx.getNomorTransaksi() + " (kunci=" + serverTrx.getKunciUnik() + ") -> " + hasil.getPesan());
                hasilList.add(hasil);
            }
        }
        simpanKeJson();
        return hasilList;
    }

    /**
     * Menyimpan seluruh riwayat/antrean lokal ke berkas JSON (Tugas 4a).
     */
    public synchronized void simpanKeJson() {
        try {
            if (storagePath.getParent() != null) {
                Files.createDirectories(storagePath.getParent());
            }
            StringBuilder sb = new StringBuilder();
            sb.append("[\n");
            for (int i = 0; i < riwayatLokal.size(); i++) {
                Transaksi t = riwayatLokal.get(i);
                sb.append("  {\n");
                sb.append("    \"nomorTransaksi\": \"").append(esc(t.getNomorTransaksi())).append("\",\n");
                sb.append("    \"kunciUnik\": \"").append(esc(t.getKunciUnik())).append("\",\n");
                sb.append("    \"kasir\": \"").append(esc(t.getNamaKasir())).append("\",\n");
                sb.append("    \"waktu\": \"").append(t.getTanggalWaktu() != null ? t.getTanggalWaktu().toString() : "").append("\",\n");
                sb.append("    \"subtotal\": ").append((long) t.getSubtotal()).append(",\n");
                sb.append("    \"diskon\": ").append((long) t.getDiskonNominal()).append(",\n");
                sb.append("    \"totalBayar\": ").append((long) t.getTotalBayar()).append(",\n");
                sb.append("    \"metodeBayar\": \"").append(esc(t.getMetodeBayar())).append("\",\n");
                sb.append("    \"statusKirim\": \"").append(esc(t.getStatusKirim())).append("\",\n");
                sb.append("    \"strukDicetak\": ").append(t.isStrukDicetak()).append(",\n");
                sb.append("    \"items\": [");
                for (int j = 0; j < t.getItems().size(); j++) {
                    DetailTransaksi d = t.getItems().get(j);
                    if (j > 0) sb.append(", ");
                    sb.append("{\"kode\":\"").append(esc(d.getKodeBarangSnapshot()))
                            .append("\",\"nama\":\"").append(esc(d.getNamaBarangSnapshot()))
                            .append("\",\"qty\":").append(d.getQty())
                            .append(",\"subtotal\":").append((long) d.getSubtotal()).append("}");
                }
                sb.append("]\n");
                sb.append("  }").append(i < riwayatLokal.size() - 1 ? "," : "").append("\n");
            }
            sb.append("]\n");
            Files.writeString(storagePath, sb.toString(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("Gagal menyimpan antrean lokal JSON: " + e.getMessage());
        }
    }

    private String esc(String s) {
        return s == null ? "" : s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
