package com.mycompany.sinar_mart.model;

import java.time.LocalDateTime;

/**
 * Kelas Shift (extends ShiftKasir) yang menyediakan operasi OOP buka/tutup/rekonsiliasi shift
 * sesuai spesifikasi Tugas 1 SAS PBTG.
 */
public class Shift extends ShiftKasir {

    public Shift() {
        super();
    }

    public Shift(int kasirId, String namaKasir, String namaShift, double modalAwal) {
        setKasirId(kasirId);
        setNamaKasir(namaKasir);
        setNamaShift(namaShift);
        setModalAwal(modalAwal);
        setWaktuBuka(LocalDateTime.now());
        setStatus("TERBUKA");
        setTerkunci(false);
        setUangSeharusnya(modalAwal);
    }

    public void catatPenjualan(Transaksi trx) {
        if (isTerkunci() || !"TERBUKA".equals(getStatus())) {
            throw new IllegalStateException("Shift sudah ditutup dan terkunci.");
        }
        setJumlahTransaksi(getJumlahTransaksi() + 1);
        switch (trx.getMetodeBayar()) {
            case "TUNAI" -> setTotalTunai(getTotalTunai() + trx.getTotalBayar());
            case "QRIS" -> setTotalQris(getTotalQris() + trx.getTotalBayar());
            case "TRANSFER" -> setTotalTransfer(getTotalTransfer() + trx.getTotalBayar());
        }
        setUangSeharusnya(hitungUangSeharusnya());
    }

    public double tutupDanKunci(double uangFisik, String catatan) {
        if (isTerkunci() || "TERTUTUP".equals(getStatus())) {
            throw new IllegalStateException("Shift sudah terkunci dan tidak dapat diubah.");
        }
        if (uangFisik < 0) {
            throw new IllegalArgumentException("Uang fisik tidak boleh negatif.");
        }
        double seharusnya = hitungUangSeharusnya();
        double selisihVal = uangFisik - seharusnya;
        setUangSeharusnya(seharusnya);
        setUangFisik(uangFisik);
        setSelisih(selisihVal);
        setCatatanKasir(catatan);
        setWaktuTutup(LocalDateTime.now());
        setStatus("TERTUTUP");
        setTerkunci(true);
        return selisihVal;
    }
}
