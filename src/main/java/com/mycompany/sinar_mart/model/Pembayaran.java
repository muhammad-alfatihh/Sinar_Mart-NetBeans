package com.mycompany.sinar_mart.model;

/**
 * Kelas abstrak induk Pembayaran (Tugas 1 - Pewarisan & Polimorfisme).
 * Diturunkan menjadi Tunai dan NonTunai.
 */
public abstract class Pembayaran {
    protected double nominalDibayar;
    protected String status; // MENUNGGU / LUNAS

    public Pembayaran(double nominalDibayar) {
        this.nominalDibayar = nominalDibayar;
        this.status = "MENUNGGU";
    }

    /**
     * Memvalidasi kecukupan & kelengkapan pembayaran terhadap total Transaksi.
     */
    public abstract void validasi(Transaksi transaksi);

    /**
     * Menghitung kembalian berdasarkan total Transaksi.
     */
    public abstract double hitungKembalian(Transaksi transaksi);

    /**
     * Nama metode bayar: TUNAI, QRIS, atau TRANSFER.
     */
    public abstract String getMetode();

    public String getNomorReferensi() {
        return null;
    }

    public double getNominalDibayar() {
        return nominalDibayar;
    }

    public String getStatus() {
        return status;
    }

    public void tandaiLunas() {
        this.status = "LUNAS";
    }
}
