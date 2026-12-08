package com.mycompany.sinar_mart.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class PesananPembelian {
    private int id;
    private String nomorPo;
    private int pemasokId;
    private String namaPemasok;
    private int adminGudangId;
    private String namaAdminGudang;
    private LocalDateTime tanggalPo;
    private double totalEstimasi;
    private String status; // MENUNGGU_PENERIMAAN, MENUNGGU_VERIFIKASI_PEMILIK, SELESAI, DIBATALKAN
    private String catatan;
    private List<DetailPesananPembelian> items = new ArrayList<>();

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getNomorPo() { return nomorPo; }
    public void setNomorPo(String nomorPo) { this.nomorPo = nomorPo; }

    public int getPemasokId() { return pemasokId; }
    public void setPemasokId(int pemasokId) { this.pemasokId = pemasokId; }

    public String getNamaPemasok() { return namaPemasok; }
    public void setNamaPemasok(String namaPemasok) { this.namaPemasok = namaPemasok; }

    public int getAdminGudangId() { return adminGudangId; }
    public void setAdminGudangId(int adminGudangId) { this.adminGudangId = adminGudangId; }

    public String getNamaAdminGudang() { return namaAdminGudang; }
    public void setNamaAdminGudang(String namaAdminGudang) { this.namaAdminGudang = namaAdminGudang; }

    public LocalDateTime getTanggalPo() { return tanggalPo; }
    public void setTanggalPo(LocalDateTime tanggalPo) { this.tanggalPo = tanggalPo; }

    public double getTotalEstimasi() { return totalEstimasi; }
    public void setTotalEstimasi(double totalEstimasi) { this.totalEstimasi = totalEstimasi; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getCatatan() { return catatan; }
    public void setCatatan(String catatan) { this.catatan = catatan; }

    public List<DetailPesananPembelian> getItems() { return items; }
    public void setItems(List<DetailPesananPembelian> items) { this.items = items; }
}
