package com.mycompany.sinar_mart.model;

import com.mycompany.sinar_mart.service.KasirService;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Kelas Struk - Dibuat dari objek Transaksi, menghasilkan format struk sesuai contoh soal
 * dan menyimpan berkas .txt dengan jaminan tercetak satu kali per transaksi (Tugas 1 & 3).
 */
public class Struk {

    private final Transaksi transaksi;
    private final String konten;
    private boolean sudahDicetak;

    public Struk(Transaksi transaksi) {
        if (transaksi == null) {
            throw new IllegalArgumentException("Transaksi tidak boleh null saat membuat Struk.");
        }
        this.transaksi = transaksi;
        this.konten = KasirService.formatStruk(transaksi);
        this.sudahDicetak = false;
    }

    public String getKonten() {
        return konten;
    }

    public Transaksi getTransaksi() {
        return transaksi;
    }

    public boolean isSudahDicetak() {
        return sudahDicetak;
    }

    public String cetakSekali() {
        if (!sudahDicetak) {
            sudahDicetak = true;
        }
        return konten;
    }

    public Path simpanKeTxt(Path targetFile) throws IOException {
        if (targetFile.getParent() != null) {
            Files.createDirectories(targetFile.getParent());
        }
        Files.writeString(targetFile, konten, StandardCharsets.UTF_8);
        this.sudahDicetak = true;
        return targetFile;
    }
}
