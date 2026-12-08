package com.mycompany.sinar_mart.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Transaksi {
    private int id;
    private String nomorTransaksi;
    private String idempotencyKey;
    private int shiftId;
    private int kasirId;
    private String namaKasir;
    private LocalDateTime tanggalWaktu;
    private double subtotal;
    private double diskonPersen;
    private double diskonNominal;
    private String alasanDiskon;
    private double totalBayar;
    private String metodeBayar; // TUNAI, QRIS, TRANSFER
    private double uangDiterima;
    private double kembalian;
    private String nomorReferensi;
    private String status; // LUNAS
    private String statusDuplikat; // NORMAL, DIDUGA_DUPLIKAT, TERKONFIRMASI_VALID
    private String alasanDuplikat;
    private Integer ditandaiOleh;
    private LocalDateTime ditandaiPada;
    private List<DetailTransaksi> items = new ArrayList<>();
    private final java.util.Map<Integer, Barang> barangRefMap = new java.util.HashMap<>();
    private String statusKirim = "Terkirim"; // Menunggu kirim / Terkirim
    private boolean strukDicetak = false;

    public Transaksi() {
        // Kunci unik dibuat sekali saat objek transaksi dibuat (Tugas 4)
        this.idempotencyKey = java.util.UUID.randomUUID().toString();
        this.status = "DRAFT";
        this.tanggalWaktu = LocalDateTime.now();
    }

    public String getKunciUnik() {
        return idempotencyKey;
    }

    /**
     * Memeriksa stok Barang dan menambahkan ke keranjang Transaksi (Tugas 1 & Aturan 2).
     */
    public void tambahBarang(Barang barang, int jumlah) {
        pastikanBelumLunas();
        if (barang == null || !barang.isAktif()) {
            throw new IllegalArgumentException("Barang tidak tersedia atau sudah dinonaktifkan.");
        }
        if (jumlah <= 0) {
            throw new IllegalArgumentException("Jumlah barang harus lebih dari 0.");
        }
        for (DetailTransaksi d : items) {
            if (d.getBarangId() == barang.getId()) {
                int totalBaru = d.getQty() + jumlah;
                if (!barang.cekStok(totalBaru)) {
                    throw new IllegalArgumentException(
                            String.format("Stok tidak mencukupi untuk '%s'! Diminta: %d, Stok tersedia: %d",
                                    barang.getNamaBarang(), totalBaru, barang.getStok()));
                }
                d.setQty(totalBaru);
                barangRefMap.put(barang.getId(), barang);
                rehitungRingkasan();
                return;
            }
        }
        if (!barang.cekStok(jumlah)) {
            throw new IllegalArgumentException(
                    String.format("Stok tidak mencukupi untuk '%s'! Diminta: %d, Stok tersedia: %d",
                            barang.getNamaBarang(), jumlah, barang.getStok()));
        }
        items.add(new DetailTransaksi(barang, jumlah));
        barangRefMap.put(barang.getId(), barang);
        rehitungRingkasan();
    }

    /**
     * Mengubah jumlah item di keranjang (ditolak jika transaksi sudah lunas - Aturan 6).
     */
    public void ubahJumlah(int index, int jumlahBaru) {
        pastikanBelumLunas();
        if (index < 0 || index >= items.size()) {
            throw new IndexOutOfBoundsException("Item keranjang tidak ditemukan.");
        }
        if (jumlahBaru <= 0) {
            items.remove(index);
        } else {
            DetailTransaksi d = items.get(index);
            Barang ref = barangRefMap.get(d.getBarangId());
            if (ref != null && !ref.cekStok(jumlahBaru)) {
                throw new IllegalArgumentException(
                        String.format("Stok tidak mencukupi untuk '%s'! Diminta: %d, Stok tersedia: %d",
                                ref.getNamaBarang(), jumlahBaru, ref.getStok()));
            }
            d.setQty(jumlahBaru);
        }
        rehitungRingkasan();
    }

    /**
     * Membatalkan satu item dari keranjang (ditolak jika transaksi sudah lunas - Aturan 6).
     */
    public void hapusBarang(int index) {
        pastikanBelumLunas();
        if (index < 0 || index >= items.size()) {
            throw new IndexOutOfBoundsException("Item keranjang tidak ditemukan.");
        }
        items.remove(index);
        rehitungRingkasan();
    }

    /**
     * Aturan 3 & Tugas 2: Subtotal, diskon 5% HANYA bila total belanja > Rp100.000 (tepat Rp100.000 tidak diskon).
     */
    public double hitungSubtotal() {
        double sum = 0;
        for (DetailTransaksi d : items) {
            d.recalculateSubtotal();
            sum += d.getSubtotal();
        }
        this.subtotal = sum;
        return this.subtotal;
    }

    public double hitungDiskon() {
        double sub = hitungSubtotal();
        if (sub > 100000.0) {
            this.diskonPersen = 5.0;
            this.diskonNominal = Math.round(sub * 0.05);
            this.alasanDiskon = "Diskon otomatis 5% (> Rp100.000)";
        } else {
            this.diskonPersen = 0.0;
            this.diskonNominal = 0.0;
            this.alasanDiskon = null;
        }
        return this.diskonNominal;
    }

    public double hitungTotal() {
        double sub = hitungSubtotal();
        double disc = hitungDiskon();
        this.totalBayar = sub - disc;
        return this.totalBayar;
    }

    private void rehitungRingkasan() {
        hitungTotal();
    }

    /**
     * Melunasi transaksi dengan objek Pembayaran (Tunai/NonTunai), mengurangi stok Barang,
     * dan mengunci transaksi (Aturan 2, 4, 6 & Tugas 1).
     */
    public void lunasi(Pembayaran pembayaran) {
        pastikanBelumLunas();
        if (items.isEmpty()) {
            throw new IllegalArgumentException("Keranjang transaksi masih kosong.");
        }
        hitungTotal();
        // Interaksi: Pembayaran memvalidasi total Transaksi
        pembayaran.validasi(this);

        // Interaksi: Transaksi memeriksa dan mengurangi stok objek Barang
        for (DetailTransaksi d : items) {
            Barang ref = barangRefMap.get(d.getBarangId());
            if (ref != null) {
                ref.kurangiStok(d.getQty());
            }
        }

        pembayaran.tandaiLunas();
        this.metodeBayar = pembayaran.getMetode();
        this.uangDiterima = pembayaran.getNominalDibayar();
        this.kembalian = pembayaran.hitungKembalian(this);
        this.nomorReferensi = pembayaran.getNomorReferensi();
        this.status = "LUNAS";
        if (this.tanggalWaktu == null) {
            this.tanggalWaktu = LocalDateTime.now();
        }
    }

    /**
     * Membuat objek Struk dari Transaksi ini (Tugas 1).
     */
    public Struk buatStruk() {
        Struk s = new Struk(this);
        this.strukDicetak = true;
        return s;
    }

    private void pastikanBelumLunas() {
        if ("LUNAS".equals(this.status)) {
            throw new UnsupportedOperationException(
                    "Transaksi yang sudah lunas terkunci dan tidak boleh diubah atau dihapus (Aturan 6). Gunakan modul Retur untuk koreksi.");
        }
    }

    public String getStatusKirim() { return statusKirim; }
    public void setStatusKirim(String statusKirim) { this.statusKirim = statusKirim; }

    public boolean isStrukDicetak() { return strukDicetak; }
    public void setStrukDicetak(boolean strukDicetak) { this.strukDicetak = strukDicetak; }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getNomorTransaksi() { return nomorTransaksi; }
    public void setNomorTransaksi(String nomorTransaksi) { this.nomorTransaksi = nomorTransaksi; }

    public String getIdempotencyKey() { return idempotencyKey; }
    public void setIdempotencyKey(String idempotencyKey) { this.idempotencyKey = idempotencyKey; }

    public int getShiftId() { return shiftId; }
    public void setShiftId(int shiftId) { this.shiftId = shiftId; }

    public int getKasirId() { return kasirId; }
    public void setKasirId(int kasirId) { this.kasirId = kasirId; }

    public String getNamaKasir() { return namaKasir; }
    public void setNamaKasir(String namaKasir) { this.namaKasir = namaKasir; }

    public LocalDateTime getTanggalWaktu() { return tanggalWaktu; }
    public void setTanggalWaktu(LocalDateTime tanggalWaktu) { this.tanggalWaktu = tanggalWaktu; }

    public double getSubtotal() { return subtotal; }
    public void setSubtotal(double subtotal) { this.subtotal = subtotal; }

    public double getDiskonPersen() { return diskonPersen; }
    public void setDiskonPersen(double diskonPersen) { this.diskonPersen = diskonPersen; }

    public double getDiskonNominal() { return diskonNominal; }
    public void setDiskonNominal(double diskonNominal) { this.diskonNominal = diskonNominal; }

    public String getAlasanDiskon() { return alasanDiskon; }
    public void setAlasanDiskon(String alasanDiskon) { this.alasanDiskon = alasanDiskon; }

    public double getTotalBayar() { return totalBayar; }
    public void setTotalBayar(double totalBayar) { this.totalBayar = totalBayar; }

    public String getMetodeBayar() { return metodeBayar; }
    public void setMetodeBayar(String metodeBayar) { this.metodeBayar = metodeBayar; }

    public double getUangDiterima() { return uangDiterima; }
    public void setUangDiterima(double uangDiterima) { this.uangDiterima = uangDiterima; }

    public double getKembalian() { return kembalian; }
    public void setKembalian(double kembalian) { this.kembalian = kembalian; }

    public String getNomorReferensi() { return nomorReferensi; }
    public void setNomorReferensi(String nomorReferensi) { this.nomorReferensi = nomorReferensi; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getStatusDuplikat() { return statusDuplikat; }
    public void setStatusDuplikat(String statusDuplikat) { this.statusDuplikat = statusDuplikat; }

    public String getAlasanDuplikat() { return alasanDuplikat; }
    public void setAlasanDuplikat(String alasanDuplikat) { this.alasanDuplikat = alasanDuplikat; }

    public Integer getDitandaiOleh() { return ditandaiOleh; }
    public void setDitandaiOleh(Integer ditandaiOleh) { this.ditandaiOleh = ditandaiOleh; }

    public LocalDateTime getDitandaiPada() { return ditandaiPada; }
    public void setDitandaiPada(LocalDateTime ditandaiPada) { this.ditandaiPada = ditandaiPada; }

    public List<DetailTransaksi> getItems() { return items; }
    public void setItems(List<DetailTransaksi> items) { this.items = items; }
}
