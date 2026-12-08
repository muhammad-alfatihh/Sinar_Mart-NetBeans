# Sistem Aplikasi Kasir Terintegrasi — Toko Sinar Mart (Java Swing + MySQL)

Proyek Sumatif Akhir Semester (SAS) Ganjil 2026/2027 — XI Rekayasa Perangkat Lunak (RPL), SMK Bina Informatika.
Mencakup **Pemodelan Berorientasi Objek (PBO)** dan **Pemrograman Berbasis Teks dan Grafis (PBTG)** dengan 4 Aktor (**Pemilik**, **Admin Gudang**, **Kasir**, **Pemasok**), validasi 10 Aturan Bisnis, dan mekanisme sinkronisasi **Offline-to-Online** yang aman (idempoten).

## Fitur Utama
1. **Autentikasi & Hak Akses 4 Aktor (RBAC)**
   - Pewarisan OOP `Pengguna` → `Pemilik`, `AdminGudang`, `Kasir`, `PemasokUser`.
   - Proteksi akses modul terlarang dan isolasi data antar pemasok (`Akses Ditolak: Anda tidak memiliki wewenang untuk membuka modul ini`).
2. **P1 — Master Barang & Penetapan Harga**
   - Validasi kode barcode unik, proteksi harga jual < harga beli (kecuali otorisasi khusus Pemilik), soft delete (nonaktif tanpa menghapus riwayat transaksi lama), peringatan stok minimum.
3. **P2 — Pengadaan Barang Masuk & Portal Pemasok**
   - Monitoring stok menipis, penerbitan PO otomatis (`PO-YYYYMMDD-XXXX`), pencatatan barang masuk (baik/rusak) yang menahan stok bila ada kerusakan hingga diverifikasi Pemilik, klaim retur pemasok, dan pembayaran Tunai / Utang Dagang + pelunasan tercatat di Audit Log.
4. **P3 & P4 — Penjualan Kasir (POS), Pembayaran & Sinkronisasi Offline-to-Online**
   - Kelas inti OOP: `Barang`, `DetailTransaksi`, `Transaksi`, `Pembayaran` (`Tunai`, `NonTunai`), `Shift`, `Struk`, `AntreanKirim` (JSON lokal `data/antrean_lokal.json`), dan `LayananServer` (simulasi Online/Offline & respons hilang).
   - Diskon otomatis 5% hanya jika subtotal `> Rp100.000` (tepat Rp100.000 tidak mendapat diskon).
   - Kunci unik (`idempotency_key`) mencegah transaksi ganda walau terjadi kirim ulang atau respons server hilang (Bukti Kejadian 1–2).
   - Transaksi lunas terkunci (immutable) dan struk tersimpan dalam format `.txt` sesuai contoh soal.
5. **P5 — Retur Barang Pelanggan**
   - Validasi struk & batas maksimal 2 hari; otorisasi Pemilik memisahkan barang layak jual (kembali ke stok) dan barang rusak/kedaluwarsa (masuk `kerugian_barang`, tidak kembali ke stok jual).
6. **P6 — Tutup Shift Kasir & Pelaporan Pemilik**
   - Aturan 1 kasir 1 shift aktif, catatan kas laci (`PERLU_KLARIFIKASI` bila tanpa waktu/tujuan/persetujuan), rekonsiliasi selisih laci, laporan penjualan berkala + grafik produk terlaris, laporan laba kotor per barang, ekspor CSV, dan jejak perubahan (`audit_log`).

## Cara Menjalankan
1. Aktifkan layanan **MySQL di Laragon** (`localhost:3306`, user `root`, password kosong).
2. Impor file [database/sinar_mart.sql](database/sinar_mart.sql) ke MySQL untuk membuat database `sinar_mart` beserta data awal.
3. Buka folder proyek ini di **Apache NetBeans** (Maven Project, JDK 24).
4. Jalankan **Run Project (`F6`)** — main class: `com.mycompany.sinar_mart.Sinar_Mart`.

## Akun Uji Default
| Peran | Username | Password |
| :--- | :--- | :--- |
| Pemilik (Owner) | `owner` | `owner123` |
| Admin Gudang | `gudang1` | `gudang123` |
| Kasir (Rina) | `kasir1` | `kasir123` |
| Pemasok 1 | `pemasok1` | `pemasok123` |
| Pemasok 2 | `pemasok2` | `pemasok123` |

## Pengujian Otomatis
- **Unit Test PBTG (10 test)**: `com.mycompany.sinar_mart.SinarMartUnitTest`
- **Verifikasi 31 Skenario LKPD**: `com.mycompany.sinar_mart.LkpdVerificationTest`
- **Simulasi Operasional 4 Aktor**: `com.mycompany.sinar_mart.SimulasiSinarMart`
