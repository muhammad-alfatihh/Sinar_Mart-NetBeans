package com.mycompany.sinar_mart.model;

import java.time.LocalDateTime;

public class ReturPelanggan {
    private int id;
    private String nomorRetur;
    private int transaksiId;
    private String nomorTransaksi;
    private int barangId;
    private String namaBarang;
    private int qtyRetur;
    private String kondisiBarang; // LAYAK_JUAL, RUSAK, KEDALUWARSA, SALAH_BELI
    private String jenisPenyelesaian; // PENGEMBALIAN_UANG, TUKAR_BARANG
    private double nominalRefund;
    private String alasan;
    private int kasirId;
    private String namaKasir;
    private LocalDateTime tanggalPengajuan;
    private String status; // MENUNGGU_PERSETUJUAN, DISETUJUI, DITOLAK
    private Integer pemilikId;
    private LocalDateTime tanggalKeputusan;
    private String catatanPemilik;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getNomorRetur() { return nomorRetur; }
    public void setNomorRetur(String nomorRetur) { this.nomorRetur = nomorRetur; }

    public int getTransaksiId() { return transaksiId; }
    public void setTransaksiId(int transaksiId) { this.transaksiId = transaksiId; }

    public String getNomorTransaksi() { return nomorTransaksi; }
    public void setNomorTransaksi(String nomorTransaksi) { this.nomorTransaksi = nomorTransaksi; }

    public int getBarangId() { return barangId; }
    public void setBarangId(int barangId) { this.barangId = barangId; }

    public String getNamaBarang() { return namaBarang; }
    public void setNamaBarang(String namaBarang) { this.namaBarang = namaBarang; }

    public int getQtyRetur() { return qtyRetur; }
    public void setQtyRetur(int qtyRetur) { this.qtyRetur = qtyRetur; }

    public String getKondisiBarang() { return kondisiBarang; }
    public void setKondisiBarang(String kondisiBarang) { this.kondisiBarang = kondisiBarang; }

    public String getJenisPenyelesaian() { return jenisPenyelesaian; }
    public void setJenisPenyelesaian(String jenisPenyelesaian) { this.jenisPenyelesaian = jenisPenyelesaian; }

    public double getNominalRefund() { return nominalRefund; }
    public void setNominalRefund(double nominalRefund) { this.nominalRefund = nominalRefund; }

    public String getAlasan() { return alasan; }
    public void setAlasan(String alasan) { this.alasan = alasan; }

    public int getKasirId() { return kasirId; }
    public void setKasirId(int kasirId) { this.kasirId = kasirId; }

    public String getNamaKasir() { return namaKasir; }
    public void setNamaKasir(String namaKasir) { this.namaKasir = namaKasir; }

    public LocalDateTime getTanggalPengajuan() { return tanggalPengajuan; }
    public void setTanggalPengajuan(LocalDateTime tanggalPengajuan) { this.tanggalPengajuan = tanggalPengajuan; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Integer getPemilikId() { return pemilikId; }
    public void setPemilikId(Integer pemilikId) { this.pemilikId = pemilikId; }

    public LocalDateTime getTanggalKeputusan() { return tanggalKeputusan; }
    public void setTanggalKeputusan(LocalDateTime tanggalKeputusan) { this.tanggalKeputusan = tanggalKeputusan; }

    public String getCatatanPemilik() { return catatanPemilik; }
    public void setCatatanPemilik(String catatanPemilik) { this.catatanPemilik = catatanPemilik; }
}
