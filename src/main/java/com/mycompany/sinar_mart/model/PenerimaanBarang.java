package com.mycompany.sinar_mart.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class PenerimaanBarang {
    private int id;
    private String nomorFaktur;
    private int poId;
    private String nomorPo;
    private int pemasokId;
    private String namaPemasok;
    private int adminGudangId;
    private String namaAdminGudang;
    private LocalDateTime tanggalTerima;
    private String metodeBayar; // TUNAI, UTANG_DAGANG
    private LocalDate tanggalJatuhTempo;
    private String statusBayar; // LUNAS, BELUM_LUNAS
    private LocalDateTime tanggalLunas;
    private double totalTagihan;
    private String statusVerifikasi; // MENUNGGU_VERIFIKASI_PEMILIK, TERVERIFIKASI, DITOLAK
    private Integer pemilikVerifikasiId;
    private LocalDateTime tanggalVerifikasi;
    private String catatanPenerimaan;
    private String catatanPemilik;
    private List<DetailPenerimaanBarang> items = new ArrayList<>();

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getNomorFaktur() { return nomorFaktur; }
    public void setNomorFaktur(String nomorFaktur) { this.nomorFaktur = nomorFaktur; }

    public int getPoId() { return poId; }
    public void setPoId(int poId) { this.poId = poId; }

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

    public LocalDateTime getTanggalTerima() { return tanggalTerima; }
    public void setTanggalTerima(LocalDateTime tanggalTerima) { this.tanggalTerima = tanggalTerima; }

    public String getMetodeBayar() { return metodeBayar; }
    public void setMetodeBayar(String metodeBayar) { this.metodeBayar = metodeBayar; }

    public LocalDate getTanggalJatuhTempo() { return tanggalJatuhTempo; }
    public void setTanggalJatuhTempo(LocalDate tanggalJatuhTempo) { this.tanggalJatuhTempo = tanggalJatuhTempo; }

    public String getStatusBayar() { return statusBayar; }
    public void setStatusBayar(String statusBayar) { this.statusBayar = statusBayar; }

    public LocalDateTime getTanggalLunas() { return tanggalLunas; }
    public void setTanggalLunas(LocalDateTime tanggalLunas) { this.tanggalLunas = tanggalLunas; }

    public double getTotalTagihan() { return totalTagihan; }
    public void setTotalTagihan(double totalTagihan) { this.totalTagihan = totalTagihan; }

    public String getStatusVerifikasi() { return statusVerifikasi; }
    public void setStatusVerifikasi(String statusVerifikasi) { this.statusVerifikasi = statusVerifikasi; }

    public Integer getPemilikVerifikasiId() { return pemilikVerifikasiId; }
    public void setPemilikVerifikasiId(Integer pemilikVerifikasiId) { this.pemilikVerifikasiId = pemilikVerifikasiId; }

    public LocalDateTime getTanggalVerifikasi() { return tanggalVerifikasi; }
    public void setTanggalVerifikasi(LocalDateTime tanggalVerifikasi) { this.tanggalVerifikasi = tanggalVerifikasi; }

    public String getCatatanPenerimaan() { return catatanPenerimaan; }
    public void setCatatanPenerimaan(String catatanPenerimaan) { this.catatanPenerimaan = catatanPenerimaan; }

    public String getCatatanPemilik() { return catatanPemilik; }
    public void setCatatanPemilik(String catatanPemilik) { this.catatanPemilik = catatanPemilik; }

    public List<DetailPenerimaanBarang> getItems() { return items; }
    public void setItems(List<DetailPenerimaanBarang> items) { this.items = items; }
}
