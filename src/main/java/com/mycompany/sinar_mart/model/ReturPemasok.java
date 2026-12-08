package com.mycompany.sinar_mart.model;

import java.time.LocalDateTime;

public class ReturPemasok {
    private int id;
    private int penerimaanId;
    private String nomorFaktur;
    private int pemasokId;
    private String namaPemasok;
    private int barangId;
    private String namaBarang;
    private int qtyRetur;
    private String alasan;
    private String status;
    private LocalDateTime tanggalRetur;
    private int disetujuiOleh;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getPenerimaanId() { return penerimaanId; }
    public void setPenerimaanId(int penerimaanId) { this.penerimaanId = penerimaanId; }

    public String getNomorFaktur() { return nomorFaktur; }
    public void setNomorFaktur(String nomorFaktur) { this.nomorFaktur = nomorFaktur; }

    public int getPemasokId() { return pemasokId; }
    public void setPemasokId(int pemasokId) { this.pemasokId = pemasokId; }

    public String getNamaPemasok() { return namaPemasok; }
    public void setNamaPemasok(String namaPemasok) { this.namaPemasok = namaPemasok; }

    public int getBarangId() { return barangId; }
    public void setBarangId(int barangId) { this.barangId = barangId; }

    public String getNamaBarang() { return namaBarang; }
    public void setNamaBarang(String namaBarang) { this.namaBarang = namaBarang; }

    public int getQtyRetur() { return qtyRetur; }
    public void setQtyRetur(int qtyRetur) { this.qtyRetur = qtyRetur; }

    public String getAlasan() { return alasan; }
    public void setAlasan(String alasan) { this.alasan = alasan; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public LocalDateTime getTanggalRetur() { return tanggalRetur; }
    public void setTanggalRetur(LocalDateTime tanggalRetur) { this.tanggalRetur = tanggalRetur; }

    public int getDisetujuiOleh() { return disetujuiOleh; }
    public void setDisetujuiOleh(int disetujuiOleh) { this.disetujuiOleh = disetujuiOleh; }
}
