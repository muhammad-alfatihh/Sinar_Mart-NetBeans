package com.mycompany.sinar_mart.model;

public class Pemasok {
    private int id;
    private String kodePemasok;
    private String namaPemasok;
    private String kontak;
    private String telepon;
    private String alamat;
    private String kategoriProduk;
    private boolean aktif;

    public Pemasok() {
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getKodePemasok() { return kodePemasok; }
    public void setKodePemasok(String kodePemasok) { this.kodePemasok = kodePemasok; }

    public String getNamaPemasok() { return namaPemasok; }
    public void setNamaPemasok(String namaPemasok) { this.namaPemasok = namaPemasok; }

    public String getKontak() { return kontak; }
    public void setKontak(String kontak) { this.kontak = kontak; }

    public String getTelepon() { return telepon; }
    public void setTelepon(String telepon) { this.telepon = telepon; }

    public String getAlamat() { return alamat; }
    public void setAlamat(String alamat) { this.alamat = alamat; }

    public String getKategoriProduk() { return kategoriProduk; }
    public void setKategoriProduk(String kategoriProduk) { this.kategoriProduk = kategoriProduk; }

    public boolean isAktif() { return aktif; }
    public void setAktif(boolean aktif) { this.aktif = aktif; }

    @Override
    public String toString() {
        return kodePemasok + " - " + namaPemasok;
    }
}
