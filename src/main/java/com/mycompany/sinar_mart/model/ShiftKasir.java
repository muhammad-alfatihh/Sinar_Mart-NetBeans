package com.mycompany.sinar_mart.model;

import java.time.LocalDateTime;

public class ShiftKasir {
    private int id;
    private int kasirId;
    private String namaKasir;
    private String namaShift; // SHIFT_1 / SHIFT_2
    private LocalDateTime waktuBuka;
    private LocalDateTime waktuTutup;
    private double modalAwal;
    private double totalTunai;
    private double totalQris;
    private double totalTransfer;
    private double totalReturTunai;
    private int jumlahTransaksi;
    private double uangSeharusnya;
    private Double uangFisik;
    private Double selisih;
    private String catatanKasir;
    private String status; // TERBUKA / TERTUTUP
    private boolean terkunci;

    public double hitungUangSeharusnya() {
        return modalAwal + totalTunai - totalReturTunai;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getKasirId() { return kasirId; }
    public void setKasirId(int kasirId) { this.kasirId = kasirId; }

    public String getNamaKasir() { return namaKasir; }
    public void setNamaKasir(String namaKasir) { this.namaKasir = namaKasir; }

    public String getNamaShift() { return namaShift; }
    public void setNamaShift(String namaShift) { this.namaShift = namaShift; }

    public LocalDateTime getWaktuBuka() { return waktuBuka; }
    public void setWaktuBuka(LocalDateTime waktuBuka) { this.waktuBuka = waktuBuka; }

    public LocalDateTime getWaktuTutup() { return waktuTutup; }
    public void setWaktuTutup(LocalDateTime waktuTutup) { this.waktuTutup = waktuTutup; }

    public double getModalAwal() { return modalAwal; }
    public void setModalAwal(double modalAwal) { this.modalAwal = modalAwal; }

    public double getTotalTunai() { return totalTunai; }
    public void setTotalTunai(double totalTunai) { this.totalTunai = totalTunai; }

    public double getTotalQris() { return totalQris; }
    public void setTotalQris(double totalQris) { this.totalQris = totalQris; }

    public double getTotalTransfer() { return totalTransfer; }
    public void setTotalTransfer(double totalTransfer) { this.totalTransfer = totalTransfer; }

    public double getTotalReturTunai() { return totalReturTunai; }
    public void setTotalReturTunai(double totalReturTunai) { this.totalReturTunai = totalReturTunai; }

    public int getJumlahTransaksi() { return jumlahTransaksi; }
    public void setJumlahTransaksi(int jumlahTransaksi) { this.jumlahTransaksi = jumlahTransaksi; }

    public double getUangSeharusnya() { return uangSeharusnya; }
    public void setUangSeharusnya(double uangSeharusnya) { this.uangSeharusnya = uangSeharusnya; }

    public Double getUangFisik() { return uangFisik; }
    public void setUangFisik(Double uangFisik) { this.uangFisik = uangFisik; }

    public Double getSelisih() { return selisih; }
    public void setSelisih(Double selisih) { this.selisih = selisih; }

    public String getCatatanKasir() { return catatanKasir; }
    public void setCatatanKasir(String catatanKasir) { this.catatanKasir = catatanKasir; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public boolean isTerkunci() { return terkunci; }
    public void setTerkunci(boolean terkunci) { this.terkunci = terkunci; }
}
