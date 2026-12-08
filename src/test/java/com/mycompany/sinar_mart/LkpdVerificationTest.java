package com.mycompany.sinar_mart;

import com.mycompany.sinar_mart.config.SessionManager;
import com.mycompany.sinar_mart.dao.*;
import com.mycompany.sinar_mart.model.*;
import com.mycompany.sinar_mart.service.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Pengujian otomatis seluruh 31 Skenario Uji Coba LKPD terhadap database sinar_mart (Laragon MySQL).
 */
public class LkpdVerificationTest {

    private static int passed = 0;
    private static int failed = 0;

    private static final AuthService auth = new AuthService();
    private static final BarangService barangService = new BarangService();
    private static final PengadaanService pengadaanService = new PengadaanService();
    private static final KasirService kasirService = new KasirService();
    private static final ReturService returService = new ReturService();
    private static final TransaksiDAO transaksiDAO = new TransaksiDAO();
    private static final ShiftDAO shiftDAO = new ShiftDAO();
    private static final LaporanDAO laporanDAO = new LaporanDAO();
    private static final AuditLogDAO auditLogDAO = new AuditLogDAO();

    public static void main(String[] args) throws Exception {
        System.out.println("=== PENGUJIAN 31 SKENARIO LKPD TOKO SINAR MART ===");

        // 1. Login Kasir
        test(1, "Login Kasir & Hak Akses", () -> {
            Pengguna u = auth.login("kasir1", "kasir123");
            assertTrue("KASIR".equals(u.getRole()), "Role bukan KASIR");
            assertTrue(SessionManager.canAccess(SessionManager.MODUL_KASIR), "Kasir harus bisa akses Kasir");
            assertTrue(SessionManager.canAccess(SessionManager.MODUL_RETUR), "Kasir harus bisa akses Retur");
            assertTrue(SessionManager.canAccess(SessionManager.MODUL_SHIFT), "Kasir harus bisa akses Shift");
            assertTrue(!SessionManager.canAccess(SessionManager.MODUL_BARANG), "Kasir tidak boleh akses Master Barang");
            assertTrue(!SessionManager.canAccess(SessionManager.MODUL_LAPORAN), "Kasir tidak boleh akses Laporan Laba");
        });

        // 4. Proteksi Hak Akses Kasir
        test(4, "Proteksi Hak Akses Menu Administratif (Kasir)", () -> {
            expectException(SecurityException.class, SessionManager.ACCESS_DENIED_MESSAGE,
                    () -> SessionManager.requireAccess(SessionManager.MODUL_BARANG));
            expectException(SecurityException.class, SessionManager.ACCESS_DENIED_MESSAGE,
                    () -> SessionManager.requireAccess(SessionManager.MODUL_LAPORAN));
        });

        // 2. Login Admin Gudang
        test(2, "Login Admin Gudang & Hak Akses", () -> {
            Pengguna u = auth.login("gudang1", "gudang123");
            assertTrue("ADMIN_GUDANG".equals(u.getRole()), "Role bukan ADMIN_GUDANG");
            assertTrue(SessionManager.canAccess(SessionManager.MODUL_BARANG), "Admin Gudang bisa akses Barang");
            assertTrue(SessionManager.canAccess(SessionManager.MODUL_PENGADAAN), "Admin Gudang bisa akses Pengadaan");
            assertTrue(!SessionManager.canAccess(SessionManager.MODUL_KASIR), "Admin Gudang tidak boleh akses Kasir");
            assertTrue(!SessionManager.canAccess(SessionManager.MODUL_LAPORAN), "Admin Gudang tidak boleh akses Laporan");
        });

        // 5. Daftar barang baru barcode unik (Admin Gudang)
        final int[] biskuitId = {0};
        test(5, "Pendaftaran Barang Baru Barcode Unik (8991001 Biskuit Roma)", () -> {
            Barang b = new Barang();
            b.setKodeBarang("8991001");
            b.setNamaBarang("Biskuit Roma");
            b.setKategori("Makanan Ringan");
            b.setSatuan("Pcs");
            b.setHargaBeli(6000);
            b.setStok(50);
            biskuitId[0] = barangService.tambahBarang(b, false, null);
            assertTrue(biskuitId[0] > 0, "Gagal menyimpan barang baru");
            Barang found = barangService.findByKode("8991001");
            assertTrue(found != null && "Biskuit Roma".equals(found.getNamaBarang()), "Barang tidak ditemukan");
        });

        // 6. Cegah duplikasi barcode
        test(6, "Validasi Pencegahan Duplikasi Barcode", () -> {
            Barang dup = new Barang();
            dup.setKodeBarang("8991001");
            dup.setNamaBarang("Biskuit Duplikat");
            dup.setKategori("Makanan Ringan");
            dup.setSatuan("Pcs");
            dup.setHargaBeli(6000);
            dup.setStok(10);
            expectException(IllegalArgumentException.class, "Kode barcode sudah digunakan",
                    () -> barangService.tambahBarang(dup, false, null));
        });

        // 3. Login Pemilik
        test(3, "Login Pemilik (Superadmin)", () -> {
            Pengguna u = auth.login("owner", "owner123");
            assertTrue("PEMILIK".equals(u.getRole()), "Role bukan PEMILIK");
            assertTrue(SessionManager.canAccess(SessionManager.MODUL_BARANG), "Owner akses Barang");
            assertTrue(SessionManager.canAccess(SessionManager.MODUL_LAPORAN), "Owner akses Laporan");
            assertTrue(SessionManager.canAccess(SessionManager.MODUL_PENGADAAN), "Owner akses Pengadaan");
        });

        // 7. Penetapan harga jual & stok min (tolak < beli tanpa otorisasi; terima 7500 & min 10)
        test(7, "Penetapan Harga Jual (5500 ditolak vs 7500 diterima) & Stok Min 10", () -> {
            Barang b = barangService.findByKode("8991001");
            b.setHargaJual(5500);
            b.setStokMinimum(10);
            expectException(IllegalArgumentException.class, "Harga jual tidak boleh lebih rendah",
                    () -> barangService.updateBarang(b, false, null));
            b.setHargaJual(7500);
            b.setStokMinimum(10);
            barangService.updateBarang(b, false, null);
            Barang after = barangService.findByKode("8991001");
            assertTrue(after.getHargaJual() == 7500 && after.getStokMinimum() == 10, "Harga jual/stok min gagal update");
        });

        // 8. Pembaruan harga jual (riwayat lama utuh) & soft delete
        test(8, "Update Harga Jual Tanpa Ubah Riwayat Lama & Soft Delete Barang", () -> {
            Transaksi oldTrxBefore = transaksiDAO.findByNomor("TRX-20261205-0007");
            double oldPriceInHistory = oldTrxBefore.getItems().get(0).getHargaJualSnapshot();

            Barang beras = barangService.findByKode("B001");
            beras.setHargaJual(70000);
            barangService.updateBarang(beras, false, null);

            Transaksi oldTrxAfter = transaksiDAO.findByNomor("TRX-20261205-0007");
            assertTrue(oldTrxAfter.getItems().get(0).getHargaJualSnapshot() == oldPriceInHistory,
                    "Riwayat harga lama ikut berubah!");

            // Kembalikan harga Beras ke 68000 untuk uji Bukti Kejadian 1 di skenario 19
            beras.setHargaJual(68000);
            barangService.updateBarang(beras, false, null);

            // Soft delete Biskuit Roma lalu cek tidak muncul di pencarian aktif kasir
            barangService.setStatusAktifBarang(biskuitId[0], false);
            List<Barang> activeSearch = barangService.searchActiveBarang("8991001");
            assertTrue(activeSearch.isEmpty(), "Barang nonaktif masih muncul di pencarian aktif!");
            barangService.setStatusAktifBarang(biskuitId[0], true);
        });

        // 9. Monitoring stok minimum (Admin Gudang)
        test(9, "Monitoring Peringatan Stok di Bawah Minimum", () -> {
            auth.login("gudang1", "gudang123");
            List<Barang> low = barangService.getStokMenipis();
            assertTrue(!low.isEmpty(), "Daftar stok menipis kosong");
            boolean hasAirMineral = low.stream().anyMatch(x -> "B004".equals(x.getKodeBarang()));
            assertTrue(hasAirMineral, "Air Mineral B004 (stok 10 <= min 15) harus muncul di alert");
        });

        // 10. Pembuatan Purchase Order (PO)
        final PesananPembelian[] createdPo = {null};
        test(10, "Pembuatan Purchase Order (PO) Otomatis", () -> {
            Barang air = barangService.findByKode("B004");
            DetailPesananPembelian d = new DetailPesananPembelian();
            d.setBarangId(air.getId());
            d.setHargaBeli(air.getHargaBeli());
            d.setQtyPesan(24);
            createdPo[0] = pengadaanService.buatPurchaseOrder(2, List.of(d), "PO Uji Skenario 10");
            assertTrue(createdPo[0].getNomorPo().startsWith("PO-"), "Nomor PO tidak otomatis");
            assertTrue("MENUNGGU_PENERIMAAN".equals(createdPo[0].getStatus()), "Status PO salah");
        });

        // 11. Pencatatan barang masuk bermasalah (24 faktur: 22 baik, 2 penyok -> stok belum naik!)
        final PenerimaanBarang[] createdPb = {null};
        final int[] stokAirSebelum = {0};
        test(11, "Penerimaan Barang Bermasalah (22 Baik, 2 Penyok -> Ditahan)", () -> {
            Barang air = barangService.findByKode("B004");
            stokAirSebelum[0] = air.getStok();
            DetailPenerimaanBarang dp = new DetailPenerimaanBarang();
            dp.setBarangId(air.getId());
            dp.setQtyFaktur(24);
            dp.setQtyBaik(22);
            dp.setQtyRusak(2);
            dp.setHargaBeli(air.getHargaBeli());
            dp.setKeteranganKondisi("22 baik, 2 botol penyok");
            createdPb[0] = pengadaanService.catatPenerimaanBarang(
                    createdPo[0].getId(), "FAK-UJI-24BTL", List.of(dp), "UTANG_DAGANG",
                    LocalDate.now().plusDays(14), "Fisik 2 penyok menunggu verifikasi");
            assertTrue("MENUNGGU_VERIFIKASI_PEMILIK".equals(createdPb[0].getStatusVerifikasi()),
                    "Status harus MENUNGGU_VERIFIKASI_PEMILIK");
            assertTrue(barangService.findByKode("B004").getStok() == stokAirSebelum[0],
                    "Stok tidak boleh bertambah sebelum verifikasi Pemilik!");
        });

        // 12. Verifikasi Pemilik atas penerimaan bermasalah
        test(12, "Verifikasi Pemilik Barang Bermasalah (+22 Stok & 2 Retur Pemasok)", () -> {
            auth.login("owner", "owner123");
            pengadaanService.verifikasiPenerimaanBermasalah(createdPb[0].getId(), true, "22 masuk stok, 2 klaim retur pemasok");
            assertTrue(barangService.findByKode("B004").getStok() == stokAirSebelum[0] + 22,
                    "Stok jual harus bertambah tepat 22 botol!");
            List<ReturPemasok> rps = pengadaanService.getReturPemasokList();
            assertTrue(rps.stream().anyMatch(r -> r.getPenerimaanId() == createdPb[0].getId() && r.getQtyRetur() == 2),
                    "2 botol rusak harus masuk daftar retur pemasok!");
        });

        // 13. Pembayaran Pengadaan Utang Dagang -> Pelunasan & Audit Log
        test(13, "Pembayaran Utang Dagang & Pelunasan Tercatat di Audit Log", () -> {
            auth.login("gudang1", "gudang123");
            pengadaanService.lunasiUtangDagang(createdPb[0].getId(), "Lunas transfer");
            PenerimaanBarang pbAfter = new PengadaanDAO().findPenerimaanById(createdPb[0].getId());
            assertTrue("LUNAS".equals(pbAfter.getStatusBayar()), "Status bayar harus LUNAS");
            List<AuditLog> logs = auditLogDAO.findRecent(10);
            assertTrue(logs.stream().anyMatch(l -> "PELUNASAN_UTANG_DAGANG".equals(l.getAksi())),
                    "Pelunasan utang harus masuk jejak perubahan");
        });

        // 14. Buka shift kasir & tolak shift ganda (Aturan 9)
        final ShiftKasir[] activeShift = {null};
        test(14, "Buka Shift Kasir (Modal 200rb) & Tolak Shift Ganda", () -> {
            auth.login("kasir1", "kasir123");
            activeShift[0] = kasirService.bukaShift("SHIFT_1", 200000);
            assertTrue(activeShift[0] != null && activeShift[0].getModalAwal() == 200000, "Shift gagal dibuka");
            expectException(IllegalStateException.class, "masih memiliki shift aktif",
                    () -> kasirService.bukaShift("SHIFT_2", 200000));
        });

        // 15 & 16. Scan/Cari Barang & Modifikasi Qty Keranjang
        test(15, "Pemindaian Barcode / Pencarian Nama Barang (B001 Beras 5 kg)", () -> {
            Barang beras = barangService.findByKode("B001");
            assertTrue(beras != null && "Beras 5 kg".equals(beras.getNamaBarang()) && beras.getHargaJual() == 68000,
                    "Barang B001 tidak sesuai");
        });

        test(16, "Modifikasi Qty & Pembatalan Item Keranjang", () -> {
            Barang beras = barangService.findByKode("B001");
            Barang minyak = barangService.findByKode("B002");
            List<DetailTransaksi> cart = new ArrayList<>();
            cart.add(new DetailTransaksi(beras, 1));
            cart.add(new DetailTransaksi(minyak, 2));
            cart.get(1).setQty(3);
            assertTrue(cart.get(1).getSubtotal() == 54000, "Subtotal tidak terhitung ulang");
            cart.remove(1);
            assertTrue(cart.size() == 1, "Item gagal dibatalkan");
        });

        // 17. Validasi Stok Tidak Mencukupi (Aturan 2)
        test(17, "Validasi Stok Tidak Mencukupi Ditolak", () -> {
            Barang air = barangService.findByKode("B004");
            DetailTransaksi d = new DetailTransaksi(air, air.getStok() + 10);
            expectException(IllegalArgumentException.class, "Stok tidak mencukupi",
                    () -> kasirService.prosesTransaksi(List.of(d), "TUNAI", 9999999, null, null, null, null, false));
        });

        // 18, 19, 20. Penomoran TRX, Diskon 5% > 100rb (Bukti 1), Tunai Kurang vs Lebih, Struk
        final Transaksi[] trxTunai = {null};
        test(18, "Penomoran Otomatis TRX-YYYYMMDD-XXXX", () -> {
            // Diuji bersamaan pada transaksi Bukti 1 di bawah
            Barang beras = barangService.findByKode("B001");
            Barang minyak = barangService.findByKode("B002");
            Barang teh = barangService.findByKode("B003");
            List<DetailTransaksi> cart = List.of(
                    new DetailTransaksi(beras, 1),
                    new DetailTransaksi(minyak, 2),
                    new DetailTransaksi(teh, 3)
            );
            // Uji Skenario 20a: Tunai kurang Rp100.000 ditolak
            expectException(IllegalArgumentException.class, "Pembayaran tunai kurang",
                    () -> kasirService.prosesTransaksi(cart, "TUNAI", 100000, null, null, null, null, false));

            // Uji Skenario 19b: Diskon manual oleh kasir ditolak
            expectException(SecurityException.class, "hanya dapat diberikan oleh Pemilik",
                    () -> kasirService.prosesTransaksi(cart, "TUNAI", 120000, null, 10.0, "Diskon manual", null, false));

            // Uji Tunai Rp120.000 berhasil
            String idemKey = UUID.randomUUID().toString();
            trxTunai[0] = kasirService.prosesTransaksi(cart, "TUNAI", 120000, null, null, null, idemKey, false);
            assertTrue(trxTunai[0].getNomorTransaksi().matches("TRX-\\d{8}-\\d{4}"), "Format nomor TRX salah");
            // Cek anti-duplikat dengan idempotencyKey sama
            Transaksi retry = kasirService.prosesTransaksi(cart, "TUNAI", 120000, null, null, null, idemKey, false);
            assertTrue(retry.getId() == trxTunai[0].getId(), "Idempotency key gagal mencegah duplikat!");
        });

        test(19, "Diskon Otomatis 5% > Rp100.000 (Subtotal 119.000 -> Diskon 5.950 -> Total 113.050)", () -> {
            assertTrue(trxTunai[0].getSubtotal() == 119000, "Subtotal bukan 119000");
            assertTrue(trxTunai[0].getDiskonNominal() == 5950, "Diskon bukan 5950");
            assertTrue(trxTunai[0].getTotalBayar() == 113050, "Total bukan 113050");
        });

        test(20, "Pembayaran Tunai 120.000 -> Kembalian 6.950 & Format Struk", () -> {
            assertTrue(trxTunai[0].getKembalian() == 6950, "Kembalian bukan 6950");
            String struk = KasirService.formatStruk(trxTunai[0]);
            assertTrue(struk.contains("TOKO SINAR MART") && struk.contains("113.050") && struk.contains("6.950"),
                    "Format struk tidak sesuai");
        });

        // 21. Pembayaran Non-Tunai QRIS / Transfer
        test(21, "Pembayaran Non-Tunai QRIS dengan Nomor Referensi & Status LUNAS", () -> {
            Barang teh = barangService.findByKode("B003");
            Transaksi qris = kasirService.prosesTransaksi(
                    List.of(new DetailTransaksi(teh, 2)), "QRIS", 0, "QRIS-TEST-99123", null, null, null, false);
            assertTrue("LUNAS".equals(qris.getStatus()) && "QRIS-TEST-99123".equals(qris.getNomorReferensi()),
                    "Pembayaran QRIS gagal");
        });

        // 22. Penguncian Transaksi Lunas (Immutability)
        test(22, "Penguncian Transaksi Lunas (Immutability Aturan 6)", () -> {
            expectException(UnsupportedOperationException.class, "tidak boleh diubah atau dihapus",
                    () -> kasirService.ubahAtauHapusTransaksiLunas(trxTunai[0].getId()));
        });

        // 23. Penandaan 'DIDUGA_DUPLIKAT' (Bukti Kejadian 2)
        test(23, "Deteksi & Penandaan Transaksi 'DIDUGA_DUPLIKAT' + Jejak Perubahan", () -> {
            auth.login("owner", "owner123");
            List<Integer> dupIds = transaksiDAO.findPotentialDuplicateIds();
            assertTrue(dupIds.contains(1) && dupIds.contains(2), "TRX-20261205-0007 & 0008 harus terdeteksi mirip");
            kasirService.tandaiStatusDuplikat(2, "DIDUGA_DUPLIKAT", "Kiriman ulang jaringan pulih, struk fisik hanya 1");
            Transaksi t2 = transaksiDAO.findById(2);
            assertTrue("DIDUGA_DUPLIKAT".equals(t2.getStatusDuplikat()) && "LUNAS".equals(t2.getStatus()),
                    "Status duplikat gagal ditandai");
        });

        // 24. Validasi Syarat Retur Pelanggan (Struk & Maks 2 Hari)
        final ReturPelanggan[] submittedRetur = {null};
        test(24, "Validasi Syarat Retur (Tolak Tanpa Struk / > 2 Hari; Terima <= 2 Hari)", () -> {
            auth.login("kasir1", "kasir123");
            // Tanpa struk -> ditolak
            expectException(IllegalArgumentException.class, "wajib disertakan",
                    () -> returService.ajukanRetur("", 3, 1, "RUSAK", "PENGEMBALIAN_UANG", "Bocor"));
            // Hari ke-6 (TRX-20261201-0001) -> ditolak
            expectException(IllegalArgumentException.class, "maksimal 2 hari",
                    () -> returService.ajukanRetur("TRX-20261201-0001", 1, 1, "RUSAK", "PENGEMBALIAN_UANG", "Lewat batas"));
            // Valid (transaksi baru hari ini) -> diterima & menunggu pemilik
            submittedRetur[0] = returService.ajukanRetur(trxTunai[0].getNomorTransaksi(), 3, 1, "RUSAK", "PENGEMBALIAN_UANG", "1 Teh Botol bocor");
            assertTrue("MENUNGGU_PERSETUJUAN".equals(submittedRetur[0].getStatus()), "Retur harus menunggu persetujuan Pemilik");
        });

        // 25. Otorisasi Retur Pemilik & Pemisahan Alur Stok Rusak (Bukti Kejadian 4)
        test(25, "Otorisasi Retur Pemilik & Pemisahan Stok Rusak ke Kerugian Barang", () -> {
            auth.login("owner", "owner123");
            int stokTehSebelum = barangService.findByKode("B003").getStok();
            returService.prosesKeputusanPemilik(submittedRetur[0].getId(), true, "Disetujui refund, botol bocor masuk kerugian");
            int stokTehSesudah = barangService.findByKode("B003").getStok();
            assertTrue(stokTehSesudah == stokTehSebelum, "Barang RUSAK tidak boleh menambah stok jual!");
            assertTrue(returService.getAllKerugian().stream().anyMatch(k -> k.getReturPelangganId() == submittedRetur[0].getId()),
                    "Barang rusak harus tercatat di tabel kerugian_barang!");
        });

        // 26. Tutup Shift & Rekonsiliasi Selisih Laci + Catatan 'ambil Rp5.000' (Bukti Kejadian 5)
        test(26, "Ringkasan Tutup Shift, Rekonsiliasi Selisih & Catatan PERLU_KLARIFIKASI", () -> {
            auth.login("kasir1", "kasir123");
            kasirService.tambahCatatanKasShift(activeShift[0].getId(), null, 5000, "ambil Rp5.000", false);
            List<CatatanKasShift> cats = shiftDAO.findCatatanByShift(activeShift[0].getId());
            assertTrue(cats.stream().anyMatch(c -> "PERLU_KLARIFIKASI".equals(c.getStatusKlarifikasi())),
                    "Catatan tanpa waktu/persetujuan harus PERLU_KLARIFIKASI");

            ShiftKasir live = kasirService.getActiveShift();
            ShiftKasir closed = kasirService.tutupShift(live.getId(), live.getUangSeharusnya() - 5000, "Selisih -5000");
            assertTrue("TERTUTUP".equals(closed.getStatus()) && closed.isTerkunci() && closed.getSelisih() == -5000,
                    "Tutup shift / selisih / kunci tidak sesuai");
        });

        // 27 & 28. Laporan Penjualan Berkala & Laba Kotor per Barang (Pemilik)
        test(27, "Laporan Penjualan Berkala (Omzet, Metode Bayar, Produk Terlaris)", () -> {
            auth.login("owner", "owner123");
            Map<String, Object> sum = laporanDAO.getRingkasanPenjualan(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31));
            assertTrue((Double) sum.get("total_omzet") > 0, "Total omzet harus > 0");
            assertTrue(!laporanDAO.getBarangTerlaris(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31)).isEmpty(),
                    "Daftar barang terlaris kosong");
        });

        test(28, "Laporan Laba Kotor per Barang & Stok Menipis (Eksklusif Pemilik)", () -> {
            List<Object[]> laba = laporanDAO.getLabaKotorPerBarang(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31));
            assertTrue(!laba.isEmpty(), "Data laba kotor kosong");
            double firstLaba = (Double) laba.get(0)[7];
            assertTrue(firstLaba > 0, "Laba kotor harus terhitung positif");
        });

        // 29, 30, 31. Login Pemasok, Lihat Data Sendiri, Isolasi Antar Pemasok & Proteksi Admin
        test(29, "Login Pemasok & Pembatasan Menu", () -> {
            Pengguna u = auth.login("pemasok1", "pemasok123");
            assertTrue("PEMASOK".equals(u.getRole()) && Integer.valueOf(1).equals(u.getPemasokId()), "Login pemasok1 gagal");
            assertTrue(SessionManager.canAccess(SessionManager.MODUL_PORTAL_PEMASOK), "Pemasok bisa akses Portal Pemasok");
            assertTrue(!SessionManager.canAccess(SessionManager.MODUL_BARANG), "Pemasok tidak boleh akses Master Barang");
            assertTrue(!SessionManager.canAccess(SessionManager.MODUL_KASIR), "Pemasok tidak boleh akses Kasir");
            assertTrue(!SessionManager.canAccess(SessionManager.MODUL_LAPORAN), "Pemasok tidak boleh akses Laporan");
        });

        test(30, "Pemasok Melihat Pesanan Restok, Status Penerimaan & Utang/Lunas Milik Sendiri", () -> {
            auth.login("pemasok2", "pemasok123"); // CV Tirta Segar Nusantara (id=2)
            List<PesananPembelian> pos = pengadaanService.getPoList();
            assertTrue(!pos.isEmpty() && pos.stream().allMatch(p -> p.getPemasokId() == 2),
                    "Pemasok 2 hanya boleh melihat PO miliknya");
            List<PenerimaanBarang> pbs = pengadaanService.getPenerimaanList(null);
            assertTrue(!pbs.isEmpty() && pbs.stream().allMatch(p -> p.getPemasokId() == 2),
                    "Pemasok 2 hanya boleh melihat penerimaan miliknya");
        });

        test(31, "Isolasi Data Antar Pemasok & Proteksi Halaman Admin", () -> {
            auth.login("pemasok1", "pemasok123"); // Pemasok 1 mencoba membuka PO milik Pemasok 2 (PO-20261205-0001)
            expectException(SecurityException.class, SessionManager.ACCESS_DENIED_MESSAGE,
                    () -> pengadaanService.getPoDetailProtected("PO-20261205-0001"));
            expectException(SecurityException.class, SessionManager.ACCESS_DENIED_MESSAGE,
                    () -> SessionManager.requireAccess(SessionManager.MODUL_BARANG));
            expectException(SecurityException.class, SessionManager.ACCESS_DENIED_MESSAGE,
                    () -> SessionManager.requireAccess(SessionManager.MODUL_LAPORAN));
        });

        System.out.println("==================================================");
        System.out.printf("HASIL AKHIR: %d LULUS, %d GAGAL dari 31 Skenario LKPD%n", passed, failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    @FunctionalInterface
    interface ThrowingRunnable {
        void run() throws Exception;
    }

    private static void test(int no, String name, ThrowingRunnable r) {
        try {
            r.run();
            passed++;
            System.out.printf("[LULUS] Skenario %02d: %s%n", no, name);
        } catch (Throwable t) {
            failed++;
            System.out.printf("[GAGAL] Skenario %02d: %s -> %s%n", no, name, t.getMessage());
            t.printStackTrace(System.out);
        }
    }

    private static void assertTrue(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    private static void expectException(Class<? extends Throwable> type, String containsMsg, ThrowingRunnable r) {
        try {
            r.run();
        } catch (Throwable t) {
            if (!type.isInstance(t)) {
                throw new AssertionError("Diharapkan exception " + type.getSimpleName() + ", tetapi mendapat " + t.getClass().getSimpleName() + ": " + t.getMessage());
            }
            if (containsMsg != null && (t.getMessage() == null || !t.getMessage().contains(containsMsg))) {
                throw new AssertionError("Pesan exception tidak sesuai. Diharapkan memuat: '" + containsMsg + "', aktual: '" + t.getMessage() + "'");
            }
            return;
        }
        throw new AssertionError("Diharapkan exception " + type.getSimpleName() + " ('" + containsMsg + "'), tetapi tidak terjadi.");
    }
}
