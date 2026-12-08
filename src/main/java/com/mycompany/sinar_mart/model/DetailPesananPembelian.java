package com.mycompany.sinar_mart.model;

public class DetailPesananPembelian {
    private int id;
    private int poId;
    private int barangId;
    private String kodeBarang;
    private String namaBarang;
    private int qtyPesan;
    private double hargaBeli;
    private double subtotal;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getPoId() { return poId; }
    public void setPoId(int poId) { this.poId = poId; }

    public int getBarangId() { return barangId; }
    public void setBarangId(int barangId) { this.barangId = barangId; }

    public String getKodeBarang() { return kodeBarang; }
    public void setKodeBarang(String kodeBarang) { this.kodeBarang = kodeBarang; }

    public String getNamaBarang() { return namaBarang; }
    public void setNamaBarang(String namaBarang) { this.namaBarang = namaBarang; }

    public int getQtyPesan() { return qtyPesan; }
    public void setQtyPesan(int qtyPesan) {
        this.qtyPesan = qtyPesan;
        this.subtotal = this.qtyPesan * this.hargaBeli;
    }

    public double getHargaBeli() { return hargaBeli; }
    public void setHargaBeli(double hargaBeli) {
        this.hargaBeli = hargaBeli;
        this.subtotal = this.qtyPesan * this.hargaBeli;
    }

    public double getSubtotal() { return subtotal; }
    public void setSubtotal(double subtotal) { this.subtotal = subtotal; }
}
