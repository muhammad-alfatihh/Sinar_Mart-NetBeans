-- ============================================================================
-- DATABASE: sinar_mart (Toko Sinar Mart - Sistem Aplikasi Kasir Terintegrasi)
-- Compatible with Laragon MySQL 8.x
-- Sesuai Soal SAS PBO & 31 Skenario Uji Coba LKPD
-- ============================================================================

CREATE DATABASE IF NOT EXISTS sinar_mart
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE sinar_mart;

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS audit_log;
DROP TABLE IF EXISTS kerugian_barang;
DROP TABLE IF EXISTS retur_pelanggan;
DROP TABLE IF EXISTS retur_pemasok;
DROP TABLE IF EXISTS detail_penerimaan_barang;
DROP TABLE IF EXISTS penerimaan_barang;
DROP TABLE IF EXISTS detail_pesanan_pembelian;
DROP TABLE IF EXISTS pesanan_pembelian;
DROP TABLE IF EXISTS detail_transaksi;
DROP TABLE IF EXISTS transaksi;
DROP TABLE IF EXISTS catatan_kas_shift;
DROP TABLE IF EXISTS shift_kasir;
DROP TABLE IF EXISTS barang;
DROP TABLE IF EXISTS pengguna;
DROP TABLE IF EXISTS pemasok;
SET FOREIGN_KEY_CHECKS = 1;

-- 1. Tabel Pemasok (12 Pemasok Tetap sesuai Gambaran Usaha)
CREATE TABLE pemasok (
    id INT AUTO_INCREMENT PRIMARY KEY,
    kode_pemasok VARCHAR(20) NOT NULL UNIQUE,
    nama_pemasok VARCHAR(120) NOT NULL,
    kontak VARCHAR(100),
    telepon VARCHAR(30),
    alamat VARCHAR(255),
    kategori_produk VARCHAR(100),
    aktif BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- 2. Tabel Pengguna (4 Aktor: PEMILIK, ADMIN_GUDANG, KASIR, PEMASOK)
CREATE TABLE pengguna (
    id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password_hash VARCHAR(64) NOT NULL,
    nama_lengkap VARCHAR(100) NOT NULL,
    role ENUM('PEMILIK', 'ADMIN_GUDANG', 'KASIR', 'PEMASOK') NOT NULL,
    pemasok_id INT NULL,
    aktif BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_pengguna_pemasok FOREIGN KEY (pemasok_id) REFERENCES pemasok(id)
        ON UPDATE CASCADE ON DELETE SET NULL
) ENGINE=InnoDB;

-- 3. Tabel Barang (Aturan 1 & 8, Soft Delete P1d)
CREATE TABLE barang (
    id INT AUTO_INCREMENT PRIMARY KEY,
    kode_barang VARCHAR(50) NOT NULL UNIQUE,
    nama_barang VARCHAR(150) NOT NULL,
    kategori VARCHAR(60) NOT NULL,
    satuan VARCHAR(30) NOT NULL,
    harga_beli DECIMAL(15,2) NOT NULL DEFAULT 0,
    harga_jual DECIMAL(15,2) NOT NULL DEFAULT 0,
    stok INT NOT NULL DEFAULT 0,
    stok_minimum INT NOT NULL DEFAULT 10,
    otorisasi_harga_rendah BOOLEAN NOT NULL DEFAULT FALSE,
    alasan_otorisasi_harga VARCHAR(255) NULL,
    aktif BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- 4. Tabel Shift Kasir (Aturan 9 & P6)
CREATE TABLE shift_kasir (
    id INT AUTO_INCREMENT PRIMARY KEY,
    kasir_id INT NOT NULL,
    nama_shift ENUM('SHIFT_1', 'SHIFT_2') NOT NULL,
    waktu_buka DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    waktu_tutup DATETIME NULL,
    modal_awal DECIMAL(15,2) NOT NULL DEFAULT 0,
    total_tunai DECIMAL(15,2) NOT NULL DEFAULT 0,
    total_qris DECIMAL(15,2) NOT NULL DEFAULT 0,
    total_transfer DECIMAL(15,2) NOT NULL DEFAULT 0,
    total_retur_tunai DECIMAL(15,2) NOT NULL DEFAULT 0,
    jumlah_transaksi INT NOT NULL DEFAULT 0,
    uang_seharusnya DECIMAL(15,2) NOT NULL DEFAULT 0,
    uang_fisik DECIMAL(15,2) NULL,
    selisih DECIMAL(15,2) NULL,
    catatan_kasir TEXT NULL,
    status ENUM('TERBUKA', 'TERTUTUP') NOT NULL DEFAULT 'TERBUKA',
    terkunci BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_shift_kasir FOREIGN KEY (kasir_id) REFERENCES pengguna(id)
        ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

-- 5. Tabel Catatan Kas Shift (Bukti Kejadian 5: catatan ambil uang laci & klarifikasi)
CREATE TABLE catatan_kas_shift (
    id INT AUTO_INCREMENT PRIMARY KEY,
    shift_id INT NOT NULL,
    waktu_catat DATETIME NULL,
    nominal DECIMAL(15,2) NOT NULL,
    tujuan VARCHAR(255) NULL,
    disetujui_pemilik BOOLEAN NOT NULL DEFAULT FALSE,
    pemilik_id INT NULL,
    status_klarifikasi ENUM('TERVERIFIKASI', 'PERLU_KLARIFIKASI', 'DIKLARIFIKASI') NOT NULL DEFAULT 'PERLU_KLARIFIKASI',
    catatan_klarifikasi TEXT NULL,
    CONSTRAINT fk_catatan_shift FOREIGN KEY (shift_id) REFERENCES shift_kasir(id)
        ON UPDATE CASCADE ON DELETE CASCADE,
    CONSTRAINT fk_catatan_pemilik FOREIGN KEY (pemilik_id) REFERENCES pengguna(id)
        ON UPDATE CASCADE ON DELETE SET NULL
) ENGINE=InnoDB;

-- 6. Tabel Transaksi (Aturan 3, 4, 5, 6 & Bukti Kejadian 1, 2)
CREATE TABLE transaksi (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nomor_transaksi VARCHAR(30) NOT NULL UNIQUE,
    idempotency_key VARCHAR(64) NULL UNIQUE,
    shift_id INT NOT NULL,
    kasir_id INT NOT NULL,
    tanggal_waktu DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    subtotal DECIMAL(15,2) NOT NULL,
    diskon_persen DECIMAL(5,2) NOT NULL DEFAULT 0,
    diskon_nominal DECIMAL(15,2) NOT NULL DEFAULT 0,
    alasan_diskon VARCHAR(255) NULL,
    total_bayar DECIMAL(15,2) NOT NULL,
    metode_bayar ENUM('TUNAI', 'QRIS', 'TRANSFER') NOT NULL,
    uang_diterima DECIMAL(15,2) NOT NULL,
    kembalian DECIMAL(15,2) NOT NULL DEFAULT 0,
    nomor_referensi VARCHAR(100) NULL,
    status ENUM('LUNAS') NOT NULL DEFAULT 'LUNAS',
    status_duplikat ENUM('NORMAL', 'DIDUGA_DUPLIKAT', 'TERKONFIRMASI_VALID') NOT NULL DEFAULT 'NORMAL',
    alasan_duplikat TEXT NULL,
    ditandai_oleh INT NULL,
    ditandai_pada DATETIME NULL,
    CONSTRAINT fk_trx_shift FOREIGN KEY (shift_id) REFERENCES shift_kasir(id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_trx_kasir FOREIGN KEY (kasir_id) REFERENCES pengguna(id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_trx_ditandai FOREIGN KEY (ditandai_oleh) REFERENCES pengguna(id)
        ON UPDATE CASCADE ON DELETE SET NULL
) ENGINE=InnoDB;

-- 7. Tabel Detail Transaksi (Snapshot harga beli & jual agar riwayat tidak berubah)
CREATE TABLE detail_transaksi (
    id INT AUTO_INCREMENT PRIMARY KEY,
    transaksi_id INT NOT NULL,
    barang_id INT NOT NULL,
    kode_barang_snapshot VARCHAR(50) NOT NULL,
    nama_barang_snapshot VARCHAR(150) NOT NULL,
    qty INT NOT NULL,
    harga_beli_snapshot DECIMAL(15,2) NOT NULL,
    harga_jual_snapshot DECIMAL(15,2) NOT NULL,
    subtotal DECIMAL(15,2) NOT NULL,
    CONSTRAINT fk_dtrx_trx FOREIGN KEY (transaksi_id) REFERENCES transaksi(id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_dtrx_barang FOREIGN KEY (barang_id) REFERENCES barang(id)
        ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

-- 8. Tabel Pesanan Pembelian / Purchase Order (P2)
CREATE TABLE pesanan_pembelian (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nomor_po VARCHAR(30) NOT NULL UNIQUE,
    pemasok_id INT NOT NULL,
    admin_gudang_id INT NOT NULL,
    tanggal_po DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    total_estimasi DECIMAL(15,2) NOT NULL DEFAULT 0,
    status ENUM('MENUNGGU_PENERIMAAN', 'MENUNGGU_VERIFIKASI_PEMILIK', 'SELESAI', 'DIBATALKAN') NOT NULL DEFAULT 'MENUNGGU_PENERIMAAN',
    catatan TEXT NULL,
    CONSTRAINT fk_po_pemasok FOREIGN KEY (pemasok_id) REFERENCES pemasok(id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_po_admin FOREIGN KEY (admin_gudang_id) REFERENCES pengguna(id)
        ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

-- 9. Tabel Detail Pesanan Pembelian
CREATE TABLE detail_pesanan_pembelian (
    id INT AUTO_INCREMENT PRIMARY KEY,
    po_id INT NOT NULL,
    barang_id INT NOT NULL,
    qty_pesan INT NOT NULL,
    harga_beli DECIMAL(15,2) NOT NULL,
    subtotal DECIMAL(15,2) NOT NULL,
    CONSTRAINT fk_dpo_po FOREIGN KEY (po_id) REFERENCES pesanan_pembelian(id)
        ON UPDATE CASCADE ON DELETE CASCADE,
    CONSTRAINT fk_dpo_barang FOREIGN KEY (barang_id) REFERENCES barang(id)
        ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

-- 10. Tabel Penerimaan Barang & Pembayaran Pengadaan (P2d, P2e, Bukti Kejadian 3)
CREATE TABLE penerimaan_barang (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nomor_faktur VARCHAR(50) NOT NULL,
    po_id INT NOT NULL,
    pemasok_id INT NOT NULL,
    admin_gudang_id INT NOT NULL,
    tanggal_terima DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    metode_bayar ENUM('TUNAI', 'UTANG_DAGANG') NOT NULL,
    tanggal_jatuh_tempo DATE NULL,
    status_bayar ENUM('LUNAS', 'BELUM_LUNAS') NOT NULL,
    tanggal_lunas DATETIME NULL,
    total_tagihan DECIMAL(15,2) NOT NULL DEFAULT 0,
    status_verifikasi ENUM('MENUNGGU_VERIFIKASI_PEMILIK', 'TERVERIFIKASI', 'DITOLAK') NOT NULL DEFAULT 'TERVERIFIKASI',
    pemilik_verifikasi_id INT NULL,
    tanggal_verifikasi DATETIME NULL,
    catatan_penerimaan TEXT NULL,
    catatan_pemilik TEXT NULL,
    CONSTRAINT fk_pb_po FOREIGN KEY (po_id) REFERENCES pesanan_pembelian(id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_pb_pemasok FOREIGN KEY (pemasok_id) REFERENCES pemasok(id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_pb_admin FOREIGN KEY (admin_gudang_id) REFERENCES pengguna(id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_pb_pemilik FOREIGN KEY (pemilik_verifikasi_id) REFERENCES pengguna(id)
        ON UPDATE CASCADE ON DELETE SET NULL
) ENGINE=InnoDB;

-- 11. Tabel Detail Penerimaan Barang
CREATE TABLE detail_penerimaan_barang (
    id INT AUTO_INCREMENT PRIMARY KEY,
    penerimaan_id INT NOT NULL,
    barang_id INT NOT NULL,
    qty_faktur INT NOT NULL,
    qty_baik INT NOT NULL,
    qty_rusak INT NOT NULL DEFAULT 0,
    harga_beli DECIMAL(15,2) NOT NULL,
    keterangan_kondisi VARCHAR(255) NULL,
    stok_sudah_ditambah BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_dpb_pb FOREIGN KEY (penerimaan_id) REFERENCES penerimaan_barang(id)
        ON UPDATE CASCADE ON DELETE CASCADE,
    CONSTRAINT fk_dpb_barang FOREIGN KEY (barang_id) REFERENCES barang(id)
        ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

-- 12. Tabel Retur Pemasok (Bukti Kejadian 3: klaim barang penyok/rusak ke pemasok)
CREATE TABLE retur_pemasok (
    id INT AUTO_INCREMENT PRIMARY KEY,
    penerimaan_id INT NOT NULL,
    pemasok_id INT NOT NULL,
    barang_id INT NOT NULL,
    qty_retur INT NOT NULL,
    alasan VARCHAR(255) NOT NULL,
    status ENUM('DIAJUKAN', 'DIPROSES', 'SELESAI') NOT NULL DEFAULT 'DIAJUKAN',
    tanggal_retur DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    disetujui_oleh INT NOT NULL,
    CONSTRAINT fk_rp_pb FOREIGN KEY (penerimaan_id) REFERENCES penerimaan_barang(id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_rp_pemasok FOREIGN KEY (pemasok_id) REFERENCES pemasok(id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_rp_barang FOREIGN KEY (barang_id) REFERENCES barang(id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_rp_pemilik FOREIGN KEY (disetujui_oleh) REFERENCES pengguna(id)
        ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

-- 13. Tabel Retur Pelanggan (P5, Aturan 7, Bukti Kejadian 4)
CREATE TABLE retur_pelanggan (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nomor_retur VARCHAR(30) NOT NULL UNIQUE,
    transaksi_id INT NOT NULL,
    barang_id INT NOT NULL,
    qty_retur INT NOT NULL,
    kondisi_barang ENUM('LAYAK_JUAL', 'RUSAK', 'KEDALUWARSA', 'SALAH_BELI') NOT NULL,
    jenis_penyelesaian ENUM('PENGEMBALIAN_UANG', 'TUKAR_BARANG') NOT NULL,
    nominal_refund DECIMAL(15,2) NOT NULL DEFAULT 0,
    alasan TEXT NOT NULL,
    kasir_id INT NOT NULL,
    tanggal_pengajuan DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    status ENUM('MENUNGGU_PERSETUJUAN', 'DISETUJUI', 'DITOLAK') NOT NULL DEFAULT 'MENUNGGU_PERSETUJUAN',
    pemilik_id INT NULL,
    tanggal_keputusan DATETIME NULL,
    catatan_pemilik TEXT NULL,
    CONSTRAINT fk_rpl_trx FOREIGN KEY (transaksi_id) REFERENCES transaksi(id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_rpl_barang FOREIGN KEY (barang_id) REFERENCES barang(id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_rpl_kasir FOREIGN KEY (kasir_id) REFERENCES pengguna(id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_rpl_pemilik FOREIGN KEY (pemilik_id) REFERENCES pengguna(id)
        ON UPDATE CASCADE ON DELETE SET NULL
) ENGINE=InnoDB;

-- 14. Tabel Kerugian Barang (Pemisahan stok rusak dari retur pelanggan)
CREATE TABLE kerugian_barang (
    id INT AUTO_INCREMENT PRIMARY KEY,
    retur_pelanggan_id INT NOT NULL,
    barang_id INT NOT NULL,
    qty INT NOT NULL,
    nilai_kerugian DECIMAL(15,2) NOT NULL,
    keterangan VARCHAR(255) NOT NULL,
    tanggal_catat DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_kb_retur FOREIGN KEY (retur_pelanggan_id) REFERENCES retur_pelanggan(id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_kb_barang FOREIGN KEY (barang_id) REFERENCES barang(id)
        ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

-- 15. Tabel Audit Log / Jejak Perubahan
CREATE TABLE audit_log (
    id INT AUTO_INCREMENT PRIMARY KEY,
    waktu DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    pengguna_id INT NULL,
    username VARCHAR(50) NOT NULL,
    role VARCHAR(30) NOT NULL,
    aksi VARCHAR(100) NOT NULL,
    entitas VARCHAR(50) NOT NULL,
    entitas_id VARCHAR(50) NULL,
    detail TEXT NOT NULL,
    CONSTRAINT fk_audit_pengguna FOREIGN KEY (pengguna_id) REFERENCES pengguna(id)
        ON UPDATE CASCADE ON DELETE SET NULL
) ENGINE=InnoDB;

-- ============================================================================
-- SEED DATA AWAL (12 Pemasok, 4 Aktor, Barang, dan Data Studi Kasus 1-5)
-- ============================================================================

-- 12 Pemasok Tetap
INSERT INTO pemasok (kode_pemasok, nama_pemasok, kontak, telepon, alamat, kategori_produk) VALUES
('SUP-001', 'PT Sumber Sembako Sejahtera', 'Hendra Kusuma', '021-7451001', 'Jl. Raya Serpong No. 10, Tangerang Selatan', 'Sembako'),
('SUP-002', 'CV Tirta Segar Nusantara', 'Dewi Anggraini', '021-7451002', 'Jl. Industri Raya No. 24, Tangerang', 'Minuman'),
('SUP-003', 'PT Indo Snack Makmur', 'Rizky Pratama', '021-7451003', 'Jl. Bintaro Utama No. 5, Tangerang Selatan', 'Makanan Ringan'),
('SUP-004', 'PT Karya Bersih Mandiri', 'Siti Aminah', '021-7451004', 'Jl. Ciputat Raya No. 88, Jakarta Selatan', 'Perlengkapan Mandi'),
('SUP-005', 'CV Rumah Tangga Jaya', 'Agus Salim', '021-7451005', 'Jl. Pondok Aren No. 15, Tangerang Selatan', 'Kebutuhan Rumah Tangga'),
('SUP-006', 'PT Beras Nusantara Prima', 'Wahyu Hidayat', '021-7451006', 'Jl. Karawang Barat No. 40, Karawang', 'Sembako'),
('SUP-007', 'CV Minyak Nabati Abadi', 'Lina Marlina', '021-7451007', 'Jl. Daan Mogot Km 12, Jakarta Barat', 'Sembako'),
('SUP-008', 'PT Minuman Ringan Sentosa', 'Fajar Nugroho', '021-7451008', 'Jl. BSD Boulevard No. 7, Tangerang', 'Minuman'),
('SUP-009', 'CV Biskuit Nusantara', 'Yuni Kartika', '021-7451009', 'Jl. Pamulang Permai No. 32, Tangerang Selatan', 'Makanan Ringan'),
('SUP-010', 'PT Hygiene Care Indonesia', 'Bambang Sutrisno', '021-7451010', 'Jl. TB Simatupang No. 19, Jakarta Selatan', 'Perlengkapan Mandi'),
('SUP-011', 'CV Bumbu Dapur Lestari', 'Novi Rahmawati', '021-7451011', 'Jl. Ciledug Raya No. 61, Tangerang', 'Sembako'),
('SUP-012', 'PT Distribusi Niaga Bersama', 'Eko Saputra', '021-7451012', 'Jl. Cikokol Raya No. 28, Tangerang', 'Kebutuhan Rumah Tangga');

-- Pengguna (Password di-hash SHA-256)
-- owner     / owner123   (PEMILIK)
-- gudang1   / gudang123  (ADMIN_GUDANG)
-- kasir1    / kasir123   (KASIR - Rina)
-- kasir2    / kasir123   (KASIR - Dina)
-- pemasok1  / pemasok123 (PEMASOK - PT Sumber Sembako Sejahtera, id=1)
-- pemasok2  / pemasok123 (PEMASOK - CV Tirta Segar Nusantara, id=2)
INSERT INTO pengguna (username, password_hash, nama_lengkap, role, pemasok_id, aktif) VALUES
('owner',    SHA2('owner123', 256),   'H. Budi Santoso (Pemilik)',       'PEMILIK',      NULL, TRUE),
('gudang1',  SHA2('gudang123', 256),  'Andi Wijaya (Admin Gudang)',      'ADMIN_GUDANG', NULL, TRUE),
('kasir1',   SHA2('kasir123', 256),   'Rina',                            'KASIR',        NULL, TRUE),
('kasir2',   SHA2('kasir123', 256),   'Dina Marlina',                    'KASIR',        NULL, TRUE),
('pemasok1', SHA2('pemasok123', 256), 'Hendra - PT Sumber Sembako',      'PEMASOK',      1,    TRUE),
('pemasok2', SHA2('pemasok123', 256), 'Dewi - CV Tirta Segar Nusantara', 'PEMASOK',      2,    TRUE);

-- Data Barang Awal (mencakup data uji LKPD & Bukti Kejadian 1-4)
INSERT INTO barang (kode_barang, nama_barang, kategori, satuan, harga_beli, harga_jual, stok, stok_minimum, aktif) VALUES
('B001', 'Beras 5 kg',              'Sembako',               'Karung', 58000, 68000, 25, 10, TRUE),
('B002', 'Minyak 1 L',              'Sembako',               'Pouch',  15000, 18000, 40, 15, TRUE),
('B003', 'Teh Botol',               'Minuman',               'Botol',   3500,  5000, 60, 20, TRUE),
('B004', 'Air Mineral 600ml',       'Minuman',               'Botol',   2500,  4000, 10, 15, TRUE),
('B005', 'Gula Pasir 1 kg',         'Sembako',               'Pack',   14500, 17500,  8, 12, TRUE),
('B006', 'Mie Instan Goreng',       'Makanan Ringan',        'Pcs',     2700,  3500, 85, 25, TRUE),
('B007', 'Sabun Mandi Cair 400ml',  'Perlengkapan Mandi',    'Pouch',  18000, 23000,  6, 10, TRUE),
('B008', 'Pasta Gigi 190g',         'Perlengkapan Mandi',    'Tube',   11000, 14500, 18, 10, TRUE),
('B009', 'Deterjen Bubuk 800g',     'Kebutuhan Rumah Tangga','Pack',   17500, 22000, 14, 10, TRUE),
('B010', 'Kopi Sachet Renceng',     'Minuman',               'Renceng',12000, 15000,  5, 10, TRUE),
('B011', 'Telur Ayam 1 kg',         'Sembako',               'Kg',     25000, 29000, 20, 10, TRUE),
('B012', 'Tisu Wajah 250 Sheet',    'Kebutuhan Rumah Tangga','Pack',    9500, 13000, 30, 10, TRUE),
('B013', 'Keripik Kentang 68g',     'Makanan Ringan',        'Pcs',     8000, 11000, 24, 12, TRUE),
('B014', 'Produk Lama Diskontinu',  'Makanan Ringan',        'Pcs',     4000,  6000,  0,  5, FALSE);

-- Shift Kasir historis (Bukti Kejadian 1, 2, 5 pada 05/12/2026 - Rina)
INSERT INTO shift_kasir (
    kasir_id, nama_shift, waktu_buka, waktu_tutup, modal_awal,
    total_tunai, total_qris, total_transfer, total_retur_tunai, jumlah_transaksi,
    uang_seharusnya, uang_fisik, selisih, catatan_kasir, status, terkunci
) VALUES (
    3, 'SHIFT_1', '2026-12-05 07:00:00', '2026-12-05 14:00:00', 200000,
    113050, 0, 0, 0, 1,
    313050, 308050, -5000, 'Terdapat selisih -Rp5.000; ada catatan ambil Rp5.000 belum diklarifikasi', 'TERTUTUP', TRUE
);

-- Bukti Kejadian 5: Catatan "ambil Rp5.000" tanpa waktu, tujuan, atau persetujuan pemilik
INSERT INTO catatan_kas_shift (shift_id, waktu_catat, nominal, tujuan, disetujui_pemilik, pemilik_id, status_klarifikasi, catatan_klarifikasi)
VALUES (1, NULL, 5000, 'ambil Rp5.000 (tanpa waktu, tujuan, dan persetujuan pemilik)', FALSE, NULL, 'PERLU_KLARIFIKASI', NULL);

-- Shift historis lainnya (untuk data laporan & pengujian retur > 2 hari)
INSERT INTO shift_kasir (
    kasir_id, nama_shift, waktu_buka, waktu_tutup, modal_awal,
    total_tunai, total_qris, total_transfer, total_retur_tunai, jumlah_transaksi,
    uang_seharusnya, uang_fisik, selisih, catatan_kasir, status, terkunci
) VALUES (
    4, 'SHIFT_2', '2026-12-01 14:00:00', '2026-12-01 21:00:00', 200000,
    68000, 36000, 29000, 0, 3,
    268000, 268000, 0, 'Tutup shift sesuai', 'TERTUTUP', TRUE
);

-- Bukti Kejadian 1 & 2:
-- TRX-20261205-0007 (transaksi asli) dan TRX-20261205-0008 (kiriman ganda ±1 menit tanpa idempotency_key)
INSERT INTO transaksi (
    nomor_transaksi, idempotency_key, shift_id, kasir_id, tanggal_waktu,
    subtotal, diskon_persen, diskon_nominal, alasan_diskon, total_bayar,
    metode_bayar, uang_diterima, kembalian, nomor_referensi, status, status_duplikat
) VALUES
('TRX-20261205-0007', NULL, 1, 3, '2026-12-05 09:41:00', 119000, 5.00, 5950, 'Diskon otomatis 5% (> Rp100.000)', 113050, 'TUNAI', 120000, 6950, NULL, 'LUNAS', 'NORMAL'),
('TRX-20261205-0008', NULL, 1, 3, '2026-12-05 09:42:00', 119000, 5.00, 5950, 'Diskon otomatis 5% (> Rp100.000)', 113050, 'TUNAI', 120000, 6950, NULL, 'LUNAS', 'NORMAL'),
('TRX-20261201-0001', 'seed-idem-20261201-0001', 2, 4, '2026-12-01 15:10:00', 68000, 0.00, 0, NULL, 68000, 'TUNAI', 70000, 2000, NULL, 'LUNAS', 'NORMAL'),
('TRX-20261201-0002', 'seed-idem-20261201-0002', 2, 4, '2026-12-01 16:25:00', 36000, 0.00, 0, NULL, 36000, 'QRIS', 36000, 0, 'QRIS-20261201-8891', 'LUNAS', 'NORMAL'),
('TRX-20261201-0003', 'seed-idem-20261201-0003', 2, 4, '2026-12-01 18:40:00', 29000, 0.00, 0, NULL, 29000, 'TRANSFER', 29000, 0, 'TRF-BCA-77120', 'LUNAS', 'NORMAL'),
-- Transaksi dinamis untuk uji Skenario 24: H-1 (sah <= 2 hari) dan H-3 (ditolak > 2 hari)
('TRX-RETUR-H1-0001', 'seed-idem-retur-h1', 1, 3, NOW() - INTERVAL 1 DAY, 15000, 0.00, 0, NULL, 15000, 'TUNAI', 20000, 5000, NULL, 'LUNAS', 'NORMAL'),
('TRX-RETUR-H3-0001', 'seed-idem-retur-h3', 1, 3, NOW() - INTERVAL 3 DAY, 18000, 0.00, 0, NULL, 18000, 'TUNAI', 20000, 2000, NULL, 'LUNAS', 'NORMAL');

-- Detail Transaksi Bukti Kejadian 1, 2, Transaksi 01/12/2026 & Uji Retur H-1 / H-3
INSERT INTO detail_transaksi (transaksi_id, barang_id, kode_barang_snapshot, nama_barang_snapshot, qty, harga_beli_snapshot, harga_jual_snapshot, subtotal) VALUES
-- TRX-20261205-0007
(1, 1, 'B001', 'Beras 5 kg',  1, 58000, 68000, 68000),
(1, 2, 'B002', 'Minyak 1 L',  2, 15000, 18000, 36000),
(1, 3, 'B003', 'Teh Botol',   3,  3500,  5000, 15000),
-- TRX-20261205-0008 (rincian sama persis, Bukti Kejadian 2)
(2, 1, 'B001', 'Beras 5 kg',  1, 58000, 68000, 68000),
(2, 2, 'B002', 'Minyak 1 L',  2, 15000, 18000, 36000),
(2, 3, 'B003', 'Teh Botol',   3,  3500,  5000, 15000),
-- TRX-20261201-0001..0003
(3, 1, 'B001', 'Beras 5 kg',  1, 58000, 68000, 68000),
(4, 2, 'B002', 'Minyak 1 L',  2, 15000, 18000, 36000),
(5, 11,'B011', 'Telur Ayam 1 kg', 1, 25000, 29000, 29000),
-- TRX-RETUR-H1-0001 (H-1) & TRX-RETUR-H3-0001 (H-3)
(6, 3, 'B003', 'Teh Botol',   3,  3500,  5000, 15000),
(7, 2, 'B002', 'Minyak 1 L',  1, 15000, 18000, 18000);

-- Bukti Kejadian 3 & Skenario 30/31:
-- PO-1 untuk Pemasok 2 (CV Tirta Segar Nusantara - Air Mineral 24 botol: 22 baik, 2 penyok, MENUNGGU VERIFIKASI PEMILIK)
-- PO-2 untuk Pemasok 1 (PT Sumber Sembako Sejahtera - Beras & Gula, Utang Dagang jatuh tempo)
INSERT INTO pesanan_pembelian (nomor_po, pemasok_id, admin_gudang_id, tanggal_po, total_estimasi, status, catatan) VALUES
('PO-20261205-0001', 2, 2, '2026-12-05 08:00:00', 60000,  'MENUNGGU_VERIFIKASI_PEMILIK', 'Restok Air Mineral 600ml (stok di bawah minimum)'),
('PO-20261206-0001', 1, 2, '2026-12-06 09:30:00', 725000, 'SELESAI',                     'Restok Sembako mingguan PT Sumber Sembako'),
('PO-20261207-0001', 1, 2, '2026-12-07 06:30:00', 290000, 'MENUNGGU_PENERIMAAN',         'Restok Gula Pasir 1 kg (stok di bawah minimum)');

INSERT INTO detail_pesanan_pembelian (po_id, barang_id, qty_pesan, harga_beli, subtotal) VALUES
(1, 4, 24, 2500,  60000),
(2, 1, 10, 58000, 580000),
(2, 5, 10, 14500, 145000),
(3, 5, 20, 14500, 290000);

-- Penerimaan Barang untuk PO-1 (Bukti Kejadian 3: 24 faktur, 22 baik, 2 penyok -> MENUNGGU_VERIFIKASI_PEMILIK, stok belum ditambah!)
INSERT INTO penerimaan_barang (
    nomor_faktur, po_id, pemasok_id, admin_gudang_id, tanggal_terima,
    metode_bayar, tanggal_jatuh_tempo, status_bayar, tanggal_lunas, total_tagihan,
    status_verifikasi, catatan_penerimaan
) VALUES
('FAK-TSN-20261205-01', 1, 2, 2, '2026-12-05 11:15:00', 'UTANG_DAGANG', '2026-12-19', 'BELUM_LUNAS', NULL, 60000, 'MENUNGGU_VERIFIKASI_PEMILIK', 'Faktur 24 botol Air Mineral: fisik 22 baik, 2 botol penyok - menunggu keputusan pemilik'),
('FAK-SSS-20261206-02', 2, 1, 2, '2026-12-06 13:00:00', 'UTANG_DAGANG', '2026-12-20', 'BELUM_LUNAS', NULL, 725000, 'TERVERIFIKASI', 'Seluruh barang diterima dalam kondisi baik');

INSERT INTO detail_penerimaan_barang (penerimaan_id, barang_id, qty_faktur, qty_baik, qty_rusak, harga_beli, keterangan_kondisi, stok_sudah_ditambah) VALUES
(1, 4, 24, 22, 2, 2500,  '22 baik, 2 botol penyok', FALSE),
(2, 1, 10, 10, 0, 58000, 'Baik', TRUE),
(2, 5, 10, 10, 0, 14500, 'Baik', TRUE);

-- Bukti Kejadian 4: Pengajuan Retur 1 Teh Botol bocor dari TRX-20261205-0007 (siap diverifikasi Pemilik!)
INSERT INTO retur_pelanggan (
    nomor_retur, transaksi_id, barang_id, qty_retur, kondisi_barang,
    jenis_penyelesaian, nominal_refund, alasan, kasir_id, tanggal_pengajuan, status
) VALUES (
    'RTR-20261206-0001', 1, 3, 1, 'RUSAK',
    'PENGEMBALIAN_UANG', 5000, '1 Teh Botol bocor saat dibuka pembeli (membawa struk sah TRX-20261205-0007)', 3, '2026-12-06 10:15:00', 'MENUNGGU_PERSETUJUAN'
);

-- Audit Log awal
INSERT INTO audit_log (pengguna_id, username, role, aksi, entitas, entitas_id, detail) VALUES
(1, 'owner',   'PEMILIK',      'INISIALISASI_SISTEM', 'SISTEM', 'sinar_mart', 'Database sinar_mart berhasil diinisialisasi beserta data awal dan studi kasus 1-5.'),
(2, 'gudang1', 'ADMIN_GUDANG', 'CATAT_PENERIMAAN',    'PENERIMAAN', '1', 'Penerimaan FAK-TSN-20261205-01 (24 botol: 22 baik, 2 penyok) ditahan menunggu verifikasi Pemilik.'),
(3, 'kasir1',  'KASIR',        'AJUKAN_RETUR',        'RETUR_PELANGGAN', 'RTR-20261206-0001', 'Pengajuan retur 1 Teh Botol rusak dari TRX-20261205-0007 menunggu persetujuan Pemilik.');
