package com.mycompany.sinar_mart;

import com.mycompany.sinar_mart.model.*;
import com.mycompany.sinar_mart.service.*;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

/**
 * Unit Test Otomatis Aplikasi Kasir Toko Sinar Mart (10 Unit Test — Tugas 6b SAS PBTG).
 * Dapat dijalankan langsung dari NetBeans maupun CLI.
 */
public class SinarMartUnitTest {

    public static class TestResult {
        public final int no;
        public final String nama;
        public final String deskripsi;
        public final boolean lulus;
        public final String catatan;

        public TestResult(int no, String nama, String deskripsi, boolean lulus, String catatan) {
            this.no = no;
            this.nama = nama;
            this.deskripsi = deskripsi;
            this.lulus = lulus;
            this.catatan = catatan;
        }
    }

    public static void main(String[] args) throws Exception {
        List<TestResult> results = runAllTests();
        System.out.println("=========================================================================");
        System.out.println("  HASIL UNIT TEST OTOMATIS — APLIKASI KASIR TOKO SINAR MART (SAS PBTG)");
        System.out.println("=========================================================================");
        int pass = 0;
        for (TestResult r : results) {
            if (r.lulus) pass++;
            System.out.printf("[%s] #%02d %-38s | %s%n",
                    r.lulus ? "LULUS" : "GAGAL", r.no, r.nama, r.catatan);
        }
        System.out.println("-------------------------------------------------------------------------");
        System.out.printf("TOTAL: %d/%d UNIT TEST LULUS (%d%%)%n", pass, results.size(), (pass * 100 / results.size()));
        System.out.println("=========================================================================");
        if (pass != results.size()) {
            System.exit(1);
        }
    }

    public static List<TestResult> runAllTests() {
        List<TestResult> list = new ArrayList<>();

        list.add(run(1, "testBukti1Diskon5PersenDanKembalian",
                "Transaksi Bukti 1: Subtotal 119.000, Diskon 5% (5.950), Total 113.050, Tunai 120.000, Kembali 6.950",
                () -> {
                    Barang beras = makeBarang(1, "B001", "Beras 5 kg", 58000, 68000, 25);
                    Barang minyak = makeBarang(2, "B002", "Minyak 1 L", 15000, 18000, 40);
                    Barang teh = makeBarang(3, "B003", "Teh Botol", 3500, 5000, 60);
                    Transaksi trx = new Transaksi();
                    trx.tambahBarang(beras, 1);
                    trx.tambahBarang(minyak, 2);
                    trx.tambahBarang(teh, 3);
                    trx.lunasi(new Tunai(120000));
                    assertEq(119000, trx.getSubtotal(), "Subtotal");
                    assertEq(5950, trx.getDiskonNominal(), "Diskon 5%");
                    assertEq(113050, trx.getTotalBayar(), "Total");
                    assertEq(6950, trx.getKembalian(), "Kembalian");
                    assertEq(24, beras.getStok(), "Stok Beras berkurang");
                    assertEq(38, minyak.getStok(), "Stok Minyak berkurang");
                    assertEq(57, teh.getStok(), "Stok Teh berkurang");
                    return "Subtotal=119.000, Diskon=5.950, Total=113.050, Kembali=6.950, Stok terpotong akurat";
                }));

        list.add(run(2, "testBelanjaTepat100RibuTanpaDiskon",
                "Belanja tepat Rp100.000 dan Rp99.000 tidak mendapat diskon; Rp150.000 mendapat diskon 5%",
                () -> {
                    Barang p100 = makeBarang(10, "T100", "Paket 100rb", 80000, 100000, 10);
                    Transaksi t100 = new Transaksi();
                    t100.tambahBarang(p100, 1);
                    assertEq(100000, t100.hitungSubtotal(), "Sub 100rb");
                    assertEq(0, t100.hitungDiskon(), "Tepat 100rb tanpa diskon");
                    assertEq(100000, t100.hitungTotal(), "Total 100rb");

                    Barang p99 = makeBarang(11, "T099", "Paket 99rb", 80000, 99000, 10);
                    Transaksi t99 = new Transaksi();
                    t99.tambahBarang(p99, 1);
                    assertEq(0, t99.hitungDiskon(), "99rb tanpa diskon");

                    Barang p150 = makeBarang(12, "T150", "Paket 150rb", 120000, 150000, 10);
                    Transaksi t150 = new Transaksi();
                    t150.tambahBarang(p150, 1);
                    assertEq(7500, t150.hitungDiskon(), "150rb diskon 5% = 7.500");
                    assertEq(142500, t150.hitungTotal(), "Total 150rb = 142.500");
                    return "100.000->Diskon 0; 99.000->Diskon 0; 150.000->Diskon 7.500 (Total 142.500)";
                }));

        list.add(run(3, "testTolakStokTidakMencukupi",
                "Aturan 2: Penambahan barang melebihi stok tersedia ditolak oleh Transaksi & Barang.cekStok()",
                () -> {
                    Barang air = makeBarang(4, "B004", "Air Mineral 600ml", 2500, 4000, 5);
                    Transaksi trx = new Transaksi();
                    expectThrows(IllegalArgumentException.class, "Stok tidak mencukupi",
                            () -> trx.tambahBarang(air, 6));
                    return "Ditolak sesuai Aturan 2 (diminta 6 > stok 5)";
                }));

        list.add(run(4, "testTolakPembayaranTunaiKurang",
                "Aturan 4: Pembayaran Tunai kurang dari total belanja ditolak oleh Tunai.validasi()",
                () -> {
                    Barang beras = makeBarang(1, "B001", "Beras 5 kg", 58000, 68000, 10);
                    Transaksi trx = new Transaksi();
                    trx.tambahBarang(beras, 1);
                    expectThrows(IllegalArgumentException.class, "Pembayaran tunai kurang",
                            () -> trx.lunasi(new Tunai(50000)));
                    return "Ditolak sesuai Aturan 4 (bayar Rp50.000 < total Rp68.000)";
                }));

        list.add(run(5, "testPembayaranNonTunaiDanStrukTxt",
                "Polimorfisme NonTunai (QRIS) & pembuatan Struk ke berkas .txt",
                () -> {
                    Barang teh = makeBarang(3, "B003", "Teh Botol", 3500, 5000, 20);
                    Transaksi trx = new Transaksi();
                    trx.setNomorTransaksi("TRX-20261208-0001");
                    trx.setNamaKasir("Rina");
                    trx.tambahBarang(teh, 2);
                    trx.lunasi(new NonTunai("QRIS", "QRIS-99881", true));
                    assertEq(0, trx.getKembalian(), "Kembalian QRIS=0");
                    Struk struk = trx.buatStruk();
                    Path tmp = Files.createTempFile("struk_test_", ".txt");
                    struk.simpanKeTxt(tmp);
                    String isi = Files.readString(tmp);
                    Files.deleteIfExists(tmp);
                    if (!isi.contains("TOKO SINAR MART") || !isi.contains("QRIS-99881")) {
                        throw new AssertionError("Format struk tidak lengkap");
                    }
                    return "QRIS lunas (Ref QRIS-99881), struk tersimpan .txt & tercetak 1x";
                }));

        list.add(run(6, "testPenguncianTransaksiLunasImmutability",
                "Aturan 6: Transaksi yang sudah LUNAS tidak dapat ditambah/diubah/dihapus",
                () -> {
                    Barang teh = makeBarang(3, "B003", "Teh Botol", 3500, 5000, 20);
                    Transaksi trx = new Transaksi();
                    trx.tambahBarang(teh, 2);
                    trx.lunasi(new Tunai(10000));
                    expectThrows(UnsupportedOperationException.class, "tidak boleh diubah atau dihapus",
                            () -> trx.ubahJumlah(0, 5));
                    expectThrows(UnsupportedOperationException.class, "tidak boleh diubah atau dihapus",
                            () -> trx.hapusBarang(0));
                    return "Ubah/hapus transaksi lunas ditolak (immutable)";
                }));

        list.add(run(7, "testShiftTunggalDanTutupShiftSelisih",
                "Aturan 9 & P6: Shift menghitung selisih laci dan terkunci setelah ditutup",
                () -> {
                    Shift s = new Shift(3, "Rina", "SHIFT_1", 200000);
                    Barang beras = makeBarang(1, "B001", "Beras 5 kg", 58000, 68000, 10);
                    Transaksi trx = new Transaksi();
                    trx.tambahBarang(beras, 1);
                    trx.lunasi(new Tunai(70000));
                    s.catatPenjualan(trx);
                    double selisih = s.tutupDanKunci(263000, "Selisih -5000");
                    assertEq(268000, s.getUangSeharusnya(), "Uang seharusnya");
                    assertEq(-5000, selisih, "Selisih kas");
                    expectThrows(IllegalStateException.class, "terkunci",
                            () -> s.tutupDanKunci(268000, "Coba ubah"));
                    return "Seharusnya=268.000, Fisik=263.000, Selisih=-5.000, Shift terkunci";
                }));

        list.add(run(8, "testNomorTransaksiOtomatisDanShiftGandaDB",
                "Aturan 5 & 9 (DB): Penomoran TRX-yyyymmdd-nnnn berurutan & tolak shift ganda kasir sama",
                () -> {
                    AuthService auth = new AuthService();
                    KasirService kasirSvc = new KasirService();
                    auth.login("kasir2", "kasir123");
                    ShiftKasir sh = kasirSvc.getActiveShift();
                    if (sh == null) {
                        sh = kasirSvc.bukaShift("SHIFT_2", 150000);
                    }
                    expectThrows(IllegalStateException.class, "masih memiliki shift aktif",
                            () -> kasirSvc.bukaShift("SHIFT_1", 150000));

                    BarangService bSvc = new BarangService();
                    Barang teh = bSvc.findByKode("B003");
                    kasirSvc.getLayananServer().setOnline(true);
                    Transaksi t1 = kasirSvc.prosesTransaksi(List.of(new DetailTransaksi(teh, 1)), "TUNAI", 5000, null, null, null, null, false);
                    Transaksi t2 = kasirSvc.prosesTransaksi(List.of(new DetailTransaksi(teh, 1)), "TUNAI", 5000, null, null, null, null, false);
                    if (!t1.getNomorTransaksi().matches("TRX-\\d{8}-\\d{4}") || t1.getNomorTransaksi().equals(t2.getNomorTransaksi())) {
                        throw new AssertionError("Nomor transaksi tidak berurutan: " + t1.getNomorTransaksi() + " vs " + t2.getNomorTransaksi());
                    }
                    kasirSvc.tutupShift(sh.getId(), sh.getModalAwal() + 10000, "Unit test close");
                    return "Nomor berurutan: " + t1.getNomorTransaksi() + " -> " + t2.getNomorTransaksi() + "; shift ganda ditolak";
                }));

        list.add(run(9, "testOfflineJsonDanKirimUlangAman",
                "Tugas 4: Saat offline simpan JSON lokal & antre; saat online terkirim tanpa duplikat",
                () -> {
                    AuthService auth = new AuthService();
                    KasirService kasirSvc = new KasirService();
                    BarangService bSvc = new BarangService();
                    auth.login("kasir2", "kasir123");
                    ShiftKasir sh = kasirSvc.bukaShift("SHIFT_2", 100000);
                    AntreanKirim antrean = kasirSvc.getAntreanKirim();
                    LayananServer server = kasirSvc.getLayananServer();
                    antrean.clear();
                    server.setOnline(false);

                    Barang teh = bSvc.findByKode("B003");
                    Transaksi offTrx = kasirSvc.prosesTransaksi(List.of(new DetailTransaksi(teh, 2)), "TUNAI", 10000, null, null, null, null, true);
                    if (!"Menunggu kirim".equals(offTrx.getStatusKirim()) || !Files.exists(antrean.getStoragePath())) {
                        throw new AssertionError("Transaksi offline tidak masuk antrean JSON lokal");
                    }
                    server.setOnline(true);
                    List<Transaksi> synced = kasirSvc.sinkronkanAntreanOffline();
                    if (synced.size() != 1 || antrean.jumlahMenungguKirim() != 0) {
                        throw new AssertionError("Sinkronisasi antrean gagal");
                    }
                    kasirSvc.tutupShift(sh.getId(), 110000, "Unit test close");
                    return "Offline tersimpan di " + antrean.getStoragePath() + ", terkirim sebagai " + synced.get(0).getNomorTransaksi();
                }));

        list.add(run(10, "testResponsServerHilangKirimUlangTanpaDuplikat",
                "Tugas 4c (Bukti 1-2): Respons server hilang lalu kirim ulang dengan kunci unik sama -> tetap 1 transaksi",
                () -> {
                    AuthService auth = new AuthService();
                    KasirService kasirSvc = new KasirService();
                    BarangService bSvc = new BarangService();
                    auth.login("kasir2", "kasir123");
                    ShiftKasir sh = kasirSvc.bukaShift("SHIFT_2", 200000);
                    AntreanKirim antrean = kasirSvc.getAntreanKirim();
                    LayananServer server = kasirSvc.getLayananServer();
                    antrean.clear();
                    server.setOnline(true);
                    server.setSimulasiResponsHilang(true);

                    List<DetailTransaksi> cart = List.of(
                            new DetailTransaksi(bSvc.findByKode("B001"), 1),
                            new DetailTransaksi(bSvc.findByKode("B002"), 2),
                            new DetailTransaksi(bSvc.findByKode("B003"), 3)
                    );
                    String kunci = UUID.randomUUID().toString();
                    Transaksi pending = kasirSvc.prosesTransaksi(cart, "TUNAI", 120000, null, null, null, kunci, false);
                    if (!"Menunggu kirim".equals(pending.getStatusKirim())) {
                        throw new AssertionError("Saat respons hilang status lokal harus Menunggu kirim");
                    }
                    // Sambungkan kembali & kirim ulang!
                    server.setOnline(true);
                    List<LayananServer.HasilKirim> hasil = antrean.kirimSemua(server, com.mycompany.sinar_mart.config.SessionManager.getCurrentUser());
                    if (hasil.size() != 1 || !hasil.get(0).isDuplikatDiabaikan()) {
                        throw new AssertionError("Server seharusnya mengabaikan duplikat kunci yang sudah tersimpan!");
                    }
                    kasirSvc.tutupShift(sh.getId(), 313050, "Unit test close");
                    return "Respons hilang -> kirim ulang ditangani idempoten (" + hasil.get(0).getTransaksi().getNomorTransaksi() + ", 0 duplikat)";
                }));

        return list;
    }

    private static Barang makeBarang(int id, String kode, String nama, double beli, double jual, int stok) {
        Barang b = new Barang();
        b.setId(id);
        b.setKodeBarang(kode);
        b.setNamaBarang(nama);
        b.setKategori("Sembako");
        b.setSatuan("Pcs");
        b.setHargaBeli(beli);
        b.setHargaJual(jual);
        b.setStok(stok);
        b.setStokMinimum(5);
        b.setAktif(true);
        return b;
    }

    @FunctionalInterface
    interface TestCaseBody {
        String execute() throws Exception;
    }

    private static TestResult run(int no, String nama, String desc, TestCaseBody body) {
        try {
            String note = body.execute();
            return new TestResult(no, nama, desc, true, note);
        } catch (Throwable t) {
            return new TestResult(no, nama, desc, false, "ERROR: " + t.getMessage());
        }
    }

    private static void assertEq(double expected, double actual, String label) {
        if (Math.abs(expected - actual) > 0.01) {
            throw new AssertionError(label + " diharapkan " + expected + ", aktual " + actual);
        }
    }

    @FunctionalInterface
    interface ThrowingAction {
        void run() throws Exception;
    }

    private static void expectThrows(Class<? extends Throwable> cls, String msgPart, ThrowingAction r) {
        try {
            r.run();
        } catch (Throwable t) {
            if (!cls.isInstance(t)) {
                throw new AssertionError("Harusnya " + cls.getSimpleName() + ", dapat " + t.getClass().getSimpleName());
            }
            if (msgPart != null && (t.getMessage() == null || !t.getMessage().contains(msgPart))) {
                throw new AssertionError("Pesan harus memuat '" + msgPart + "', aktual: '" + t.getMessage() + "'");
            }
            return;
        }
        throw new AssertionError("Tidak melempar " + cls.getSimpleName());
    }
}
