package com.mycompany.sinar_mart.model;

public class DetailPenerimaanBarang {
    private int id;
    private int penerimaanId;
    private int barangId;
    private String kodeBarang;
    private String namaBarang;
    private int qtyFaktur;
    private int qtyBaik;
    private int qtyRusak;
    private double hargaBeli;
    private String keteranganKondisi;
    private boolean stokSudahDitambah;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getPenerimaanId() { return penerimaanId; }
    public void setPenerimaanId(int penerimaanId) { this.penerimaanId = penerimaanId; }

    public int getBarangId() { return barangId; }
    public void setBarangId(int barangId) { this.barangId = barangId; }

    public String getKodeBarang() { return kodeBarang; }
    public void setKodeBarang(String kodeBarang) { this.kodeBarang = kodeBarang; }

    public String getNamaBarang() { return namaBarang; }
    public void setNamaBarang(String namaBarang) { this.namaBarang = namaBarang; }

    public int getQtyFaktur() { return qtyFaktur; }
    public void setQtyFaktur(int qtyFaktur) { this.qtyFaktur = qtyFaktur; }

    public int getQtyBaik() { return qtyBaik; }
    public void setQtyBaik(int qtyBaik) { this.qtyBaik = qtyBaik; }

    public int getQtyRusak() { return qtyRusak; }
    public void setQtyRusak(int qtyRusak) { this.qtyRusak = qtyRusak; }

    public double getHargaBeli() { return hargaBeli; }
    public void setHargaBeli(double hargaBeli) { this.hargaBeli = hargaBeli; }

    public String getKeteranganKondisi() { return keteranganKondisi; }
    public void setKeteranganKondisi(String keteranganKondisi) { this.keteranganKondisi = keteranganKondisi; }

    public boolean isStokSudahDitambah() { return stokSudahDitambah; }
    public void setStokSudahDitambah(boolean stokSudahDitambah) { this.stokSudahDitambah = stokSudahDitambah; }
}
