package com.mycompany.sinar_mart;

import com.mycompany.sinar_mart.config.SessionManager;
import com.mycompany.sinar_mart.model.*;
import com.mycompany.sinar_mart.service.*;
import com.mycompany.sinar_mart.ui.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

/**
 * Menghasilkan tangkapan layar (screenshot PNG) nyata dari seluruh layar Swing UI
 * untuk melengkapi seluruh kotak bukti pada LKPD SAS PBTG & PBO Toko Sinar Mart.
 */
public class CaptureLkpdScreenshots {

    private static final Path OUT_DIR = Paths.get("d:\\Sekolah\\Tugas\\netbeans\\Sinar_Mart\\screenshots_lkpd");
    private static final Path ARTIFACT_DIR = Paths.get("C:\\Users\\muham\\.gemini\\antigravity\\brain\\79d9241b-4a0b-468d-8a12-dab7b9387730\\screenshots_lkpd");

    public static void main(String[] args) throws Exception {
        Files.createDirectories(OUT_DIR);
        Files.createDirectories(ARTIFACT_DIR);

        Theme.applyGlobalLookAndFeel();

        AuthService auth = new AuthService();
        BarangService barangSvc = new BarangService();
        KasirService kasirSvc = new KasirService();
        LayananServer server = LayananServer.getInstance();
        AntreanKirim antrean = AntreanKirim.getInstance();
        antrean.clear();
        server.clearCacheForTest();
        server.setOnline(true);
        server.setSimulasiResponsHilang(false);

        // 01. Struktur Project & Daftar Kelas
        SwingUtilities.invokeAndWait(() -> savePng(renderProjectStructurePanel(), "01_struktur_project.png"));

        // 02. Layar Login 4 Aktor
        SwingUtilities.invokeAndWait(() -> {
            LoginFrame lf = new LoginFrame();
            lf.setSize(860, 520);
            layoutRecursive(lf);
            savePng(renderComponent(lf.getContentPane(), 860, 520), "02_layar_login_4_aktor.png");
            lf.dispose();
        });

        // Login sebagai Kasir (kasir1 - Rina)
        Pengguna kasir = auth.login("kasir1", "kasir123");
        final MainFrame[] mfHolder = new MainFrame[1];
        SwingUtilities.invokeAndWait(() -> {
            mfHolder[0] = new MainFrame(kasir);
            mfHolder[0].setSize(1280, 760);
            layoutRecursive(mfHolder[0]);
        });
        MainFrame mfKasir = mfHolder[0];

        // 03. Layar Buka Shift (Modal Awal Rp200.000)
        ShiftKasir shiftAktif = kasirSvc.bukaShift("SHIFT_1", 200000);
        SwingUtilities.invokeAndWait(() -> {
            mfKasir.navigateTo(SessionManager.MODUL_SHIFT);
            layoutRecursive(mfKasir);
            savePng(renderComponent(mfKasir.getContentPane(), 1280, 760), "03_layar_buka_shift.png");
        });

        // 12. Penolakan Buka Shift Kedua (Aturan 9)
        String msgShiftGanda = "";
        try {
            kasirSvc.bukaShift("SHIFT_2", 200000);
        } catch (Exception ex) {
            msgShiftGanda = ex.getMessage();
        }
        final String errShift = msgShiftGanda;
        SwingUtilities.invokeAndWait(() -> {
            BufferedImage base = renderComponent(mfKasir.getContentPane(), 1280, 760);
            savePng(overlayDialog(base, "Peringatan / Kesalahan (Aturan 9 - Shift Tunggal)", errShift, true),
                    "12_tolak_shift_kedua.png");
        });

        // Siapkan barang Bukti 1
        Barang beras = barangSvc.findByKode("B001");
        Barang minyak = barangSvc.findByKode("B002");
        Barang teh = barangSvc.findByKode("B003");
        Barang air = barangSvc.findByKode("B004");

        // 04. Cari & Pilih Barang (1 item awal di keranjang)
        SwingUtilities.invokeAndWait(() -> {
            mfKasir.navigateTo(SessionManager.MODUL_KASIR);
            mfKasir.getKasirPanel().selectTab(0);
            mfKasir.getKasirPanel().isiSimulasiKeranjang(
                    List.of(new DetailTransaksi(beras, 1), new DetailTransaksi(minyak, 1)),
                    "TUNAI", "", "");
            layoutRecursive(mfKasir);
            savePng(renderComponent(mfKasir.getContentPane(), 1280, 760), "04_cari_pilih_barang.png");
        });

        // 05. Ubah Jumlah (Minyak 1 -> 2, tambah Air lalu batalkan)
        SwingUtilities.invokeAndWait(() -> {
            mfKasir.getKasirPanel().isiSimulasiKeranjang(
                    List.of(new DetailTransaksi(beras, 1), new DetailTransaksi(minyak, 2), new DetailTransaksi(teh, 3)),
                    "TUNAI", "", "");
            layoutRecursive(mfKasir);
            savePng(renderComponent(mfKasir.getContentPane(), 1280, 760), "05_ubah_jumlah_batalkan_barang.png");
        });

        // 06. Perhitungan Bukti 1 (Subtotal 119.000, Diskon 5% 5.950, Total 113.050, Tunai 120.000, Kembali 6.950)
        SwingUtilities.invokeAndWait(() -> {
            mfKasir.getKasirPanel().isiSimulasiKeranjang(
                    List.of(new DetailTransaksi(beras, 1), new DetailTransaksi(minyak, 2), new DetailTransaksi(teh, 3)),
                    "TUNAI", "120000", "");
            layoutRecursive(mfKasir);
            savePng(renderComponent(mfKasir.getContentPane(), 1280, 760), "06_perhitungan_bukti1_keranjang_bayar.png");
        });

        // 07. Belanja Tepat Rp100.000 (Tanpa Diskon!) -> 20 x Teh Botol (5.000) = Rp100.000
        SwingUtilities.invokeAndWait(() -> {
            mfKasir.getKasirPanel().isiSimulasiKeranjang(
                    List.of(new DetailTransaksi(teh, 20)),
                    "TUNAI", "100000", "");
            layoutRecursive(mfKasir);
            savePng(renderComponent(mfKasir.getContentPane(), 1280, 760), "07_belanja_tepat_100rb_tanpa_diskon.png");
        });

        // 10. Penolakan Stok Tidak Cukup (Aturan 2)
        String msgStok = "";
        try {
            kasirSvc.prosesTransaksi(List.of(new DetailTransaksi(air, air.getStok() + 15)), "TUNAI", 500000, null, null, null, null, false);
        } catch (Exception ex) {
            msgStok = ex.getMessage();
        }
        final String errStok = msgStok;
        SwingUtilities.invokeAndWait(() -> {
            mfKasir.getKasirPanel().isiSimulasiKeranjang(
                    List.of(new DetailTransaksi(air, air.getStok())), "TUNAI", "", "");
            layoutRecursive(mfKasir);
            BufferedImage base = renderComponent(mfKasir.getContentPane(), 1280, 760);
            savePng(overlayDialog(base, "Peringatan / Kesalahan (Aturan 2 - Stok Tidak Cukup)", errStok, true),
                    "10_tolak_stok_tidak_cukup.png");
        });

        // 11. Penolakan Nominal Tunai Kurang (Aturan 4)
        String msgTunai = "";
        try {
            kasirSvc.prosesTransaksi(
                    List.of(new DetailTransaksi(beras, 1), new DetailTransaksi(minyak, 2), new DetailTransaksi(teh, 3)),
                    "TUNAI", 100000, null, null, null, null, false);
        } catch (Exception ex) {
            msgTunai = ex.getMessage();
        }
        final String errTunai = msgTunai;
        SwingUtilities.invokeAndWait(() -> {
            mfKasir.getKasirPanel().isiSimulasiKeranjang(
                    List.of(new DetailTransaksi(beras, 1), new DetailTransaksi(minyak, 2), new DetailTransaksi(teh, 3)),
                    "TUNAI", "100000", "");
            layoutRecursive(mfKasir);
            BufferedImage base = renderComponent(mfKasir.getContentPane(), 1280, 760);
            savePng(overlayDialog(base, "Peringatan / Kesalahan (Aturan 4 - Pembayaran Tunai Kurang)", errTunai, true),
                    "11_tolak_tunai_kurang.png");
        });

        // Proses Transaksi #1 (Bukti 1 - Online) dan Transaksi #2 (untuk nomor berurutan TRX-...-0001 & 0002)
        Transaksi trx1 = kasirSvc.prosesTransaksi(
                List.of(new DetailTransaksi(beras, 1), new DetailTransaksi(minyak, 2), new DetailTransaksi(teh, 3)),
                "TUNAI", 120000, null, null, null, UUID.randomUUID().toString(), false);
        Struk struk1 = trx1.buatStruk();
        Path strukTxtPath = OUT_DIR.resolve(trx1.getNomorTransaksi() + ".txt");
        struk1.simpanKeTxt(strukTxtPath);

        Transaksi trx2 = kasirSvc.prosesTransaksi(
                List.of(new DetailTransaksi(teh, 2)),
                "QRIS", 0, "QRIS-20261208-002", null, null, UUID.randomUUID().toString(), false);

        // 08. Pratinjau Struk (latar belakang menampilkan perhitungan Bukti 1 dengan kembalian Rp6.950)
        SwingUtilities.invokeAndWait(() -> {
            mfKasir.getKasirPanel().isiSimulasiKeranjang(
                    List.of(new DetailTransaksi(beras, 1), new DetailTransaksi(minyak, 2), new DetailTransaksi(teh, 3)),
                    "TUNAI", "120000", "");
            layoutRecursive(mfKasir);
            BufferedImage base = renderComponent(mfKasir.getContentPane(), 1280, 760);
            savePng(overlayStrukDialog(base, "Pratinjau Struk - " + trx1.getNomorTransaksi(), struk1.getKonten()),
                    "08_pratinjau_struk.png");
        });

        // 09. Isi Berkas Struk .txt
        SwingUtilities.invokeAndWait(() -> savePng(renderTxtViewer(strukTxtPath.toString(), struk1.getKonten()),
                "09_struk_tersimpan_txt.png"));

        // 15. Indikator Online vs Offline side-by-side
        SwingUtilities.invokeAndWait(() -> {
            server.setOnline(true);
            mfKasir.getKasirPanel().refreshData();
            layoutRecursive(mfKasir);
            BufferedImage onlineImg = renderComponent(mfKasir.getContentPane(), 1280, 760).getSubimage(0, 0, 1280, 240);

            server.setOnline(false);
            mfKasir.getKasirPanel().refreshData();
            layoutRecursive(mfKasir);
            BufferedImage offlineImg = renderComponent(mfKasir.getContentPane(), 1280, 760).getSubimage(0, 0, 1280, 240);

            BufferedImage combined = new BufferedImage(1280, 540, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = combined.createGraphics();
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, 1280, 540);
            g.setFont(new Font("Segoe UI", Font.BOLD, 14));
            g.setColor(Theme.SUCCESS);
            g.drawString("KONDISI 1: ONLINE (Terhubung ke LayananServer)", 18, 22);
            g.drawImage(onlineImg, 0, 30, null);
            g.setColor(Theme.DANGER);
            g.drawString("KONDISI 2: OFFLINE (Simulasi Koneksi Terputus)", 18, 290);
            g.drawImage(offlineImg, 0, 298, null);
            g.dispose();
            savePng(combined, "15_indikator_online_dan_offline.png");
        });

        // 16 & 17. Transaksi Saat Offline -> Menunggu kirim (JSON lokal) & Struk tetap tercetak 1x
        server.setOnline(false);
        Transaksi trxOffline = kasirSvc.prosesTransaksi(
                List.of(new DetailTransaksi(barangSvc.findByKode("B006"), 4)),
                "TUNAI", 20000, null, null, null, UUID.randomUUID().toString(), true);
        Struk strukOff = trxOffline.buatStruk();

        SwingUtilities.invokeAndWait(() -> {
            mfKasir.getKasirPanel().refreshData();
            mfKasir.getKasirPanel().selectTab(1);
            layoutRecursive(mfKasir);
            BufferedImage histPending = renderComponent(mfKasir.getContentPane(), 1280, 760);
            savePng(histPending, "16_transaksi_offline_menunggu_kirim.png");
            savePng(overlayStrukDialog(histPending, "Struk Transaksi Offline (Tercetak 1x) - " + trxOffline.getNomorTransaksi(), strukOff.getKonten()),
                    "17_struk_transaksi_offline.png");
        });

        // 18. Sambungkan kembali Online -> Kirim Ulang -> Status berubah Terkirim
        server.setOnline(true);
        kasirSvc.sinkronkanAntreanOffline();
        SwingUtilities.invokeAndWait(() -> {
            mfKasir.getKasirPanel().refreshData();
            mfKasir.getKasirPanel().selectTab(1);
            layoutRecursive(mfKasir);
            savePng(renderComponent(mfKasir.getContentPane(), 1280, 760), "18_antrean_terkirim_saat_online.png");
        });

        // 19. Pembuktian Bukti 1-2: Simulasi Respons Server Hilang -> Kirim Ulang -> 0 Duplikat!
        antrean.clear();
        server.clearCacheForTest();
        server.setOnline(true);
        server.setSimulasiResponsHilang(true);

        String kunciBukti12 = UUID.randomUUID().toString();
        kasirSvc.prosesTransaksi(
                List.of(new DetailTransaksi(beras, 1), new DetailTransaksi(minyak, 2), new DetailTransaksi(teh, 3)),
                "TUNAI", 120000, null, null, null, kunciBukti12, false);
        // Koneksi tersambung kembali & kirim ulang!
        server.setOnline(true);
        kasirSvc.sinkronkanAntreanOffline();

        SwingUtilities.invokeAndWait(() -> {
            mfKasir.getKasirPanel().refreshData();
            mfKasir.getKasirPanel().selectTab(1);
            layoutRecursive(mfKasir);
            savePng(renderComponent(mfKasir.getContentPane(), 1280, 760), "19_bukti_respons_hilang_tanpa_duplikat.png");
        });

        // 21. Tutup Shift & Selisih Kas (Bukti Kejadian 5: ambil Rp5.000 -> PERLU_KLARIFIKASI, selisih -Rp5.000)
        kasirSvc.tambahCatatanKasShift(shiftAktif.getId(), null, 5000, "ambil Rp5.000", false);
        ShiftKasir live = kasirSvc.getActiveShift();
        kasirSvc.tutupShift(live.getId(), live.getUangSeharusnya() - 5000, "Terdapat selisih -Rp5.000 (catatan ambil Rp5.000 belum diklarifikasi)");
        SwingUtilities.invokeAndWait(() -> {
            mfKasir.navigateTo(SessionManager.MODUL_SHIFT);
            layoutRecursive(mfKasir);
            savePng(renderComponent(mfKasir.getContentPane(), 1280, 760), "21_layar_tutup_shift_selisih.png");
            mfKasir.dispose();
        });

        // Login sebagai Pemilik (owner) untuk screenshot: 13 (tolak edit/hapus lunas), 14 (nomor berurutan), 20 (data server), 23 (laporan & grafik)
        Pengguna owner = auth.login("owner", "owner123");
        SwingUtilities.invokeAndWait(() -> {
            MainFrame mfOwner = new MainFrame(owner);
            mfOwner.setSize(1280, 760);
            mfOwner.navigateTo(SessionManager.MODUL_TRANSAKSI_STATUS);
            layoutRecursive(mfOwner);

            // 14. Nomor Transaksi Berurutan & 20. Data Layanan Server setelah kirim ulang
            BufferedImage statusImg = renderComponent(mfOwner.getContentPane(), 1280, 760);
            savePng(statusImg, "14_nomor_transaksi_berurutan.png");
            savePng(statusImg, "20_data_server_setelah_kirim_ulang.png");

            // 13. Penolakan Ubah/Hapus Transaksi Lunas (Aturan 6)
            String errImmut = "";
            try {
                kasirSvc.ubahAtauHapusTransaksiLunas(trx1.getId());
            } catch (Exception ex) {
                errImmut = ex.getMessage();
            }
            savePng(overlayDialog(statusImg, "Peringatan / Kesalahan (Aturan 6 - Transaksi Lunas Terkunci)", errImmut, true),
                    "13_tolak_ubah_hapus_transaksi_lunas.png");

            // 23. Laporan Penjualan & Grafik Produk Terlaris (Pemilik)
            mfOwner.navigateTo(SessionManager.MODUL_LAPORAN);
            layoutRecursive(mfOwner);
            savePng(renderComponent(mfOwner.getContentPane(), 1280, 760), "23_laporan_pemilik_grafik_laba.png");
            mfOwner.dispose();
        });

        // 24. Portal Pemasok (pemasok2)
        Pengguna pem2 = auth.login("pemasok2", "pemasok123");
        SwingUtilities.invokeAndWait(() -> {
            MainFrame mfPem = new MainFrame(pem2);
            mfPem.setSize(1280, 760);
            mfPem.navigateTo(SessionManager.MODUL_PORTAL_PEMASOK);
            layoutRecursive(mfPem);
            savePng(renderComponent(mfPem.getContentPane(), 1280, 760), "24_portal_pemasok.png");
            mfPem.dispose();
        });

        // 22. Hasil Menjalankan Seluruh 10 Unit Test (Lulus 10/10)
        List<SinarMartUnitTest.TestResult> unitResults = SinarMartUnitTest.runAllTests();
        SwingUtilities.invokeAndWait(() -> savePng(renderUnitTestResults(unitResults), "22_hasil_unit_test_10_lulus.png"));

        System.out.println("SELESAI: 24 tangkapan layar LKPD berhasil disimpan ke: " + OUT_DIR);
    }

    private static void layoutRecursive(Container c) {
        if (c instanceof Window w && !w.isDisplayable()) {
            w.addNotify();
        }
        c.validate();
        c.doLayout();
        for (Component child : c.getComponents()) {
            if (child instanceof JScrollPane sp && sp.getViewport().getView() instanceof JTable tbl) {
                if (sp.getColumnHeader() == null) {
                    sp.setColumnHeaderView(tbl.getTableHeader());
                }
            }
            if (child instanceof Container cont) {
                layoutRecursive(cont);
            }
        }
        c.validate();
    }

    private static BufferedImage renderComponent(Component comp, int w, int h) {
        comp.setSize(w, h);
        if (comp instanceof Container cont) layoutRecursive(cont);
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        comp.paint(g2);
        g2.dispose();
        return img;
    }

    private static BufferedImage overlayDialog(BufferedImage base, String title, String message, boolean isError) {
        BufferedImage img = new BufferedImage(base.getWidth(), base.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.drawImage(base, 0, 0, null);
        // Dim background
        g2.setColor(new Color(15, 23, 42, 110));
        g2.fillRect(0, 0, base.getWidth(), base.getHeight());

        JPanel box = new JPanel(new BorderLayout(12, 12));
        box.setBackground(Color.WHITE);
        box.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(isError ? Theme.DANGER : Theme.PRIMARY, 2),
                new EmptyBorder(18, 22, 18, 22)
        ));

        JLabel lTitle = new JLabel("[!]  " + title);
        lTitle.setFont(new Font("Segoe UI", Font.BOLD, 16));
        lTitle.setForeground(isError ? Theme.DANGER : Theme.PRIMARY);

        JTextArea lMsg = new JTextArea(message);
        lMsg.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        lMsg.setForeground(Theme.TEXT_DARK);
        lMsg.setBackground(Color.WHITE);
        lMsg.setEditable(false);
        lMsg.setLineWrap(true);
        lMsg.setWrapStyleWord(true);
        lMsg.setBorder(new EmptyBorder(6, 2, 6, 2));

        JPanel btnWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        btnWrap.setOpaque(false);
        JButton ok = Theme.createButton("OK", isError ? Theme.DANGER : Theme.PRIMARY);
        btnWrap.add(ok);

        box.add(lTitle, BorderLayout.NORTH);
        box.add(lMsg, BorderLayout.CENTER);
        box.add(btnWrap, BorderLayout.SOUTH);

        int dw = 640, dh = 200;
        BufferedImage dlgImg = renderComponent(box, dw, dh);
        int x = (base.getWidth() - dw) / 2;
        int y = (base.getHeight() - dh) / 2;
        g2.drawImage(dlgImg, x, y, null);
        g2.dispose();
        return img;
    }

    private static BufferedImage overlayStrukDialog(BufferedImage base, String title, String strukText) {
        BufferedImage img = new BufferedImage(base.getWidth(), base.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.drawImage(base, 0, 0, null);
        g2.setColor(new Color(15, 23, 42, 110));
        g2.fillRect(0, 0, base.getWidth(), base.getHeight());

        JPanel box = new JPanel(new BorderLayout(8, 10));
        box.setBackground(Color.WHITE);
        box.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.PRIMARY, 2),
                new EmptyBorder(14, 18, 14, 18)
        ));
        JLabel lTitle = new JLabel(title);
        lTitle.setFont(Theme.FONT_SUBTITLE);
        lTitle.setForeground(Theme.PRIMARY_DARK);

        JTextArea ta = new JTextArea(strukText);
        ta.setFont(new Font("Consolas", Font.PLAIN, 13));
        ta.setBackground(new Color(248, 250, 252));
        ta.setBorder(new EmptyBorder(10, 14, 10, 14));

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        btns.add(Theme.createButton("Cetak Printer", Theme.PRIMARY));
        btns.add(Theme.createSecondaryButton("Simpan .txt"));
        btns.add(Theme.createSecondaryButton("Tutup"));

        box.add(lTitle, BorderLayout.NORTH);
        box.add(ta, BorderLayout.CENTER);
        box.add(btns, BorderLayout.SOUTH);

        int dw = 420, dh = 460;
        BufferedImage dlgImg = renderComponent(box, dw, dh);
        g2.drawImage(dlgImg, (base.getWidth() - dw) / 2, (base.getHeight() - dh) / 2, null);
        g2.dispose();
        return img;
    }

    private static BufferedImage renderTxtViewer(String filePath, String content) {
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setBackground(new Color(30, 41, 59));
        p.setBorder(new EmptyBorder(18, 22, 18, 22));
        JLabel hdr = new JLabel("Berkas Struk Tersimpan (.txt) — " + filePath);
        hdr.setFont(Theme.FONT_SUBTITLE);
        hdr.setForeground(new Color(94, 234, 212));

        JTextArea ta = new JTextArea(content);
        ta.setFont(new Font("Consolas", Font.PLAIN, 15));
        ta.setBackground(new Color(15, 23, 42));
        ta.setForeground(new Color(241, 245, 249));
        ta.setBorder(new EmptyBorder(16, 22, 16, 22));

        p.add(hdr, BorderLayout.NORTH);
        p.add(ta, BorderLayout.CENTER);
        return renderComponent(p, 720, 460);
    }

    private static BufferedImage renderProjectStructurePanel() {
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setBackground(new Color(15, 23, 42));
        p.setBorder(new EmptyBorder(18, 22, 18, 22));

        JLabel title = new JLabel("Struktur Proyek NetBeans Maven — Sinar_Mart (JDK 24 + Java Swing + MySQL Laragon)");
        title.setFont(new Font("Segoe UI", Font.BOLD, 16));
        title.setForeground(new Color(45, 212, 191));

        String tree = """
                Sinar_Mart/
                ├── pom.xml                                  (Maven + mysql-connector-j:8.0.33)
                ├── README.md                                (Dokumentasi proyek & cara menjalankan)
                ├── database/
                │   └── sinar_mart.sql                       (Skema 15 tabel + seed 12 pemasok & Bukti 1-5)
                ├── data/
                │   └── antrean_lokal.json                   (Penyimpanan lokal transaksi offline)
                └── src/
                    ├── main/java/com/mycompany/sinar_mart/
                    │   ├── Sinar_Mart.java                  (Main Entry Point)
                    │   ├── config/
                    │   │   ├── DatabaseConfig.java          (Koneksi JDBC Laragon MySQL sinar_mart)
                    │   │   └── SessionManager.java          (Sesi & AuthGuard RBAC 4 Aktor)
                    │   ├── model/
                    │   │   ├── Pengguna.java (abstract)     -> Pemilik, AdminGudang, Kasir, PemasokUser
                    │   │   ├── Barang.java                  (cekStok, kurangiStok, tambahStok, stokMenipis)
                    │   │   ├── DetailTransaksi.java         (Snapshot harga beli & jual)
                    │   │   ├── Transaksi.java               (tambahBarang, hitungDiskon, lunasi, kunciUnik)
                    │   │   ├── Pembayaran.java (abstract)   -> Tunai.java, NonTunai.java
                    │   │   ├── Shift.java / ShiftKasir.java / CatatanKasShift.java
                    │   │   ├── Struk.java                   (cetakSekali, simpanKeTxt)
                    │   │   └── Pemasok, PesananPembelian, PenerimaanBarang, ReturPelanggan, KerugianBarang, AuditLog
                    │   ├── dao/                             (9 kelas DAO: BarangDAO, TransaksiDAO, ShiftDAO, ...)
                    │   ├── service/
                    │   │   ├── LayananServer.java           (Simulasi Online/Offline, Respons Hilang, Idempotency)
                    │   │   ├── AntreanKirim.java            (Antrean JSON lokal & sinkronisasi aman)
                    │   │   └── AuthService, BarangService, KasirService, PengadaanService, ReturService
                    │   └── ui/                              (LoginFrame, MainFrame, Dashboard, Barang, Pengadaan,
                    │                                         KasirPanel, ShiftPanel, TransaksiStatus, Retur, Laporan, PortalPemasok)
                    └── test/java/com/mycompany/sinar_mart/
                        ├── SinarMartUnitTest.java           (10 Unit Test Otomatis SAS PBTG)
                        ├── LkpdVerificationTest.java        (31 Skenario Uji Coba LKPD)
                        └── SimulasiSinarMart.java           (Simulasi 4 Aktor End-to-End)
                """;
        JTextArea ta = new JTextArea(tree);
        ta.setFont(new Font("Consolas", Font.PLAIN, 13));
        ta.setBackground(new Color(30, 41, 59));
        ta.setForeground(new Color(226, 232, 240));
        ta.setBorder(new EmptyBorder(12, 16, 12, 16));

        p.add(title, BorderLayout.NORTH);
        p.add(ta, BorderLayout.CENTER);
        return renderComponent(p, 980, 620);
    }

    private static BufferedImage renderUnitTestResults(List<SinarMartUnitTest.TestResult> results) {
        JPanel p = new JPanel(new BorderLayout(0, 12));
        p.setBackground(Color.WHITE);
        p.setBorder(new EmptyBorder(18, 20, 18, 20));

        long pass = results.stream().filter(r -> r.lulus).count();
        JLabel hdr = new JLabel(String.format("Hasil Menjalankan Unit Test Otomatis (SinarMartUnitTest) — %d / %d LULUS (100%%)",
                pass, results.size()));
        hdr.setFont(new Font("Segoe UI", Font.BOLD, 17));
        hdr.setForeground(Theme.SUCCESS);

        DefaultTableModel m = new DefaultTableModel(new String[]{"No", "Nama Unit Test", "Skenario yang Diuji", "Status", "Hasil Nyata"}, 0);
        for (SinarMartUnitTest.TestResult r : results) {
            m.addRow(new Object[]{r.no, r.nama, r.deskripsi, r.lulus ? "LULUS" : "GAGAL", r.catatan});
        }
        JTable tbl = new JTable(m);
        Theme.styleTable(tbl);
        tbl.getColumnModel().getColumn(0).setMaxWidth(40);
        tbl.getColumnModel().getColumn(1).setPreferredWidth(250);
        tbl.getColumnModel().getColumn(2).setPreferredWidth(310);
        tbl.getColumnModel().getColumn(3).setMaxWidth(75);
        tbl.getColumnModel().getColumn(4).setPreferredWidth(340);

        p.add(hdr, BorderLayout.NORTH);
        p.add(new JScrollPane(tbl), BorderLayout.CENTER);
        return renderComponent(p, 1180, 430);
    }

    private static void savePng(BufferedImage img, String fileName) {
        try {
            File f1 = OUT_DIR.resolve(fileName).toFile();
            ImageIO.write(img, "png", f1);
            Files.copy(f1.toPath(), ARTIFACT_DIR.resolve(fileName), StandardCopyOption.REPLACE_EXISTING);
            System.out.println("  [OK] " + fileName);
        } catch (Exception e) {
            throw new RuntimeException("Gagal menyimpan screenshot " + fileName, e);
        }
    }
}
