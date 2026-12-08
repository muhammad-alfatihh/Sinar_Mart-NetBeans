package com.mycompany.sinar_mart.model;

/**
 * Turunan Pembayaran untuk metode Non-Tunai (QRIS atau Transfer Bank).
 */
public class NonTunai extends Pembayaran {

    private final String metode; // QRIS atau TRANSFER
    private final String nomorReferensi;
    private final boolean buktiDiterima;

    public NonTunai(String metode, String nomorReferensi, boolean buktiDiterima) {
        super(0);
        this.metode = metode;
        this.nomorReferensi = nomorReferensi;
        this.buktiDiterima = buktiDiterima;
    }

    @Override
    public void validasi(Transaksi transaksi) {
        if (!"QRIS".equals(metode) && !"TRANSFER".equals(metode)) {
            throw new IllegalArgumentException("Metode non-tunai harus QRIS atau TRANSFER.");
        }
        if (nomorReferensi == null || nomorReferensi.isBlank()) {
            throw new IllegalArgumentException("Nomor referensi bukti pembayaran " + metode + " wajib diisi.");
        }
        if (!buktiDiterima) {
            throw new IllegalArgumentException("Bukti pembayaran " + metode + " belum dikonfirmasi lunas.");
        }
        this.nominalDibayar = transaksi.hitungTotal();
    }

    @Override
    public double hitungKembalian(Transaksi transaksi) {
        return 0;
    }

    @Override
    public String getMetode() {
        return metode;
    }

    @Override
    public String getNomorReferensi() {
        return nomorReferensi;
    }
}
