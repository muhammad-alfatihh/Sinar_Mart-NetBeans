package com.mycompany.sinar_mart.model;

import java.time.LocalDateTime;

public class KerugianBarang {
    private int id;
    private int returPelangganId;
    private String nomorRetur;
    private int barangId;
    private String namaBarang;
    private int qty;
    private double nilaiKerugian;
    private String keterangan;
    private LocalDateTime tanggalCatat;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getReturPelangganId() { return returPelangganId; }
    public void setReturPelangganId(int returPelangganId) { this.returPelangganId = returPelangganId; }

    public String getNomorRetur() { return nomorRetur; }
    public void setNomorRetur(String nomorRetur) { this.nomorRetur = nomorRetur; }

    public int getBarangId() { return barangId; }
    public void setBarangId(int barangId) { this.barangId = barangId; }

    public String getNamaBarang() { return namaBarang; }
    public void setNamaBarang(String namaBarang) { this.namaBarang = namaBarang; }

    public int getQty() { return qty; }
    public void setQty(int qty) { this.qty = qty; }

    public double getNilaiKerugian() { return nilaiKerugian; }
    public void setNilaiKerugian(double nilaiKerugian) { this.nilaiKerugian = nilaiKerugian; }

    public String getKeterangan() { return keterangan; }
    public void setKeterangan(String keterangan) { this.keterangan = keterangan; }

    public LocalDateTime getTanggalCatat() { return tanggalCatat; }
    public void setTanggalCatat(LocalDateTime tanggalCatat) { this.tanggalCatat = tanggalCatat; }
}
