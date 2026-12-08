package com.mycompany.sinar_mart.model;

import com.mycompany.sinar_mart.service.KasirService;

/**
 * Turunan Pembayaran untuk metode Tunai (Aturan 4: tunai kurang ditolak, kelebihan jadi kembalian).
 */
public class Tunai extends Pembayaran {

    public Tunai(double uangDiterima) {
        super(uangDiterima);
    }

    @Override
    public void validasi(Transaksi transaksi) {
        double total = transaksi.hitungTotal();
        if (nominalDibayar < total) {
            throw new IllegalArgumentException(
                    String.format("Pembayaran tunai kurang! Total: %s, Uang diterima: %s",
                            KasirService.formatRupiah(total),
                            KasirService.formatRupiah(nominalDibayar)));
        }
    }

    @Override
    public double hitungKembalian(Transaksi transaksi) {
        double selisih = nominalDibayar - transaksi.hitungTotal();
        return Math.max(0, selisih);
    }

    @Override
    public String getMetode() {
        return "TUNAI";
    }
}
