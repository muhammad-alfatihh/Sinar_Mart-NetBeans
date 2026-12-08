package com.mycompany.sinar_mart.model;

public class DetailTransaksi {
    private int id;
    private int transaksiId;
    private int barangId;
    private String kodeBarangSnapshot;
    private String namaBarangSnapshot;
    private int qty;
    private double hargaBeliSnapshot;
    private double hargaJualSnapshot;
    private double subtotal;

    public DetailTransaksi() {
    }

    public DetailTransaksi(Barang barang, int qty) {
        this.barangId = barang.getId();
        this.kodeBarangSnapshot = barang.getKodeBarang();
        this.namaBarangSnapshot = barang.getNamaBarang();
        this.qty = qty;
        this.hargaBeliSnapshot = barang.getHargaBeli();
        this.hargaJualSnapshot = barang.getHargaJual();
        this.subtotal = barang.getHargaJual() * qty;
    }

    public void recalculateSubtotal() {
        this.subtotal = this.hargaJualSnapshot * this.qty;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getTransaksiId() { return transaksiId; }
    public void setTransaksiId(int transaksiId) { this.transaksiId = transaksiId; }

    public int getBarangId() { return barangId; }
    public void setBarangId(int barangId) { this.barangId = barangId; }

    public String getKodeBarangSnapshot() { return kodeBarangSnapshot; }
    public void setKodeBarangSnapshot(String kodeBarangSnapshot) { this.kodeBarangSnapshot = kodeBarangSnapshot; }

    public String getNamaBarangSnapshot() { return namaBarangSnapshot; }
    public void setNamaBarangSnapshot(String namaBarangSnapshot) { this.namaBarangSnapshot = namaBarangSnapshot; }

    public int getQty() { return qty; }
    public void setQty(int qty) {
        this.qty = qty;
        recalculateSubtotal();
    }

    public double getHargaBeliSnapshot() { return hargaBeliSnapshot; }
    public void setHargaBeliSnapshot(double hargaBeliSnapshot) { this.hargaBeliSnapshot = hargaBeliSnapshot; }

    public double getHargaJualSnapshot() { return hargaJualSnapshot; }
    public void setHargaJualSnapshot(double hargaJualSnapshot) {
        this.hargaJualSnapshot = hargaJualSnapshot;
        recalculateSubtotal();
    }

    public double getSubtotal() { return subtotal; }
    public void setSubtotal(double subtotal) { this.subtotal = subtotal; }
}
