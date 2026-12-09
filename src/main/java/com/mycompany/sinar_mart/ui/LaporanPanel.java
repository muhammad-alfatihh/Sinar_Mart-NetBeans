package com.mycompany.sinar_mart.ui;

import com.mycompany.sinar_mart.dao.AuditLogDAO;
import com.mycompany.sinar_mart.dao.LaporanDAO;
import com.mycompany.sinar_mart.model.AuditLog;
import com.mycompany.sinar_mart.model.Barang;
import com.mycompany.sinar_mart.service.BarangService;
import com.mycompany.sinar_mart.service.KasirService;
import java.awt.*;
import java.awt.print.PrinterException;
import java.io.FileWriter;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

/**
 * Panel P6: Laporan Penjualan Berkala (Harian/Mingguan/Bulanan + Grafik),
 * Laporan Laba Kotor per Barang, Analisis Stok Menipis, & Jejak Perubahan (Skenario 27 & 28).
 * Eksklusif hanya untuk Pemilik (Owner).
 */
public class LaporanPanel extends JPanel {

    private final LaporanDAO laporanDAO = new LaporanDAO();
    private final BarangService barangService = new BarangService();
    private final AuditLogDAO auditLogDAO = new AuditLogDAO();
    private final DateTimeFormatter dtFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    private final JComboBox<String> cmbPeriode = new JComboBox<>(new String[]{
            "Bulanan (Bulan Ini)", "Mingguan (7 Hari Terakhir)", "Harian (Hari Ini)", "Semua Data (Desember 2026)"
    });
    private final JTextField txtDari = new JTextField(8);
    private final JTextField txtSampai = new JTextField(8);

    // Tab 1: Penjualan & Barang Terlaris + Chart
    private final JPanel kpiSalesPanel = new JPanel(new GridLayout(1, 4, 10, 10));
    private final DefaultTableModel terlarisModel;
    private final JTable tblTerlaris;
    private final BarChartPanel chartPanel = new BarChartPanel();

    // Tab 2: Laba Kotor per Barang
    private final DefaultTableModel labaModel;
    private final JTable tblLaba;
    private final JLabel lblRingkasanLaba = new JLabel();

    // Tab 3: Stok Menipis
    private final DefaultTableModel stokMinModel;
    private final JTable tblStokMin;

    // Tab 4: Jejak Perubahan (Audit Log)
    private final DefaultTableModel auditModel;
    private final JTabbedPane tabs = new JTabbedPane();

    public LaporanPanel() {
        setLayout(new BorderLayout(0, 12));
        setBackground(Theme.BG_LIGHT);
        setBorder(new EmptyBorder(18, 20, 18, 20));

        JPanel top = new JPanel(new BorderLayout(0, 8));
        top.setOpaque(false);
        top.add(Theme.createPageHeader("P6. Laporan Penjualan, Laba Kotor, Stok & Jejak Perubahan (Eksklusif Pemilik)",
                "Filter periode harian/mingguan/bulanan, grafik barang terlaris, laba kotor (harga jual - harga beli), dan audit trail."),
                BorderLayout.NORTH);

        JPanel filterBar = Theme.createCardPanel();
        filterBar.setLayout(new FlowLayout(FlowLayout.LEFT, 8, 2));
        filterBar.add(new JLabel("Periode:"));
        filterBar.add(cmbPeriode);
        filterBar.add(new JLabel("Dari:"));
        filterBar.add(txtDari);
        filterBar.add(new JLabel("s/d:"));
        filterBar.add(txtSampai);
        JButton btnTampilkan = Theme.createButton("Tampilkan", Theme.PRIMARY);
        JButton btnExportCsv = Theme.createSecondaryButton("Ekspor CSV");
        JButton btnPrint = Theme.createSecondaryButton("Cetak");
        filterBar.add(btnTampilkan);
        filterBar.add(btnExportCsv);
        filterBar.add(btnPrint);

        cmbPeriode.addActionListener(e -> applyPresetDates());
        btnTampilkan.addActionListener(e -> refreshData());

        top.add(filterBar, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);

        // === TAB 1: PENJUALAN & BARANG TERLARIS ===
        JPanel tab1 = new JPanel(new BorderLayout(0, 10));
        tab1.setBackground(Theme.BG_LIGHT);
        tab1.setBorder(new EmptyBorder(10, 4, 4, 4));
        kpiSalesPanel.setOpaque(false);

        terlarisModel = new DefaultTableModel(new String[]{"Kode", "Nama Barang", "Qty Terjual", "Total Penjualan"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tblTerlaris = new JTable(terlarisModel);
        Theme.styleTable(tblTerlaris);

        JPanel tblCard1 = Theme.createCardPanel();
        tblCard1.setLayout(new BorderLayout(0, 6));
        JLabel lTer = new JLabel("Rekap Produk Terlaris");
        lTer.setFont(Theme.FONT_SUBTITLE);
        tblCard1.add(lTer, BorderLayout.NORTH);
        tblCard1.add(new JScrollPane(tblTerlaris), BorderLayout.CENTER);

        JPanel chartCard = Theme.createCardPanel();
        chartCard.setLayout(new BorderLayout(0, 6));
        JLabel lChart = new JLabel("Grafik Produk Terlaris (Qty Terjual)");
        lChart.setFont(Theme.FONT_SUBTITLE);
        chartCard.add(lChart, BorderLayout.NORTH);
        chartCard.add(chartPanel, BorderLayout.CENTER);

        JSplitPane split1 = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, tblCard1, chartCard);
        split1.setResizeWeight(0.52);
        split1.setBorder(null);

        tab1.add(kpiSalesPanel, BorderLayout.NORTH);
        tab1.add(split1, BorderLayout.CENTER);

        // === TAB 2: LABA KOTOR PER BARANG ===
        JPanel tab2 = Theme.createCardPanel();
        tab2.setLayout(new BorderLayout(0, 10));
        labaModel = new DefaultTableModel(new String[]{
                "Kode", "Nama Barang", "Qty Terjual", "Harga Beli", "Harga Jual", "Total Penjualan", "Total HPP", "Laba Kotor", "Margin (%)"
        }, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tblLaba = new JTable(labaModel);
        Theme.styleTable(tblLaba);
        lblRingkasanLaba.setFont(Theme.FONT_SUBTITLE);
        lblRingkasanLaba.setForeground(Theme.PRIMARY_DARK);
        tab2.add(lblRingkasanLaba, BorderLayout.NORTH);
        tab2.add(new JScrollPane(tblLaba), BorderLayout.CENTER);

        // === TAB 3: ANALISIS STOK MENIPIS ===
        JPanel tab3 = Theme.createCardPanel();
        tab3.setLayout(new BorderLayout(0, 10));
        stokMinModel = new DefaultTableModel(new String[]{
                "Barcode", "Nama Barang", "Kategori", "Stok Saat Ini", "Stok Minimum", "Kekurangan", "Rekomendasi Restok"
        }, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tblStokMin = new JTable(stokMinModel);
        Theme.styleTable(tblStokMin);
        tab3.add(new JLabel("Daftar Analisis Barang dengan Stok <= Batas Minimum (Aturan 8)"), BorderLayout.NORTH);
        tab3.add(new JScrollPane(tblStokMin), BorderLayout.CENTER);

        // === TAB 4: JEJAK PERUBAHAN (AUDIT LOG) ===
        JPanel tab4 = Theme.createCardPanel();
        tab4.setLayout(new BorderLayout(0, 10));
        auditModel = new DefaultTableModel(new String[]{"Waktu", "Username", "Role", "Aksi", "Entitas", "Ref ID", "Detail Perubahan"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable tblAudit = new JTable(auditModel);
        Theme.styleTable(tblAudit);
        tab4.add(new JLabel("Jejak Perubahan Sistem (Perubahan Harga, Pelunasan Utang, Penandaan Duplikat, Retur, Verifikasi, Tutup Shift)"), BorderLayout.NORTH);
        tab4.add(new JScrollPane(tblAudit), BorderLayout.CENTER);

        tabs.addTab("1. Laporan Penjualan & Grafik", tab1);
        tabs.addTab("2. Laporan Laba Kotor per Barang", tab2);
        tabs.addTab("3. Analisis Stok Menipis", tab3);
        tabs.addTab("4. Jejak Perubahan (Audit Log)", tab4);
        add(tabs, BorderLayout.CENTER);

        btnExportCsv.addActionListener(e -> exportActiveTabCsv(tabs.getSelectedIndex()));
        btnPrint.addActionListener(e -> printActiveTable(tabs.getSelectedIndex()));

        applyPresetDates();
    }

    private void applyPresetDates() {
        LocalDate now = LocalDate.now();
        int idx = cmbPeriode.getSelectedIndex();
        switch (idx) {
            case 0 -> { // Bulanan
                txtDari.setText(now.withDayOfMonth(1).toString());
                txtSampai.setText(now.toString());
            }
            case 1 -> { // Mingguan
                txtDari.setText(now.minusDays(6).toString());
                txtSampai.setText(now.toString());
            }
            case 2 -> { // Harian
                txtDari.setText(now.toString());
                txtSampai.setText(now.toString());
            }
            default -> { // Semua Desember 2026
                txtDari.setText("2026-12-01");
                txtSampai.setText("2026-12-31");
            }
        }
    }

    public void refreshData() {
        try {
            LocalDate dari = LocalDate.parse(txtDari.getText().trim());
            LocalDate sampai = LocalDate.parse(txtSampai.getText().trim());

            // 1. Ringkasan Penjualan + Persentase Komposisi Metode Bayar (Skenario 27)
            Map<String, Object> sum = laporanDAO.getRingkasanPenjualan(dari, sampai);
            double omzet = (Double) sum.get("total_omzet");
            double tunai = (Double) sum.get("total_tunai");
            double qris = (Double) sum.get("total_qris");
            double transfer = (Double) sum.get("total_transfer");
            double pTunai = omzet > 0 ? (tunai / omzet) * 100.0 : 0.0;
            double pQris = omzet > 0 ? (qris / omzet) * 100.0 : 0.0;
            double pTransfer = omzet > 0 ? (transfer / omzet) * 100.0 : 0.0;

            kpiSalesPanel.removeAll();
            kpiSalesPanel.add(Theme.createKpiCard("Total Omzet",
                    KasirService.formatRupiah(omzet),
                    sum.get("jumlah_transaksi") + " transaksi valid (100%)", Theme.PRIMARY));
            kpiSalesPanel.add(Theme.createKpiCard("Pembayaran Tunai",
                    KasirService.formatRupiah(tunai),
                    String.format("Komposisi: %.1f%% dari omzet", pTunai), Theme.SUCCESS));
            kpiSalesPanel.add(Theme.createKpiCard("Pembayaran QRIS",
                    KasirService.formatRupiah(qris),
                    String.format("Komposisi: %.1f%% dari omzet", pQris), Theme.INFO));
            kpiSalesPanel.add(Theme.createKpiCard("Transfer Bank",
                    KasirService.formatRupiah(transfer),
                    String.format("Komposisi: %.1f%% dari omzet", pTransfer), Theme.WARNING));
            kpiSalesPanel.revalidate();
            kpiSalesPanel.repaint();

            // Barang Terlaris + Chart
            terlarisModel.setRowCount(0);
            List<Object[]> terlaris = laporanDAO.getBarangTerlaris(dari, sampai);
            List<String> labels = new ArrayList<>();
            List<Integer> values = new ArrayList<>();
            for (Object[] r : terlaris) {
                terlarisModel.addRow(new Object[]{r[0], r[1], r[2], KasirService.formatRupiah((Double) r[3])});
                if (labels.size() < 8) {
                    labels.add(String.valueOf(r[1]));
                    values.add((Integer) r[2]);
                }
            }
            chartPanel.setData(labels, values);

            // 2. Laba Kotor per Barang
            labaModel.setRowCount(0);
            double totalJual = 0, totalHpp = 0, totalLaba = 0;
            for (Object[] r : laporanDAO.getLabaKotorPerBarang(dari, sampai)) {
                totalJual += (Double) r[5];
                totalHpp += (Double) r[6];
                totalLaba += (Double) r[7];
                labaModel.addRow(new Object[]{
                        r[0], r[1], r[2],
                        KasirService.formatRupiah((Double) r[3]),
                        KasirService.formatRupiah((Double) r[4]),
                        KasirService.formatRupiah((Double) r[5]),
                        KasirService.formatRupiah((Double) r[6]),
                        KasirService.formatRupiah((Double) r[7]),
                        String.format("%.1f%%", (Double) r[8])
                });
            }
            double rugi = laporanDAO.getTotalKerugianBarang(dari, sampai);
            lblRingkasanLaba.setText(String.format(
                    "Total Penjualan: %s  |  Total HPP: %s  |  Laba Kotor: %s  |  Kerugian Retur Rusak: %s  |  Laba Bersih Estimasi: %s",
                    KasirService.formatRupiah(totalJual),
                    KasirService.formatRupiah(totalHpp),
                    KasirService.formatRupiah(totalLaba),
                    KasirService.formatRupiah(rugi),
                    KasirService.formatRupiah(totalLaba - rugi)));

            // 3. Stok Menipis
            stokMinModel.setRowCount(0);
            for (Barang b : barangService.getStokMenipis()) {
                int kurang = Math.max(0, b.getStokMinimum() - b.getStok());
                int rekom = Math.max(b.getStokMinimum() * 2 - b.getStok(), 10);
                stokMinModel.addRow(new Object[]{
                        b.getKodeBarang(), b.getNamaBarang(), b.getKategori(),
                        b.getStok(), b.getStokMinimum(), kurang, rekom + " " + b.getSatuan()
                });
            }

            // 4. Audit Log
            auditModel.setRowCount(0);
            for (AuditLog a : auditLogDAO.findRecent(150)) {
                auditModel.addRow(new Object[]{
                        a.getWaktu() != null ? a.getWaktu().format(dtFmt) : "-",
                        a.getUsername(), a.getRole(), a.getAksi(), a.getEntitas(), a.getEntitasId(), a.getDetail()
                });
            }
        } catch (Exception ex) {
            Theme.showError(this, "Gagal memuat laporan: " + ex.getMessage());
        }
    }

    public void selectTab(int index) {
        if (index >= 0 && index < tabs.getTabCount()) {
            tabs.setSelectedIndex(index);
        }
    }

    private void exportActiveTabCsv(int tabIndex) {
        DefaultTableModel m = switch (tabIndex) {
            case 0 -> terlarisModel;
            case 1 -> labaModel;
            case 2 -> stokMinModel;
            default -> auditModel;
        };
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new java.io.File("laporan_sinar_mart_tab" + (tabIndex + 1) + ".csv"));
        if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try (FileWriter fw = new FileWriter(fc.getSelectedFile())) {
                for (int c = 0; c < m.getColumnCount(); c++) {
                    if (c > 0) fw.write(",");
                    fw.write("\"" + m.getColumnName(c) + "\"");
                }
                fw.write("\n");
                for (int r = 0; r < m.getRowCount(); r++) {
                    for (int c = 0; c < m.getColumnCount(); c++) {
                        if (c > 0) fw.write(",");
                        String val = String.valueOf(m.getValueAt(r, c)).replace("\"", "\"\"");
                        fw.write("\"" + val + "\"");
                    }
                    fw.write("\n");
                }
                Theme.showInfo(this, "Laporan berhasil diekspor ke:\n" + fc.getSelectedFile().getAbsolutePath());
            } catch (Exception ex) {
                Theme.showError(this, "Gagal ekspor CSV: " + ex.getMessage());
            }
        }
    }

    private void printActiveTable(int tabIndex) {
        JTable target = switch (tabIndex) {
            case 0 -> tblTerlaris;
            case 1 -> tblLaba;
            default -> tblStokMin;
        };
        try {
            target.print();
        } catch (PrinterException ex) {
            Theme.showError(this, "Gagal mencetak tabel: " + ex.getMessage());
        }
    }

    /**
     * Grafik Batang Ringan menggunakan Graphics2D murni (tanpa library eksternal).
     */
    private static class BarChartPanel extends JPanel {
        private List<String> labels = new ArrayList<>();
        private List<Integer> values = new ArrayList<>();

        BarChartPanel() {
            setBackground(Color.WHITE);
            setPreferredSize(new Dimension(350, 260));
        }

        void setData(List<String> labels, List<Integer> values) {
            this.labels = labels;
            this.values = values;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            if (values.isEmpty()) {
                g2.setColor(Theme.TEXT_MUTED);
                g2.drawString("Belum ada data penjualan pada periode ini.", 20, 40);
                return;
            }
            int max = 1;
            for (int v : values) if (v > max) max = v;

            int padLeft = 135, padRight = 40, padTop = 16, padBottom = 16;
            int w = getWidth() - padLeft - padRight;
            int h = getHeight() - padTop - padBottom;
            int barH = Math.max(16, Math.min(30, h / Math.max(values.size(), 1) - 8));

            for (int i = 0; i < values.size(); i++) {
                int y = padTop + i * (barH + 10);
                int barW = (int) ((values.get(i) * 1.0 / max) * Math.max(w, 50));

                g2.setColor(Theme.TEXT_DARK);
                g2.setFont(Theme.FONT_SMALL);
                String lbl = labels.get(i);
                if (lbl.length() > 18) lbl = lbl.substring(0, 17) + "…";
                g2.drawString(lbl, 8, y + barH - 6);

                g2.setColor(Theme.PRIMARY);
                g2.fillRoundRect(padLeft, y, Math.max(barW, 4), barH, 6, 6);

                g2.setColor(Theme.TEXT_DARK);
                g2.setFont(Theme.FONT_BOLD);
                g2.drawString(String.valueOf(values.get(i)), padLeft + barW + 6, y + barH - 6);
            }
        }
    }
}
