package com.mycompany.sinar_mart.model;

public class Barang {
    private int id;
    private String kodeBarang;
    private String namaBarang;
    private String kategori;
    private String satuan;
    private double hargaBeli;
    private double hargaJual;
    private int stok;
    private int stokMinimum;
    private boolean otorisasiHargaRendah;
    private String alasanOtorisasiHarga;
    private boolean aktif;

    public Barang() {
        this.aktif = true;
    }

    public boolean isStokMenipis() {
        return aktif && stok <= stokMinimum;
    }

    public boolean stokMenipis() {
        return isStokMenipis();
    }

    /**
     * Memeriksa ketersediaan stok barang (Aturan 2 & Tugas 1).
     */
    public boolean cekStok(int jumlah) {
        return aktif && jumlah > 0 && stok >= jumlah;
    }

    /**
     * Mengurangi stok barang setelah transaksi dilunasi (Tugas 1).
     */
    public void kurangiStok(int jumlah) {
        if (!cekStok(jumlah)) {
            throw new IllegalArgumentException(
                    String.format("Stok tidak mencukupi untuk '%s'! Diminta: %d, Stok tersedia: %d",
                            namaBarang, jumlah, stok));
        }
        this.stok -= jumlah;
    }

    /**
     * Menambah stok barang (pengadaan atau retur layak jual).
     */
    public void tambahStok(int jumlah) {
        if (jumlah <= 0) {
            throw new IllegalArgumentException("Jumlah penambahan stok harus lebih dari 0.");
        }
        this.stok += jumlah;
    }

    public double getLabaPerUnit() {
        return hargaJual - hargaBeli;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getKodeBarang() { return kodeBarang; }
    public void setKodeBarang(String kodeBarang) { this.kodeBarang = kodeBarang; }

    public String getNamaBarang() { return namaBarang; }
    public void setNamaBarang(String namaBarang) { this.namaBarang = namaBarang; }

    public String getKategori() { return kategori; }
    public void setKategori(String kategori) { this.kategori = kategori; }

    public String getSatuan() { return satuan; }
    public void setSatuan(String satuan) { this.satuan = satuan; }

    public double getHargaBeli() { return hargaBeli; }
    public void setHargaBeli(double hargaBeli) { this.hargaBeli = hargaBeli; }

    public double getHargaJual() { return hargaJual; }
    public void setHargaJual(double hargaJual) { this.hargaJual = hargaJual; }

    public int getStok() { return stok; }
    public void setStok(int stok) { this.stok = stok; }

    public int getStokMinimum() { return stokMinimum; }
    public void setStokMinimum(int stokMinimum) { this.stokMinimum = stokMinimum; }

    public boolean isOtorisasiHargaRendah() { return otorisasiHargaRendah; }
    public void setOtorisasiHargaRendah(boolean otorisasiHargaRendah) { this.otorisasiHargaRendah = otorisasiHargaRendah; }

    public String getAlasanOtorisasiHarga() { return alasanOtorisasiHarga; }
    public void setAlasanOtorisasiHarga(String alasanOtorisasiHarga) { this.alasanOtorisasiHarga = alasanOtorisasiHarga; }

    public boolean isAktif() { return aktif; }
    public void setAktif(boolean aktif) { this.aktif = aktif; }

    @Override
    public String toString() {
        return kodeBarang + " - " + namaBarang + " (Stok: " + stok + ")";
    }
}
