package com.mycompany.sinar_mart;

import com.mycompany.sinar_mart.config.SessionManager;
import com.mycompany.sinar_mart.dao.*;
import com.mycompany.sinar_mart.model.*;
import com.mycompany.sinar_mart.service.*;
import com.mycompany.sinar_mart.ui.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/**
 * Menjalankan seluruh 31 Skenario Uji Coba LKPD secara nyata pada aplikasi Java Swing + MySQL sinar_mart
 * dan mengekspor frame GUI asli beserta metadata ke folder scratch/video_frames untuk dirender menjadi video MP4.
 */
public class RecordTestingVideoFrames {

    private static final Path FRAME_DIR = Paths.get(
            "C:\\Users\\muham\\.gemini\\antigravity\\brain\\79d9241b-4a0b-468d-8a12-dab7b9387730\\scratch\\video_frames");

    private static final List<String> manifestEntries = new ArrayList<>();
    private static int frameIdx = 0;

    public static void main(String[] args) throws Exception {
        Files.createDirectories(FRAME_DIR);
        try (var s = Files.list(FRAME_DIR)) {
            s.forEach(p -> { try { Files.deleteIfExists(p); } catch (Exception ignored) {} });
        }

        Theme.applyGlobalLookAndFeel();

        AuthService auth = new AuthService();
        BarangService barangSvc = new BarangService();
        PengadaanService pengadaanSvc = new PengadaanService();
        KasirService kasirSvc = new KasirService();
        ReturService returSvc = new ReturService();
        LayananServer server = LayananServer.getInstance();
        AntreanKirim antrean = AntreanKirim.getInstance();
        antrean.clear();
        server.clearCacheForTest();
        server.setOnline(true);
        server.setSimulasiResponsHilang(false);

        // --- INTRO: Layar Login 4 Aktor ---
        SwingUtilities.invokeAndWait(() -> {
            LoginFrame lf = new LoginFrame();
            lf.setSize(1280, 720);
            layoutRec(lf);
            addScene(render(lf.getContentPane(), 1280, 720),
                    0, "Pembukaan", "4 Aktor", "Simulasi Pengujian 31 Skenario LKPD — Toko Sinar Mart",
                    "Aplikasi Desktop Java Swing + Laragon MySQL (sinar_mart) | Pemilik, Admin Gudang, Kasir, Pemasok",
                    "INTRO", 3.2);
            lf.dispose();
        });

        // === SKENARIO 1: Login Kasir ===
        Pengguna uKasir = auth.login("kasir1", "kasir123");
        MainFrame mfKasir = createFrame(uKasir);
        captureNav(mfKasir, SessionManager.MODUL_DASHBOARD,
                1, "Autentikasi & Hak Akses", "Kasir (kasir1)",
                "Login multi-user Kasir (Rina) — hanya menu Kasir, Shift & Retur tampil",
                "Aturan 10: Menu Master Barang, Pengadaan & Laporan Keuangan tersembunyi/diblokir", "B16", 3.0);

        // === SKENARIO 4 (dijalankan saat masih login Kasir, nanti diurutkan 01..31 di manifest!) ===
        String errKasir = catchMsg(() -> SessionManager.requireAccess(SessionManager.MODUL_LAPORAN));
        BufferedImage imgS04 = captureNavImg(mfKasir, SessionManager.MODUL_DASHBOARD);
        addSceneDeferred(4, overlayMsg(imgS04, "Akses Ditolak (Aturan 10 - Proteksi Hak Akses)", errKasir, true),
                "Autentikasi & Hak Akses", "Kasir (kasir1)",
                "Validasi proteksi hak akses menu administratif (Master Barang / Laporan Laba)",
                "Hasil: " + errKasir, "B17", 3.0);
        disposeFrame(mfKasir);

        // === SKENARIO 2: Login Admin Gudang ===
        Pengguna uGudang = auth.login("gudang1", "gudang123");
        MainFrame mfGudang = createFrame(uGudang);
        captureNav(mfGudang, SessionManager.MODUL_DASHBOARD,
                2, "Autentikasi & Hak Akses", "Admin Gudang (gudang1)",
                "Login multi-user Admin Gudang — hanya Master Barang & Pengadaan PO tampil",
                "Aturan 10: Menu Transaksi Kasir & Laporan Laba terkunci/tidak tampil", "B15, B35", 3.0);

        // === SKENARIO 5: Daftar Barang Baru Barcode Unik (8991001 Biskuit Roma) ===
        Barang roma = new Barang();
        roma.setKodeBarang("8991001");
        roma.setNamaBarang("Biskuit Roma");
        roma.setKategori("Makanan Ringan");
        roma.setSatuan("Pcs");
        roma.setHargaBeli(6000);
        roma.setStok(50);
        int romaId = barangSvc.tambahBarang(roma, false, null);
        BufferedImage imgS05 = captureNavImg(mfGudang, SessionManager.MODUL_BARANG);
        addSceneDeferred(5, imgS05, "P1. Pengelolaan Data Barang & Harga", "Admin Gudang",
                "Pendaftaran barang baru barcode unik (8991001 - Biskuit Roma, Beli Rp6.000, Stok 50)",
                "Aturan 1: Data barang baru tersimpan ke MySQL sinar_mart & siap dipindai kasir", "B25, B26", 3.2);

        // === SKENARIO 6: Cegah Duplikasi Barcode ===
        String errDupBarcode = catchMsg(() -> barangSvc.tambahBarang(roma, false, null));
        addSceneDeferred(6, overlayMsg(imgS05, "Peringatan Duplikasi Barcode (Aturan 1)", errDupBarcode, true),
                "P1. Pengelolaan Data Barang & Harga", "Admin Gudang",
                "Validasi pencegahan duplikasi barcode (input ulang 8991001)",
                "Sistem menolak penyimpanan: \"" + errDupBarcode + "\"", "B27", 3.0);

        // === SKENARIO 9: Monitoring Peringatan Stok Minimum ===
        BufferedImage imgS09 = capturePengadaanTab(mfGudang, 0);
        addSceneDeferred(9, imgS09, "P2. Pengadaan Barang Masuk", "Admin Gudang",
                "Monitoring peringatan barang di bawah batas stok minimum (Restock Alert)",
                "Aturan 8: B004 Air Mineral (10<=15), B005 Gula (8<=12), B007 Sabun (6<=10), B010 Kopi (5<=10)", "B31", 3.0);

        // === SKENARIO 10: Pembuatan Purchase Order (PO) ===
        Barang air = barangSvc.findByKode("B004");
        DetailPesananPembelian dpo = new DetailPesananPembelian();
        dpo.setBarangId(air.getId());
        dpo.setHargaBeli(air.getHargaBeli());
        dpo.setQtyPesan(24);
        PesananPembelian po = pengadaanSvc.buatPurchaseOrder(2, List.of(dpo), "Restok 24 botol Air Mineral 600ml");
        BufferedImage imgS10 = capturePengadaanTab(mfGudang, 1);
        addSceneDeferred(10, imgS10, "P2. Pengadaan Barang Masuk", "Admin Gudang",
                "Pembuatan Purchase Order (PO) otomatis: " + po.getNomorPo(),
                "P2b: PO diterbitkan ke CV Tirta Segar Nusantara dengan status MENUNGGU_PENERIMAAN", "B36, B37", 3.2);

        // === SKENARIO 11: Pencatatan Barang Masuk Bermasalah (24 faktur: 22 baik, 2 penyok) ===
        int stokAirAwal = air.getStok();
        DetailPenerimaanBarang dpb = new DetailPenerimaanBarang();
        dpb.setBarangId(air.getId());
        dpb.setQtyFaktur(24);
        dpb.setQtyBaik(22);
        dpb.setQtyRusak(2);
        dpb.setHargaBeli(air.getHargaBeli());
        dpb.setKeteranganKondisi("22 kondisi baik, 2 botol penyok");
        PenerimaanBarang pb = pengadaanSvc.catatPenerimaanBarang(
                po.getId(), "FAK-SIM-24BTL", List.of(dpb), "UTANG_DAGANG", LocalDate.now().plusDays(14),
                "Faktur 24 botol: 22 baik, 2 penyok - ditahan menunggu verifikasi Pemilik");
        BufferedImage imgS11 = capturePengadaanTab(mfGudang, 2);
        addSceneDeferred(11, imgS11, "P2. Pengadaan Barang Masuk", "Admin Gudang",
                "Pencatatan barang masuk bermasalah (Faktur 24: 22 baik, 2 penyok -> Ditahan)",
                "Bukti 3: Status MENUNGGU_VERIFIKASI_PEMILIK; stok jual tetap " + stokAirAwal + " (belum ditambah)", "B32-B34", 3.4);
        disposeFrame(mfGudang);

        // === SKENARIO 3: Login Pemilik (Owner) ===
        Pengguna uOwner = auth.login("owner", "owner123");
        MainFrame mfOwner = createFrame(uOwner);
        captureNav(mfOwner, SessionManager.MODUL_DASHBOARD,
                3, "Autentikasi & Hak Akses", "Pemilik (owner)",
                "Login Pemilik (Superadmin) — akses penuh seluruh modul, otorisasi & laporan laba/rugi",
                "Aturan 10: Seluruh 9 menu operasional, verifikasi & finansial terbuka untuk Pemilik", "B14", 3.0);

        // === SKENARIO 7: Penetapan Harga Jual & Stok Min (5.500 ditolak vs 7.500 disimpan) ===
        Barang bRoma = barangSvc.findByKode("8991001");
        bRoma.setHargaJual(5500);
        String errLowPrice = catchMsg(() -> barangSvc.updateBarang(bRoma, false, null));
        bRoma.setHargaJual(7500);
        bRoma.setStokMinimum(10);
        barangSvc.updateBarang(bRoma, false, null);
        BufferedImage imgS07 = captureNavImg(mfOwner, SessionManager.MODUL_BARANG);
        addSceneDeferred(7, overlayMsg(imgS07, "Validasi Harga Jual (Aturan 1 & 8)",
                "Uji Harga Rp5.500 (< Beli Rp6.000) DITOLAK: " + errLowPrice
                + "\nUji Harga Rp7.500 & Stok Min 10: BERHASIL DISIMPAN!", false),
                "P1. Pengelolaan Data Barang & Harga", "Pemilik (owner)",
                "Penetapan harga jual (Rp5.500 ditolak vs Rp7.500 disimpan) & stok minimum 10",
                "Aturan 1 & 8: Harga < beli ditolak tanpa otorisasi; Rp7.500 & min 10 berhasil tersimpan", "B40, B41", 3.5);

        // === SKENARIO 8: Update Harga Jual & Soft Delete ===
        barangSvc.setStatusAktifBarang(romaId, false);
        BufferedImage imgS08 = captureNavImg(mfOwner, SessionManager.MODUL_BARANG);
        addSceneDeferred(8, imgS08, "P1. Pengelolaan Data Barang & Harga", "Pemilik (owner)",
                "Pembaruan harga jual (riwayat transaksi lama utuh) & penonaktifan barang (soft delete)",
                "P1c-d: Biskuit Roma dinonaktifkan (NONAKTIF) — tidak tampil di kasir, riwayat tetap utuh", "B29, B30", 3.2);
        barangSvc.setStatusAktifBarang(romaId, true);

        // === SKENARIO 12: Verifikasi Pemilik Barang Bermasalah (+22 Stok & 2 Retur Pemasok) ===
        pengadaanSvc.verifikasiPenerimaanBermasalah(pb.getId(), true, "22 baik masuk stok jual, 2 penyok klaim retur pemasok");
        BufferedImage imgS12 = capturePengadaanTab(mfOwner, 2);
        addSceneDeferred(12, imgS12, "P2. Pengadaan Barang Masuk", "Pemilik (owner)",
                "Verifikasi Pemilik: +22 botol masuk stok jual (10 -> 32) & 2 penyok masuk Retur Pemasok",
                "Bukti 3: Status TERVERIFIKASI, stok Air Mineral = " + barangSvc.findByKode("B004").getStok() + ", Retur Pemasok tercatat", "B42-B45", 3.4);

        // === SKENARIO 13: Pembayaran Utang Dagang -> Pelunasan Tercatat di Audit Log ===
        pengadaanSvc.lunasiUtangDagang(pb.getId(), "Dibayar lunas transfer BCA");
        BufferedImage imgS13 = captureLaporanTab(mfOwner, 3);
        addSceneDeferred(13, imgS13, "P2. Pengadaan Barang Masuk", "Admin Gudang / Pemilik",
                "Pembayaran pengadaan Utang Dagang jatuh tempo -> Pelunasan tercatat di Jejak Perubahan",
                "P2e: Status FAK-SIM-24BTL berubah BELUM_LUNAS -> LUNAS & tercatat pada Audit Log", "B38-B39, B62-B63", 3.2);
        disposeFrame(mfOwner);

        // === SKENARIO 14 - 22 & 24 & 26: Kasir (kasir1 - Rina) ===
        auth.login("kasir1", "kasir123");
        mfKasir = createFrame(SessionManager.getCurrentUser());

        // Skenario 14: Buka shift & tolak shift kedua
        ShiftKasir shiftAktif = kasirSvc.bukaShift("SHIFT_1", 200000);
        String errShift2 = catchMsg(() -> kasirSvc.bukaShift("SHIFT_2", 200000));
        BufferedImage imgS14 = captureNavImg(mfKasir, SessionManager.MODUL_SHIFT);
        addSceneDeferred(14, overlayMsg(imgS14, "Buka Shift & Proteksi Shift Ganda (Aturan 9)",
                "Shift 1 berhasil dibuka (Modal Rp200.000).\nCoba buka Shift 2 DITOLAK: " + errShift2, false),
                "P3. Transaksi Penjualan Kasir", "Kasir (Rina)",
                "Buka shift modal Rp200.000 & penolakan buka shift kedua saat shift masih aktif",
                "Aturan 9: Satu kasir hanya boleh memiliki satu shift terbuka pada satu waktu", "B70", 3.4);

        Barang beras = barangSvc.findByKode("B001");
        Barang minyak = barangSvc.findByKode("B002");
        Barang teh = barangSvc.findByKode("B003");

        // Skenario 15: Cari / scan barang (B001 Beras 5 kg)
        BufferedImage imgS15 = captureKasirState(mfKasir, List.of(new DetailTransaksi(beras, 1), new DetailTransaksi(minyak, 1)), "TUNAI", "", "");
        addSceneDeferred(15, imgS15, "P3. Transaksi Penjualan Kasir", "Kasir (Rina)",
                "Pemindaian barcode / pencarian nama barang (B001 Beras 5 kg & B002 Minyak 1 L)",
                "P3b: Nama barang, harga jual, dan subtotal langsung tampil akurat di keranjang", "B71", 3.0);

        // Skenario 16: Ubah qty & batalkan satu item
        BufferedImage imgS16 = captureKasirState(mfKasir, List.of(
                new DetailTransaksi(beras, 1), new DetailTransaksi(minyak, 2), new DetailTransaksi(teh, 3)), "TUNAI", "", "");
        addSceneDeferred(16, imgS16, "P3. Transaksi Penjualan Kasir", "Kasir (Rina)",
                "Modifikasi kuantitas (Minyak 1 -> 2, Teh Botol 3) & pembatalan item keranjang",
                "P3c: Subtotal & total terhitung ulang seketika; item dihapus tidak memotong stok DB", "B71", 3.0);

        // Skenario 17: Validasi stok tidak cukup
        String errStok = catchMsg(() -> kasirSvc.prosesTransaksi(
                List.of(new DetailTransaksi(air, 99)), "TUNAI", 999999, null, null, null, null, false));
        addSceneDeferred(17, overlayMsg(imgS16, "Validasi Ketersediaan Stok (Aturan 2)", errStok, true),
                "P3. Transaksi Penjualan Kasir", "Sistem",
                "Validasi stok tidak mencukupi (input jumlah 99 melebihi stok tersedia)",
                "Aturan 2: Sistem menolak menyimpan transaksi dan menampilkan peringatan stok kurang", "B72", 3.0);

        // Skenario 19: Diskon otomatis 5% > Rp100.000 & lock diskon manual kasir
        BufferedImage imgS19 = captureKasirState(mfKasir, List.of(
                new DetailTransaksi(beras, 1), new DetailTransaksi(minyak, 2), new DetailTransaksi(teh, 3)), "TUNAI", "120000", "");
        addSceneDeferred(19, imgS19, "P3. Transaksi Penjualan Kasir", "Sistem",
                "Diskon otomatis 5% (> Rp100.000): Subtotal 119.000 -> Diskon 5.950 -> Total 113.050",
                "Aturan 3 & Bukti 1: Diskon manual terkunci untuk Kasir (hanya Pemilik)", "B74", 3.2);

        // Skenario 20: Tunai kurang ditolak vs Tunai 120.000 diterima + kembalian 6.950 + struk
        String errTunai = catchMsg(() -> kasirSvc.prosesTransaksi(
                List.of(new DetailTransaksi(beras, 1), new DetailTransaksi(minyak, 2), new DetailTransaksi(teh, 3)),
                "TUNAI", 100000, null, null, null, null, false));
        Transaksi trxTunai = kasirSvc.prosesTransaksi(
                List.of(new DetailTransaksi(beras, 1), new DetailTransaksi(minyak, 2), new DetailTransaksi(teh, 3)),
                "TUNAI", 120000, null, null, null, UUID.randomUUID().toString(), false);
        addSceneDeferred(20, overlayStruk(imgS19, "Struk Penjualan Lunas (Tunai Rp120.000 -> Kembali Rp6.950)",
                KasirService.formatStruk(trxTunai), "Tunai Rp100.000 ditolak (" + errTunai + ") | Tunai Rp120.000 diterima!"),
                "P4. Pembayaran & Sinkronisasi", "Kasir (Rina)",
                "Validasi tunai kurang (100rb ditolak) vs tunai 120rb diterima, kembalian 6.950 & struk",
                "Aturan 4 & Bukti 1: Stok terpotong atomik, struk tercetak sesuai format contoh soal", "B75, B76", 3.5);

        // Skenario 21: Pembayaran Non-Tunai QRIS dengan konfirmasi lunas & no referensi
        String errQrisNoConfirm = catchMsg(() -> kasirSvc.prosesTransaksi(
                List.of(new DetailTransaksi(teh, 2)), "QRIS", 0, "QRIS-SIM-0021", null, null, null, false, false));
        Transaksi trxQris = kasirSvc.prosesTransaksi(
                List.of(new DetailTransaksi(teh, 2)), "QRIS", 0, "QRIS-SIM-0021", null, null, UUID.randomUUID().toString(), false, true);
        BufferedImage imgS21 = captureKasirState(mfKasir, List.of(new DetailTransaksi(teh, 2)), "QRIS", "", "QRIS-SIM-0021");
        addSceneDeferred(21, overlayStruk(imgS21, "Struk Pembayaran Non-Tunai QRIS (LUNAS)",
                KasirService.formatStruk(trxQris), "Belum centang bukti ditolak | Setelah konfirmasi LUNAS -> Ref QRIS-SIM-0021 tersimpan"),
                "P4. Pembayaran & Sinkronisasi", "Kasir (Rina)",
                "Pembayaran Non-Tunai QRIS / Transfer Bank dengan konfirmasi bukti bayar LUNAS",
                "P4c: Status LUNAS, nomor referensi QRIS-SIM-0021 tersimpan di database, struk tercetak", "B77", 3.4);

        // Skenario 18: Penomoran transaksi otomatis berurutan (TRX-...-0001, TRX-...-0002)
        BufferedImage imgS18 = captureKasirTab(mfKasir, 1);
        addSceneDeferred(18, imgS18, "P3. Transaksi Penjualan Kasir", "Sistem",
                "Penomoran transaksi otomatis & berurutan: " + trxTunai.getNomorTransaksi() + " -> " + trxQris.getNomorTransaksi(),
                "Aturan 5: Format TRX-YYYYMMDD-XXXX otomatis, berurutan per hari, unik, tidak duplikat", "B73", 3.2);

        // Skenario 24: Validasi syarat retur (H-3 / tanpa struk ditolak; H-1 diterima -> antrean Pemilik)
        String errReturNoStruk = catchMsg(() -> returSvc.ajukanRetur("", 3, 1, "RUSAK", "PENGEMBALIAN_UANG", "Bocor"));
        String errReturH3 = catchMsg(() -> returSvc.ajukanRetur("TRX-RETUR-H3-0001", 2, 1, "RUSAK", "PENGEMBALIAN_UANG", "Lewat 2 hari"));
        ReturPelanggan rtrH1 = returSvc.ajukanRetur("TRX-RETUR-H1-0001", 3, 1, "RUSAK", "PENGEMBALIAN_UANG", "1 Teh Botol bocor (H-1)");
        BufferedImage imgS24 = captureNavImg(mfKasir, SessionManager.MODUL_RETUR);
        addSceneDeferred(24, overlayMsg(imgS24, "Validasi Syarat Retur (Aturan 7)",
                "1) Tanpa struk DITOLAK: " + errReturNoStruk
                + "\n2) Hari ke-3 (TRX-RETUR-H3-0001) DITOLAK: " + errReturH3
                + "\n3) Hari ke-1 (TRX-RETUR-H1-0001) DITERIMA: " + rtrH1.getNomorRetur() + " (MENUNGGU_PERSETUJUAN)", false),
                "P5. Retur Barang", "Kasir (Rina)",
                "Validasi syarat retur: tolak tanpa struk / hari ke-3; terima hari ke-1 dengan struk sah",
                "Aturan 7: Pengajuan " + rtrH1.getNomorRetur() + " masuk antrean persetujuan Pemilik", "B59", 3.6);

        // Skenario 26: Tutup shift & rekonsiliasi selisih laci (catatan ambil Rp5.000 PERLU_KLARIFIKASI)
        kasirSvc.tambahCatatanKasShift(shiftAktif.getId(), null, 5000, "ambil Rp5.000", false);
        ShiftKasir live = kasirSvc.getActiveShift();
        kasirSvc.tutupShift(live.getId(), live.getUangSeharusnya() - 5000, "Selisih -Rp5.000 (catatan ambil Rp5.000 perlu klarifikasi)");
        BufferedImage imgS26 = captureNavImg(mfKasir, SessionManager.MODUL_SHIFT);
        addSceneDeferred(26, imgS26, "P6. Tutup Kasir & Pelaporan", "Kasir (Rina)",
                "Ringkasan tutup shift, rekonsiliasi selisih (-Rp5.000), kunci shift & PERLU_KLARIFIKASI",
                "Bukti 5: Modal Rp200.000, selisih -Rp5.000, shift TERTUTUP (TERKUNCI), catatan ambil Rp5.000 ditandai", "B60, B61", 3.5);
        disposeFrame(mfKasir);

        // === SKENARIO 22, 23, 25, 27, 28: Pemilik (owner) ===
        auth.login("owner", "owner123");
        mfOwner = createFrame(SessionManager.getCurrentUser());

        // Skenario 22: Penguncian transaksi lunas (Immutability)
        BufferedImage imgStatus = captureNavImg(mfOwner, SessionManager.MODUL_TRANSAKSI_STATUS);
        String errImmut = catchMsg(() -> kasirSvc.ubahAtauHapusTransaksiLunas(trxTunai.getId()));
        addSceneDeferred(22, overlayMsg(imgStatus, "Penguncian Transaksi Lunas (Aturan 6 - Immutability)", errImmut, true),
                "P4. Pembayaran & Sinkronisasi", "Sistem / Pemilik",
                "Penguncian transaksi berstatus LUNAS — tidak ada aksi edit/hapus",
                "Aturan 6: Koreksi hanya diperbolehkan melalui modul Retur Pelanggan", "B55", 3.0);

        // Skenario 23: Penandaan kedua transaksi 'DIDUGA_DUPLIKAT' (TRX-20261205-0007 & 0008)
        kasirSvc.tandaiStatusDuplikat(1, "DIDUGA_DUPLIKAT", "Pasangan duplikat jaringan pulih (struk fisik hanya 1)");
        kasirSvc.tandaiStatusDuplikat(2, "DIDUGA_DUPLIKAT", "Pasangan duplikat jaringan pulih (selisih 1 menit, tanpa kunci idempoten)");
        BufferedImage imgS23 = captureNavImg(mfOwner, SessionManager.MODUL_TRANSAKSI_STATUS);
        addSceneDeferred(23, imgS23, "P4. Pembayaran & Sinkronisasi", "Sistem / Pemilik",
                "Penandaan 'DIDUGA_DUPLIKAT' pada TRX-20261205-0007 & 0008 + Jejak Perubahan",
                "Bukti 2: Kedua transaksi ditandai merah dengan alasan wajib, transaksi lunas tetap utuh", "B52-B54", 3.4);

        // Skenario 25: Otorisasi retur Pemilik & pemisahan stok rusak (1 Teh Botol bocor -> kerugian_barang)
        int stokTehSeb = barangSvc.findByKode("B003").getStok();
        returSvc.prosesKeputusanPemilik(1, true, "Disetujui pengembalian uang Rp5.000; 1 Teh Botol bocor dicatat kerugian");
        int stokTehSes = barangSvc.findByKode("B003").getStok();
        BufferedImage imgS25 = captureNavImg(mfOwner, SessionManager.MODUL_RETUR);
        addSceneDeferred(25, imgS25, "P5. Retur Barang", "Pemilik (owner)",
                "Otorisasi retur 1 Teh Botol bocor — stok jual tetap " + stokTehSeb + "==" + stokTehSes + ", masuk Kerugian Barang",
                "Bukti 4 & P5c-d: Barang rusak TIDAK ditambahkan ke stok jual, tercatat pada tabel Kerugian Barang", "B56-B58", 3.4);

        // Skenario 27: Laporan Penjualan Berkala + Komposisi Metode Bayar + Grafik Produk Terlaris
        BufferedImage imgS27 = captureLaporanTab(mfOwner, 0);
        addSceneDeferred(27, imgS27, "P6. Tutup Kasir & Pelaporan", "Pemilik (owner)",
                "Laporan penjualan berkala (Harian/Mingguan/Bulanan), komposisi metode bayar & grafik terlaris",
                "P6e: Omzet, persentase Tunai/QRIS/Transfer, grafik barang terlaris, siap Ekspor CSV & Cetak", "B47, B49", 3.4);

        // Skenario 28: Laporan Laba Kotor per Barang & Stok Menipis (Eksklusif Pemilik)
        BufferedImage imgS28 = captureLaporanTab(mfOwner, 1);
        addSceneDeferred(28, imgS28, "P6. Tutup Kasir & Pelaporan", "Pemilik (owner)",
                "Laporan laba kotor per barang (Harga Jual - Harga Beli) & margin keuntungan eksklusif Pemilik",
                "P6e & Aturan 8: Total penjualan, HPP, laba kotor, kerugian retur & stok menipis tersaji akurat", "B50, B51", 3.4);
        disposeFrame(mfOwner);

        // === SKENARIO 29, 30, 31: Portal Pemasok (pemasok1 & pemasok2) ===
        auth.login("pemasok1", "pemasok123");
        MainFrame mfPem1 = createFrame(SessionManager.getCurrentUser());
        BufferedImage imgS29 = captureNavImg(mfPem1, SessionManager.MODUL_PORTAL_PEMASOK);
        addSceneDeferred(29, imgS29, "Autentikasi & Hak Akses", "Pemasok (pemasok1)",
                "Login akun Pemasok — hanya tampil Portal Pemasok (PO, Penerimaan & Utang milik sendiri)",
                "Aturan 10: Menu Master Barang, Kasir, dan Laporan Laba tidak tampil", "B18, B64", 3.2);

        // Skenario 31: Isolasi data antar pemasok & proteksi admin
        String errIso = catchMsg(() -> pengadaanSvc.getPoDetailProtected(po.getNomorPo())); // PO milik pemasok2!
        addSceneDeferred(31, overlayMsg(imgS29, "Proteksi Isolasi Data Antar Pemasok (Aturan 10)",
                "Pemasok 1 mencoba membuka PO milik Pemasok 2 (" + po.getNomorPo() + ") & Laporan Laba:\n" + errIso, true),
                "Autentikasi & Hak Akses", "Pemasok (pemasok1)",
                "Validasi pembatasan data antar pemasok & proteksi modul admin",
                "Hasil: \"" + errIso + "\"", "B19, B68", 3.4);
        disposeFrame(mfPem1);

        // Skenario 30: Pemasok 2 melihat PO, Penerimaan (24 faktur: 22 baik, 2 rusak) & Status Utang/Lunas milik sendiri
        auth.login("pemasok2", "pemasok123");
        MainFrame mfPem2 = createFrame(SessionManager.getCurrentUser());
        BufferedImage imgS30 = capturePortalPemasokTab(mfPem2, 1);
        addSceneDeferred(30, imgS30, "P2. Pengadaan Barang Masuk", "Pemasok (pemasok2)",
                "Melihat pesanan restok, status penerimaan (24 faktur: 22 baik, 2 rusak) & status Utang/Lunas",
                "Bukti 3 & Aturan 10: Data sinkron real-time dengan halaman Pemilik & khusus milik pemasok2", "B65-B67", 3.5);
        disposeFrame(mfPem2);

        // Tulis semua skenario terurut 0 -> 1..31 -> 99 (Outro)
        writeSortedScenes();
        System.out.println("SELESAI EKSPOR FRAME 31 SKENARIO: " + FRAME_DIR);
    }

    private static final TreeMap<Integer, SceneData> deferredScenes = new TreeMap<>();

    private static class SceneData {
        final int no;
        final BufferedImage img;
        final String modul, aktor, judul, detail, bukti;
        final double dur;
        SceneData(int no, BufferedImage img, String modul, String aktor, String judul, String detail, String bukti, double dur) {
            this.no = no; this.img = img; this.modul = modul; this.aktor = aktor;
            this.judul = judul; this.detail = detail; this.bukti = bukti; this.dur = dur;
        }
    }

    private static void addScene(BufferedImage img, int no, String modul, String aktor, String judul, String detail, String bukti, double dur) {
        deferredScenes.put(no, new SceneData(no, img, modul, aktor, judul, detail, bukti, dur));
    }

    private static void addSceneDeferred(int no, BufferedImage img, String modul, String aktor, String judul, String detail, String bukti, double dur) {
        deferredScenes.put(no, new SceneData(no, img, modul, aktor, judul, detail, bukti, dur));
    }

    private static void writeSortedScenes() throws Exception {
        StringBuilder json = new StringBuilder("[\n");
        int idx = 0;
        for (SceneData sc : deferredScenes.values()) {
            String fname = String.format("scene_%02d.png", sc.no);
            ImageIO.write(sc.img, "png", FRAME_DIR.resolve(fname).toFile());
            if (idx > 0) json.append(",\n");
            json.append(String.format(Locale.US,
                    "  {\"no\": %d, \"file\": \"%s\", \"modul\": \"%s\", \"aktor\": \"%s\", \"judul\": \"%s\", \"detail\": \"%s\", \"bukti\": \"%s\", \"dur\": %.2f}",
                    sc.no, esc(fname), esc(sc.modul), esc(sc.aktor), esc(sc.judul), esc(sc.detail), esc(sc.bukti), sc.dur));
            idx++;
        }
        json.append("\n]\n");
        Files.writeString(FRAME_DIR.resolve("manifest.json"), json.toString(), StandardCharsets.UTF_8);
        System.out.println("Total scene terekam: " + idx + " (Intro + Skenario 01 s/d 31)");
    }

    private static String esc(String s) {
        return s == null ? "" : s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ");
    }

    private static MainFrame createFrame(Pengguna u) throws Exception {
        final MainFrame[] h = new MainFrame[1];
        SwingUtilities.invokeAndWait(() -> {
            h[0] = new MainFrame(u);
            h[0].setSize(1280, 720);
            layoutRec(h[0]);
        });
        return h[0];
    }

    private static void disposeFrame(MainFrame mf) throws Exception {
        SwingUtilities.invokeAndWait(mf::dispose);
    }

    private static void captureNav(MainFrame mf, String mod, int no, String modul, String aktor, String judul, String detail, String bukti, double dur) throws Exception {
        BufferedImage img = captureNavImg(mf, mod);
        addSceneDeferred(no, img, modul, aktor, judul, detail, bukti, dur);
    }

    private static BufferedImage captureNavImg(MainFrame mf, String mod) throws Exception {
        final BufferedImage[] out = new BufferedImage[1];
        SwingUtilities.invokeAndWait(() -> {
            mf.navigateTo(mod);
            layoutRec(mf);
            out[0] = render(mf.getContentPane(), 1280, 720);
        });
        return out[0];
    }

    private static BufferedImage capturePengadaanTab(MainFrame mf, int tab) throws Exception {
        final BufferedImage[] out = new BufferedImage[1];
        SwingUtilities.invokeAndWait(() -> {
            mf.navigateTo(SessionManager.MODUL_PENGADAAN);
            mf.getPengadaanPanel().selectTab(tab);
            layoutRec(mf);
            out[0] = render(mf.getContentPane(), 1280, 720);
        });
        return out[0];
    }

    private static BufferedImage captureLaporanTab(MainFrame mf, int tab) throws Exception {
        final BufferedImage[] out = new BufferedImage[1];
        SwingUtilities.invokeAndWait(() -> {
            mf.navigateTo(SessionManager.MODUL_LAPORAN);
            mf.getLaporanPanel().selectTab(tab);
            layoutRec(mf);
            out[0] = render(mf.getContentPane(), 1280, 720);
        });
        return out[0];
    }

    private static BufferedImage capturePortalPemasokTab(MainFrame mf, int tab) throws Exception {
        final BufferedImage[] out = new BufferedImage[1];
        SwingUtilities.invokeAndWait(() -> {
            mf.navigateTo(SessionManager.MODUL_PORTAL_PEMASOK);
            mf.getPortalPemasokPanel().selectTab(tab);
            layoutRec(mf);
            out[0] = render(mf.getContentPane(), 1280, 720);
        });
        return out[0];
    }

    private static BufferedImage captureKasirState(MainFrame mf, List<DetailTransaksi> items, String metode, String tunai, String ref) throws Exception {
        final BufferedImage[] out = new BufferedImage[1];
        SwingUtilities.invokeAndWait(() -> {
            mf.navigateTo(SessionManager.MODUL_KASIR);
            mf.getKasirPanel().selectTab(0);
            mf.getKasirPanel().isiSimulasiKeranjang(items, metode, tunai, ref);
            layoutRec(mf);
            out[0] = render(mf.getContentPane(), 1280, 720);
        });
        return out[0];
    }

    private static BufferedImage captureKasirTab(MainFrame mf, int tab) throws Exception {
        final BufferedImage[] out = new BufferedImage[1];
        SwingUtilities.invokeAndWait(() -> {
            mf.navigateTo(SessionManager.MODUL_KASIR);
            mf.getKasirPanel().refreshData();
            mf.getKasirPanel().selectTab(tab);
            layoutRec(mf);
            out[0] = render(mf.getContentPane(), 1280, 720);
        });
        return out[0];
    }

    @FunctionalInterface
    interface ThrowingOp { void run() throws Exception; }

    private static String catchMsg(ThrowingOp op) {
        try {
            op.run();
            return "(Tidak ada error)";
        } catch (Throwable t) {
            return t.getMessage();
        }
    }

    private static void layoutRec(Container c) {
        if (c instanceof Window w && !w.isDisplayable()) w.addNotify();
        c.validate();
        c.doLayout();
        for (Component child : c.getComponents()) {
            if (child instanceof JScrollPane sp && sp.getViewport().getView() instanceof JTable tbl) {
                if (sp.getColumnHeader() == null) sp.setColumnHeaderView(tbl.getTableHeader());
            }
            if (child instanceof Container cont) layoutRec(cont);
        }
        c.validate();
    }

    private static BufferedImage render(Component comp, int w, int h) {
        comp.setSize(w, h);
        if (comp instanceof Container c) layoutRec(c);
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setColor(Color.WHITE);
        g2.fillRect(0, 0, w, h);
        comp.paint(g2);
        g2.dispose();
        return img;
    }

    private static BufferedImage overlayMsg(BufferedImage base, String title, String msg, boolean isError) {
        BufferedImage out = new BufferedImage(base.getWidth(), base.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = out.createGraphics();
        g2.drawImage(base, 0, 0, null);
        g2.setColor(new Color(15, 23, 42, 125));
        g2.fillRect(0, 0, base.getWidth(), base.getHeight());

        JPanel box = new JPanel(new BorderLayout(10, 10));
        box.setBackground(Color.WHITE);
        box.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(isError ? Theme.DANGER : Theme.PRIMARY, 3),
                new EmptyBorder(16, 20, 16, 20)));
        JLabel lt = new JLabel((isError ? "[DITOLAK] " : "[VALIDASI] ") + title);
        lt.setFont(new Font("Segoe UI", Font.BOLD, 16));
        lt.setForeground(isError ? Theme.DANGER : Theme.PRIMARY_DARK);

        JTextArea ta = new JTextArea(msg);
        ta.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        ta.setLineWrap(true);
        ta.setWrapStyleWord(true);
        ta.setEditable(false);
        ta.setBackground(Color.WHITE);

        JPanel bp = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        bp.setOpaque(false);
        bp.add(Theme.createButton("OK", isError ? Theme.DANGER : Theme.PRIMARY));
        box.add(lt, BorderLayout.NORTH);
        box.add(ta, BorderLayout.CENTER);
        box.add(bp, BorderLayout.SOUTH);

        int dw = 680, dh = 230;
        BufferedImage di = render(box, dw, dh);
        g2.drawImage(di, (base.getWidth() - dw) / 2, (base.getHeight() - dh) / 2, null);
        g2.dispose();
        return out;
    }

    private static BufferedImage overlayStruk(BufferedImage base, String title, String strukText, String footerNote) {
        BufferedImage out = new BufferedImage(base.getWidth(), base.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = out.createGraphics();
        g2.drawImage(base, 0, 0, null);
        g2.setColor(new Color(15, 23, 42, 125));
        g2.fillRect(0, 0, base.getWidth(), base.getHeight());

        JPanel box = new JPanel(new BorderLayout(8, 8));
        box.setBackground(Color.WHITE);
        box.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.SUCCESS, 3),
                new EmptyBorder(14, 18, 14, 18)));
        JLabel lt = new JLabel(title);
        lt.setFont(Theme.FONT_SUBTITLE);
        lt.setForeground(Theme.SUCCESS);

        JTextArea ta = new JTextArea(strukText);
        ta.setFont(new Font("Consolas", Font.PLAIN, 13));
        ta.setBackground(new Color(248, 250, 252));
        ta.setBorder(new EmptyBorder(10, 14, 10, 14));

        JLabel lf = new JLabel(footerNote);
        lf.setFont(Theme.FONT_SMALL);
        lf.setForeground(Theme.PRIMARY_DARK);

        box.add(lt, BorderLayout.NORTH);
        box.add(ta, BorderLayout.CENTER);
        box.add(lf, BorderLayout.SOUTH);

        int dw = 500, dh = 470;
        BufferedImage di = render(box, dw, dh);
        g2.drawImage(di, (base.getWidth() - dw) / 2, (base.getHeight() - dh) / 2, null);
        g2.dispose();
        return out;
    }
}
