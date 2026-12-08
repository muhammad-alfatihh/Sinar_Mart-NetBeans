package com.mycompany.sinar_mart.model;

import java.time.LocalDateTime;

public class CatatanKasShift {
    private int id;
    private int shiftId;
    private LocalDateTime waktuCatat;
    private double nominal;
    private String tujuan;
    private boolean disetujuiPemilik;
    private Integer pemilikId;
    private String statusKlarifikasi; // TERVERIFIKASI, PERLU_KLARIFIKASI, DIKLARIFIKASI
    private String catatanKlarifikasi;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getShiftId() { return shiftId; }
    public void setShiftId(int shiftId) { this.shiftId = shiftId; }

    public LocalDateTime getWaktuCatat() { return waktuCatat; }
    public void setWaktuCatat(LocalDateTime waktuCatat) { this.waktuCatat = waktuCatat; }

    public double getNominal() { return nominal; }
    public void setNominal(double nominal) { this.nominal = nominal; }

    public String getTujuan() { return tujuan; }
    public void setTujuan(String tujuan) { this.tujuan = tujuan; }

    public boolean isDisetujuiPemilik() { return disetujuiPemilik; }
    public void setDisetujuiPemilik(boolean disetujuiPemilik) { this.disetujuiPemilik = disetujuiPemilik; }

    public Integer getPemilikId() { return pemilikId; }
    public void setPemilikId(Integer pemilikId) { this.pemilikId = pemilikId; }

    public String getStatusKlarifikasi() { return statusKlarifikasi; }
    public void setStatusKlarifikasi(String statusKlarifikasi) { this.statusKlarifikasi = statusKlarifikasi; }

    public String getCatatanKlarifikasi() { return catatanKlarifikasi; }
    public void setCatatanKlarifikasi(String catatanKlarifikasi) { this.catatanKlarifikasi = catatanKlarifikasi; }
}
