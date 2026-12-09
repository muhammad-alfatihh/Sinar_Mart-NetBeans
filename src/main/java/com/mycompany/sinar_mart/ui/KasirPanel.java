package com.mycompany.sinar_mart.ui;

import com.mycompany.sinar_mart.config.SessionManager;
import com.mycompany.sinar_mart.model.*;
import com.mycompany.sinar_mart.service.AntreanKirim;
import com.mycompany.sinar_mart.service.BarangService;
import com.mycompany.sinar_mart.service.KasirService;
import com.mycompany.sinar_mart.service.LayananServer;
import java.awt.*;
import java.awt.print.PrinterException;
import java.io.FileWriter;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

/**
 * Panel P3 & P4: Transaksi Penjualan Kasir (POS), Indikator Online/Offline,
 * Simulasi Putus Koneksi & Respons Hilang, Riwayat Lokal (Menunggu kirim / Terkirim), dan Cetak Struk.
 */
public class KasirPanel extends JPanel {

    private final BarangService barangService = new BarangService();
    private final KasirService kasirService = new KasirService();
    private final DateTimeFormatter dtFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    private final List<DetailTransaksi> keranjang = new ArrayList<>();
    private final DefaultTableModel cartModel;
    private final JTable tblCart;

    private final JLabel lblShiftBanner = new JLabel();
    private final JLabel lblStatusKoneksi = new JLabel();
    private final JButton btnToggleKoneksi = Theme.createButton("Putus Koneksi (Simulasi Offline)", Theme.DANGER);
    private final JCheckBox chkResponsHilang = new JCheckBox("Simulasi Respons Server Hilang");
    private final JButton btnSinkron = Theme.createButton("Kirim Ulang Antrean (0)", Theme.WARNING);

    private final JTextField txtBarcode = new JTextField(16);
    private final JComboBox<Barang> cmbCariBarang = new JComboBox<>();
    private final JSpinner spnQty = new JSpinner(new SpinnerNumberModel(1, 1, 999, 1));

    private final JLabel lblSubtotal = new JLabel("Rp0");
    private final JLabel lblDiskon = new JLabel("Rp0 (0%)");
    private final JLabel lblTotal = new JLabel("Rp0");
    private final JLabel lblKembalian = new JLabel("Rp0");

    private final JComboBox<String> cmbMetode = new JComboBox<>(new String[]{"TUNAI", "QRIS", "TRANSFER"});
    private final JTextField txtUangDiterima = new JTextField(14);
    private final JTextField txtNoRef = new JTextField(14);
    private final JCheckBox chkBuktiNonTunaiLunas = new JCheckBox("Bukti Bayar Diterima (LUNAS)");
    private final JTextField txtDiskonManual = new JTextField("0", 5);
    private final JTextField txtAlasanDiskon = new JTextField(14);

    // Tab 2: Riwayat Lokal & Log Sinkronisasi Server
    private final DefaultTableModel riwayatLokalModel;
    private final JTable tblRiwayatLokal;
    private final JTextArea txtLogSinkron = new JTextArea(6, 40);
    private final JTabbedPane tabs = new JTabbedPane();

    private final Runnable onShiftChanged;

    public KasirPanel(Runnable onShiftChanged) {
        this.onShiftChanged = onShiftChanged;
        setLayout(new BorderLayout(0, 10));
        setBackground(Theme.BG_LIGHT);
        setBorder(new EmptyBorder(14, 18, 14, 18));

        // === HEADER + INDIKATOR ONLINE/OFFLINE ===
        JPanel top = new JPanel(new BorderLayout(0, 6));
        top.setOpaque(false);
        top.add(Theme.createPageHeader("P3 & P4. Transaksi Penjualan Kasir (POS)",
                "Scan barcode/cari barang, diskon otomatis 5% (> Rp100.000), pembayaran Tunai/QRIS/Transfer, mode Offline & kirim ulang aman."), BorderLayout.NORTH);

        JPanel netBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        netBar.setBackground(Color.WHITE);
        netBar.setBorder(BorderFactory.createLineBorder(Theme.BORDER_COLOR, 1));
        lblStatusKoneksi.setOpaque(true);
        lblStatusKoneksi.setFont(Theme.FONT_BOLD);
        lblStatusKoneksi.setBorder(new EmptyBorder(6, 12, 6, 12));
        btnToggleKoneksi.addActionListener(e -> toggleKoneksi());
        chkResponsHilang.setOpaque(false);
        chkResponsHilang.addActionListener(e -> kasirService.getLayananServer().setSimulasiResponsHilang(chkResponsHilang.isSelected()));
        btnSinkron.addActionListener(e -> sinkronkanAntrean());
        netBar.add(lblStatusKoneksi);
        netBar.add(btnToggleKoneksi);
        netBar.add(chkResponsHilang);
        netBar.add(btnSinkron);
        top.add(netBar, BorderLayout.CENTER);

        lblShiftBanner.setOpaque(true);
        lblShiftBanner.setBorder(new EmptyBorder(7, 12, 7, 12));
        lblShiftBanner.setFont(Theme.FONT_BOLD);
        top.add(lblShiftBanner, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);

        // === TAB 1: TRANSAKSI POS ===
        JPanel leftCard = Theme.createCardPanel();
        leftCard.setLayout(new BorderLayout(0, 10));

        JPanel scanPanel = new JPanel(new GridBagLayout());
        scanPanel.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(3, 4, 3, 4);
        g.fill = GridBagConstraints.HORIZONTAL;

        g.gridx = 0; g.gridy = 0; scanPanel.add(new JLabel("Barcode / Cari Nama:"), g);
        g.gridx = 1; g.weightx = 0.4; scanPanel.add(txtBarcode, g);
        JButton btnScan = Theme.createButton("Cari / Tambah", Theme.PRIMARY);
        btnScan.addActionListener(e -> tambahDariBarcode());
        txtBarcode.addActionListener(e -> tambahDariBarcode());
        g.gridx = 2; g.weightx = 0; scanPanel.add(btnScan, g);

        g.gridx = 0; g.gridy = 1; scanPanel.add(new JLabel("Cari / Pilih Barang:"), g);
        g.gridx = 1; g.weightx = 0.5; scanPanel.add(cmbCariBarang, g);
        JPanel qtyWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        qtyWrap.setOpaque(false);
        qtyWrap.add(new JLabel("Qty:"));
        qtyWrap.add(spnQty);
        JButton btnTambahPilih = Theme.createButton("+ Masuk Keranjang", Theme.INFO);
        btnTambahPilih.addActionListener(e -> tambahDariCombo());
        qtyWrap.add(btnTambahPilih);
        g.gridx = 2; g.weightx = 0; scanPanel.add(qtyWrap, g);

        cartModel = new DefaultTableModel(new String[]{"Barcode", "Nama Barang", "Harga Jual", "Qty", "Subtotal"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tblCart = new JTable(cartModel);
        Theme.styleTable(tblCart);

        JPanel cartActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        cartActions.setOpaque(false);
        JButton btnPlus = Theme.createSecondaryButton("+ Qty");
        JButton btnMinus = Theme.createSecondaryButton("- Qty");
        JButton btnEditQty = Theme.createSecondaryButton("Ubah Qty");
        JButton btnHapusItem = Theme.createButton("Batalkan Item", Theme.DANGER);
        JButton btnKosong = Theme.createSecondaryButton("Kosongkan Keranjang");
        btnPlus.addActionListener(e -> ubahQtyTerpilih(1));
        btnMinus.addActionListener(e -> ubahQtyTerpilih(-1));
        btnEditQty.addActionListener(e -> inputQtyManual());
        btnHapusItem.addActionListener(e -> hapusItemTerpilih());
        btnKosong.addActionListener(e -> { keranjang.clear(); rebuildCartTable(); });
        cartActions.add(btnPlus);
        cartActions.add(btnMinus);
        cartActions.add(btnEditQty);
        cartActions.add(btnHapusItem);
        cartActions.add(btnKosong);

        leftCard.add(scanPanel, BorderLayout.NORTH);
        leftCard.add(new JScrollPane(tblCart), BorderLayout.CENTER);
        leftCard.add(cartActions, BorderLayout.SOUTH);

        // Panel Kanan: Ringkasan & Pembayaran
        JPanel rightCard = Theme.createCardPanel();
        rightCard.setLayout(new BorderLayout(0, 10));
        rightCard.setPreferredSize(new Dimension(360, 0));

        JPanel summary = new JPanel(new GridLayout(4, 2, 6, 8));
        summary.setOpaque(false);
        summary.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER_COLOR));
        lblSubtotal.setFont(Theme.FONT_BOLD);
        lblDiskon.setFont(Theme.FONT_BOLD);
        lblDiskon.setForeground(Theme.WARNING);
        lblTotal.setFont(new Font("Segoe UI", Font.BOLD, 20));
        lblTotal.setForeground(Theme.PRIMARY);
        lblKembalian.setFont(new Font("Segoe UI", Font.BOLD, 16));
        lblKembalian.setForeground(Theme.SUCCESS);

        summary.add(new JLabel("Subtotal:")); summary.add(lblSubtotal);
        summary.add(new JLabel("Diskon (5% > Rp100rb):")); summary.add(lblDiskon);
        summary.add(new JLabel("TOTAL BAYAR:")); summary.add(lblTotal);
        summary.add(new JLabel("Kembalian:")); summary.add(lblKembalian);

        JPanel payForm = new JPanel(new GridBagLayout());
        payForm.setOpaque(false);
        GridBagConstraints pg = new GridBagConstraints();
        pg.insets = new Insets(5, 4, 5, 4);
        pg.fill = GridBagConstraints.HORIZONTAL;
        pg.weightx = 1.0;

        int r = 0;
        addPayRow(payForm, pg, r++, "Metode Bayar:", cmbMetode);
        addPayRow(payForm, pg, r++, "Uang Tunai (Rp):", txtUangDiterima);
        addPayRow(payForm, pg, r++, "No. Ref (QRIS/TRF):", txtNoRef);
        chkBuktiNonTunaiLunas.setOpaque(false);
        chkBuktiNonTunaiLunas.setFont(Theme.FONT_SMALL);
        addPayRow(payForm, pg, r++, "Konfirmasi Non-Tunai:", chkBuktiNonTunaiLunas);
        addPayRow(payForm, pg, r++, "Diskon Manual (%) [Pemilik]:", txtDiskonManual);
        addPayRow(payForm, pg, r++, "Alasan Diskon Manual:", txtAlasanDiskon);

        cmbMetode.addActionListener(e -> updatePaymentFieldStates());
        txtUangDiterima.addActionListener(e -> hitungKembalianPreview());
        txtDiskonManual.addActionListener(e -> hitungTotal());

        JButton btnBayar = Theme.createButton("PROSES BAYAR & CETAK STRUK", Theme.SUCCESS);
        btnBayar.setPreferredSize(new Dimension(0, 44));
        btnBayar.addActionListener(e -> prosesBayar());

        rightCard.add(summary, BorderLayout.NORTH);
        rightCard.add(payForm, BorderLayout.CENTER);
        rightCard.add(btnBayar, BorderLayout.SOUTH);

        JSplitPane posSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, leftCard, rightCard);
        posSplit.setResizeWeight(0.66);
        posSplit.setBorder(null);

        // === TAB 2: RIWAYAT TRANSAKSI LOKAL (MENUNGGU KIRIM / TERKIRIM) & LOG SERVER ===
        JPanel tabRiwayat = new JPanel(new BorderLayout(0, 10));
        tabRiwayat.setBackground(Theme.BG_LIGHT);
        tabRiwayat.setBorder(new EmptyBorder(8, 4, 4, 4));

        JPanel histCard = Theme.createCardPanel();
        histCard.setLayout(new BorderLayout(0, 8));
        JPanel histTop = new JPanel(new BorderLayout());
        histTop.setOpaque(false);
        JLabel lHist = new JLabel("Riwayat Transaksi Lokal (data/antrean_lokal.json)");
        lHist.setFont(Theme.FONT_SUBTITLE);
        JPanel histBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        histBtns.setOpaque(false);
        JButton btnLihatStrukLokal = Theme.createSecondaryButton("Pratinjau Struk");
        btnLihatStrukLokal.addActionListener(e -> previewStrukLokal());
        JButton btnKirimUlangTab = Theme.createButton("Kirim Ulang Antrean ke Server", Theme.PRIMARY);
        btnKirimUlangTab.addActionListener(e -> sinkronkanAntrean());
        histBtns.add(btnLihatStrukLokal);
        histBtns.add(btnKirimUlangTab);
        histTop.add(lHist, BorderLayout.WEST);
        histTop.add(histBtns, BorderLayout.EAST);

        riwayatLokalModel = new DefaultTableModel(new String[]{
                "Nomor Transaksi", "Waktu", "Kunci Unik (Idempotency Key)", "Subtotal", "Diskon", "Total Bayar", "Metode", "Struk", "Status Kirim"
        }, 0) {
            @Override public boolean isCellEditable(int row, int col) { return false; }
        };
        tblRiwayatLokal = new JTable(riwayatLokalModel);
        Theme.styleTable(tblRiwayatLokal);
        tblRiwayatLokal.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        int[] locW = {165, 130, 180, 85, 75, 88, 70, 85, 115};
        for (int i = 0; i < locW.length; i++) {
            tblRiwayatLokal.getColumnModel().getColumn(i).setPreferredWidth(locW[i]);
        }
        tblRiwayatLokal.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int row, int col) {
                super.getTableCellRendererComponent(t, v, sel, foc, row, col);
                setBorder(new EmptyBorder(0, 8, 0, 8));
                String st = String.valueOf(t.getValueAt(row, 8));
                if (!sel) {
                    if ("Menunggu kirim".equals(st)) {
                        setBackground(new Color(254, 243, 199));
                        setForeground(new Color(146, 64, 14));
                    } else {
                        setBackground(new Color(220, 252, 231));
                        setForeground(new Color(22, 101, 52));
                    }
                }
                return this;
            }
        });
        histCard.add(histTop, BorderLayout.NORTH);
        histCard.add(new JScrollPane(tblRiwayatLokal), BorderLayout.CENTER);

        JPanel logCard = Theme.createCardPanel();
        logCard.setLayout(new BorderLayout(0, 6));
        logCard.setPreferredSize(new Dimension(0, 180));
        JLabel lLog = new JLabel("Log LayananServer & AntreanKirim (Bukti Pemeriksaan Kunci Unik / Anti Duplikat)");
        lLog.setFont(Theme.FONT_SUBTITLE);
        txtLogSinkron.setFont(Theme.FONT_MONO);
        txtLogSinkron.setEditable(false);
        txtLogSinkron.setLineWrap(true);
        txtLogSinkron.setWrapStyleWord(true);
        logCard.add(lLog, BorderLayout.NORTH);
        logCard.add(new JScrollPane(txtLogSinkron), BorderLayout.CENTER);

        tabRiwayat.add(histCard, BorderLayout.CENTER);
        tabRiwayat.add(logCard, BorderLayout.SOUTH);

        tabs.addTab("1. Layar Transaksi & Pembayaran (POS)", posSplit);
        tabs.addTab("2. Riwayat Transaksi Lokal & Sinkronisasi Server", tabRiwayat);
        add(tabs, BorderLayout.CENTER);
    }

    public void selectTab(int index) {
        if (index >= 0 && index < tabs.getTabCount()) {
            tabs.setSelectedIndex(index);
        }
    }

    /**
     * Helper publik untuk simulasi/pengujian GUI terotomatisasi.
     */
    public void isiSimulasiKeranjang(List<DetailTransaksi> items, String metode, String uangTunaiText, String noRef) {
        keranjang.clear();
        keranjang.addAll(items);
        cmbMetode.setSelectedItem(metode);
        txtUangDiterima.setText(uangTunaiText == null ? "" : uangTunaiText);
        txtNoRef.setText(noRef == null ? "" : noRef);
        chkBuktiNonTunaiLunas.setSelected(!"TUNAI".equals(metode) && noRef != null && !noRef.isBlank());
        rebuildCartTable();
        updatePaymentFieldStates();
        hitungKembalianPreview();
    }

    private void addPayRow(JPanel p, GridBagConstraints g, int row, String lbl, JComponent comp) {
        g.gridx = 0; g.gridy = row; g.weightx = 0.45;
        JLabel l = new JLabel(lbl);
        l.setFont(Theme.FONT_SMALL);
        p.add(l, g);
        g.gridx = 1; g.weightx = 0.55;
        p.add(comp, g);
    }

    public void refreshData() {
        try {
            Pengguna user = SessionManager.getCurrentUser();
            boolean isPemilik = user != null && "PEMILIK".equals(user.getRole());
            txtDiskonManual.setEnabled(isPemilik);
            txtAlasanDiskon.setEnabled(isPemilik);
            if (!isPemilik) {
                txtDiskonManual.setText("0");
                txtAlasanDiskon.setText("");
            }

            ShiftKasir shift = kasirService.getActiveShift();
            if (shift != null) {
                lblShiftBanner.setText("SHIFT AKTIF: " + shift.getNamaShift() + " | Kasir: " + shift.getNamaKasir()
                        + " | Modal Awal: " + KasirService.formatRupiah(shift.getModalAwal()));
                lblShiftBanner.setBackground(new Color(220, 252, 231));
                lblShiftBanner.setForeground(new Color(22, 101, 52));
            } else {
                lblShiftBanner.setText("PERHATIAN: Shift belum dibuka! Buka shift di menu 'Shift & Tutup Kasir' sebelum melayani penjualan.");
                lblShiftBanner.setBackground(new Color(254, 243, 199));
                lblShiftBanner.setForeground(new Color(146, 64, 14));
            }

            cmbCariBarang.removeAllItems();
            for (Barang b : barangService.getAllBarang(false)) {
                cmbCariBarang.addItem(b);
            }
            updateConnectionIndicator();
            refreshRiwayatLokal();
            updatePaymentFieldStates();
            hitungTotal();
        } catch (Exception ex) {
            Theme.showError(this, "Gagal memuat data kasir: " + ex.getMessage());
        }
    }

    public void updateConnectionIndicator() {
        LayananServer server = kasirService.getLayananServer();
        boolean online = server.isOnline();
        if (online) {
            lblStatusKoneksi.setText("● ONLINE (Server Aktif)");
            lblStatusKoneksi.setBackground(new Color(220, 252, 231));
            lblStatusKoneksi.setForeground(new Color(22, 101, 52));
            btnToggleKoneksi.setText("Putus Koneksi (Offline)");
            btnToggleKoneksi.setBackground(Theme.DANGER);
        } else {
            lblStatusKoneksi.setText("● OFFLINE (Koneksi Terputus)");
            lblStatusKoneksi.setBackground(new Color(254, 226, 226));
            lblStatusKoneksi.setForeground(new Color(153, 27, 27));
            btnToggleKoneksi.setText("Sambungkan Koneksi (Online)");
            btnToggleKoneksi.setBackground(Theme.SUCCESS);
        }
        chkResponsHilang.setSelected(server.isSimulasiResponsHilang());
        int qSize = kasirService.getAntreanKirim().jumlahMenungguKirim();
        btnSinkron.setText("Kirim Ulang Antrean (" + qSize + ")");
        btnSinkron.setEnabled(qSize > 0);
    }

    public void refreshRiwayatLokal() {
        AntreanKirim antrean = kasirService.getAntreanKirim();
        riwayatLokalModel.setRowCount(0);
        for (Transaksi t : antrean.getRiwayatLokal()) {
            riwayatLokalModel.addRow(new Object[]{
                    t.getNomorTransaksi(),
                    t.getTanggalWaktu() != null ? t.getTanggalWaktu().format(dtFmt) : "-",
                    t.getKunciUnik(),
                    KasirService.formatRupiah(t.getSubtotal()),
                    KasirService.formatRupiah(t.getDiskonNominal()),
                    KasirService.formatRupiah(t.getTotalBayar()),
                    t.getMetodeBayar(),
                    t.isStrukDicetak() ? "Tercetak 1x" : "-",
                    t.getStatusKirim()
            });
        }

        StringBuilder logs = new StringBuilder();
        for (String s : kasirService.getLayananServer().getServerLog()) {
            logs.append("[SERVER] ").append(s).append("\n");
        }
        for (String s : antrean.getLogKirim()) {
            logs.append("[KASIR]  ").append(s).append("\n");
        }
        txtLogSinkron.setText(logs.toString());
    }

    private void toggleKoneksi() {
        LayananServer server = kasirService.getLayananServer();
        server.setOnline(!server.isOnline());
        updateConnectionIndicator();
        refreshRiwayatLokal();
    }

    private void updatePaymentFieldStates() {
        String metode = String.valueOf(cmbMetode.getSelectedItem());
        boolean tunai = "TUNAI".equals(metode);
        txtUangDiterima.setEnabled(tunai);
        txtNoRef.setEnabled(!tunai);
        chkBuktiNonTunaiLunas.setEnabled(!tunai);
        if (tunai) {
            chkBuktiNonTunaiLunas.setSelected(false);
        } else {
            txtUangDiterima.setText("");
            lblKembalian.setText("Rp0");
        }
    }

    /**
     * Skenario 15 (P3b): Cari berdasarkan kode barcode persis ATAU nama barang.
     */
    private void tambahDariBarcode() {
        String query = txtBarcode.getText().trim();
        if (query.isEmpty()) return;
        try {
            // 1. Cek kecocokan barcode persis
            Barang exact = barangService.findByKode(query);
            if (exact != null && exact.isAktif()) {
                tambahBarangKeKeranjang(exact, 1);
                txtBarcode.setText("");
                txtBarcode.requestFocus();
                return;
            }
            // 2. Fallback pencarian nama barang / sebagian kode
            List<Barang> matches = barangService.searchActiveBarang(query);
            if (matches.isEmpty()) {
                Theme.showError(this, "Barang dengan kode/nama '" + query + "' tidak ditemukan atau sudah dinonaktifkan.");
                return;
            }
            cmbCariBarang.removeAllItems();
            for (Barang b : matches) {
                cmbCariBarang.addItem(b);
            }
            if (matches.size() == 1) {
                tambahBarangKeKeranjang(matches.get(0), 1);
                txtBarcode.setText("");
            } else {
                cmbCariBarang.setSelectedIndex(0);
                Theme.showInfo(this, "Ditemukan " + matches.size() + " barang cocok untuk '" + query + "'. Pilih dari daftar lalu klik '+ Masuk Keranjang'.");
            }
        } catch (Exception ex) {
            Theme.showError(this, ex.getMessage());
        }
    }

    private void tambahDariCombo() {
        Barang b = (Barang) cmbCariBarang.getSelectedItem();
        if (b == null) return;
        int qty = (int) spnQty.getValue();
        tambahBarangKeKeranjang(b, qty);
        spnQty.setValue(1);
    }

    private void tambahBarangKeKeranjang(Barang b, int tambahQty) {
        for (DetailTransaksi d : keranjang) {
            if (d.getBarangId() == b.getId()) {
                int newQty = d.getQty() + tambahQty;
                if (!b.cekStok(newQty)) {
                    Theme.showError(this, String.format("Stok tidak mencukupi untuk '%s'! Diminta: %d, Stok tersedia: %d",
                            b.getNamaBarang(), newQty, b.getStok()));
                    return;
                }
                d.setQty(newQty);
                rebuildCartTable();
                return;
            }
        }
        if (!b.cekStok(tambahQty)) {
            Theme.showError(this, String.format("Stok tidak mencukupi untuk '%s'! Diminta: %d, Stok tersedia: %d",
                    b.getNamaBarang(), tambahQty, b.getStok()));
            return;
        }
        keranjang.add(new DetailTransaksi(b, tambahQty));
        rebuildCartTable();
    }

    private void ubahQtyTerpilih(int delta) {
        int row = tblCart.getSelectedRow();
        if (row < 0) return;
        DetailTransaksi d = keranjang.get(row);
        int newQty = d.getQty() + delta;
        if (newQty <= 0) {
            keranjang.remove(row);
        } else {
            try {
                Barang b = barangService.findByKode(d.getKodeBarangSnapshot());
                if (b != null && !b.cekStok(newQty)) {
                    Theme.showError(this, String.format("Stok tidak mencukupi untuk '%s'! Diminta: %d, Stok tersedia: %d",
                            b.getNamaBarang(), newQty, b.getStok()));
                    return;
                }
                d.setQty(newQty);
            } catch (Exception ex) {
                Theme.showError(this, ex.getMessage());
            }
        }
        rebuildCartTable();
    }

    private void inputQtyManual() {
        int row = tblCart.getSelectedRow();
        if (row < 0) return;
        DetailTransaksi d = keranjang.get(row);
        String in = JOptionPane.showInputDialog(this, "Masukkan jumlah baru untuk " + d.getNamaBarangSnapshot() + ":", d.getQty());
        if (in == null) return;
        try {
            int qty = Integer.parseInt(in.trim());
            if (qty <= 0) {
                keranjang.remove(row);
            } else {
                Barang b = barangService.findByKode(d.getKodeBarangSnapshot());
                if (b != null && !b.cekStok(qty)) {
                    Theme.showError(this, String.format("Stok tidak mencukupi untuk '%s'! Diminta: %d, Stok tersedia: %d",
                            b.getNamaBarang(), qty, b.getStok()));
                    return;
                }
                d.setQty(qty);
            }
            rebuildCartTable();
        } catch (NumberFormatException ex) {
            Theme.showError(this, "Qty harus berupa bilangan bulat.");
        } catch (Exception ex) {
            Theme.showError(this, ex.getMessage());
        }
    }

    private void hapusItemTerpilih() {
        int row = tblCart.getSelectedRow();
        if (row >= 0) {
            keranjang.remove(row);
            rebuildCartTable();
        }
    }

    private void rebuildCartTable() {
        cartModel.setRowCount(0);
        for (DetailTransaksi d : keranjang) {
            cartModel.addRow(new Object[]{
                    d.getKodeBarangSnapshot(),
                    d.getNamaBarangSnapshot(),
                    KasirService.formatRupiah(d.getHargaJualSnapshot()),
                    d.getQty(),
                    KasirService.formatRupiah(d.getSubtotal())
            });
        }
        hitungTotal();
    }

    private double[] hitungTotal() {
        double subtotal = 0;
        for (DetailTransaksi d : keranjang) subtotal += d.getSubtotal();
        double diskonPersen = 0;
        try {
            Double manual = null;
            if (txtDiskonManual.isEnabled() && !txtDiskonManual.getText().trim().isEmpty()) {
                double m = Double.parseDouble(txtDiskonManual.getText().trim());
                if (m > 0) manual = m;
            }
            diskonPersen = kasirService.hitungDiskonPersen(subtotal, manual, SessionManager.getCurrentUser());
        } catch (Exception ignored) {
        }
        double diskonNominal = Math.round(subtotal * (diskonPersen / 100.0));
        double total = subtotal - diskonNominal;

        lblSubtotal.setText(KasirService.formatRupiah(subtotal));
        lblDiskon.setText(KasirService.formatRupiah(diskonNominal) + " (" + (int) diskonPersen + "%)");
        lblTotal.setText(KasirService.formatRupiah(total));
        hitungKembalianPreview(total);
        return new double[]{subtotal, diskonPersen, diskonNominal, total};
    }

    private void hitungKembalianPreview() {
        hitungTotal();
    }

    private void hitungKembalianPreview(double total) {
        if ("TUNAI".equals(String.valueOf(cmbMetode.getSelectedItem()))) {
            try {
                double diterima = Double.parseDouble(txtUangDiterima.getText().trim().replace(".", "").replace(",", ""));
                double kembali = diterima - total;
                lblKembalian.setText(kembali >= 0 ? KasirService.formatRupiah(kembali) : "KURANG " + KasirService.formatRupiah(Math.abs(kembali)));
                lblKembalian.setForeground(kembali >= 0 ? Theme.SUCCESS : Theme.DANGER);
            } catch (Exception e) {
                lblKembalian.setText("Rp0");
            }
        }
    }

    /**
     * Event handler GUI hanya memanggil objek KasirService / Struk tanpa menulis logika bisnis di GUI (Tugas 1e).
     */
    private void prosesBayar() {
        try {
            String metode = String.valueOf(cmbMetode.getSelectedItem());
            double uangDiterima = 0;
            if ("TUNAI".equals(metode)) {
                if (txtUangDiterima.getText().trim().isEmpty()) {
                    throw new IllegalArgumentException("Masukkan nominal uang tunai yang diterima.");
                }
                uangDiterima = Double.parseDouble(txtUangDiterima.getText().trim().replace(".", "").replace(",", ""));
            }
            Double diskonManual = null;
            if (txtDiskonManual.isEnabled() && !txtDiskonManual.getText().trim().isEmpty()) {
                double m = Double.parseDouble(txtDiskonManual.getText().trim());
                if (m > 0) diskonManual = m;
            }

            Transaksi trx = kasirService.prosesTransaksi(
                    keranjang,
                    metode,
                    uangDiterima,
                    txtNoRef.getText().trim(),
                    diskonManual,
                    txtAlasanDiskon.getText().trim(),
                    UUID.randomUUID().toString(),
                    !kasirService.getLayananServer().isOnline(),
                    chkBuktiNonTunaiLunas.isSelected()
            );

            keranjang.clear();
            rebuildCartTable();
            txtUangDiterima.setText("");
            txtNoRef.setText("");
            chkBuktiNonTunaiLunas.setSelected(false);
            refreshData();
            if (onShiftChanged != null) onShiftChanged.run();

            Struk struk = trx.buatStruk();
            if ("Menunggu kirim".equals(trx.getStatusKirim())) {
                Theme.showWarning(this, "Koneksi OFFLINE / respons terputus!\nTransaksi tersimpan di berkas JSON lokal (Menunggu kirim) dengan kunci unik:\n"
                        + trx.getKunciUnik() + "\nStruk tetap tercetak 1 kali. Klik 'Kirim Ulang Antrean' saat online.");
            }
            showStrukDialog(this, struk.getTransaksi());
        } catch (Exception ex) {
            Theme.showError(this, ex.getMessage());
        }
    }

    private void sinkronkanAntrean() {
        try {
            List<Transaksi> synced = kasirService.sinkronkanAntreanOffline();
            refreshData();
            Theme.showInfo(this, synced.size() + " transaksi antrean berhasil dikirim ulang ke LayananServer dengan kunci unik idempoten (0 transaksi ganda).");
        } catch (Exception ex) {
            Theme.showError(this, "Gagal sinkronisasi: " + ex.getMessage());
        }
    }

    private void previewStrukLokal() {
        int row = tblRiwayatLokal.getSelectedRow();
        if (row < 0) {
            Theme.showWarning(this, "Pilih baris transaksi lokal terlebih dahulu.");
            return;
        }
        List<Transaksi> list = kasirService.getAntreanKirim().getRiwayatLokal();
        if (row < list.size()) {
            showStrukDialog(this, list.get(row));
        }
    }

    public static void showStrukDialog(Component parent, Transaksi trx) {
        Struk struk = new Struk(trx);
        String strukText = struk.cetakSekali();
        JTextArea area = new JTextArea(strukText, 20, 38);
        area.setFont(Theme.FONT_MONO);
        area.setEditable(false);
        area.setBorder(new EmptyBorder(10, 12, 10, 12));

        JDialog dlg = new JDialog(SwingUtilities.getWindowAncestor(parent), "Pratinjau Struk - " + trx.getNomorTransaksi(), Dialog.ModalityType.APPLICATION_MODAL);
        dlg.setLayout(new BorderLayout(8, 8));
        dlg.add(new JScrollPane(area), BorderLayout.CENTER);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton btnPrint = Theme.createButton("Cetak Printer", Theme.PRIMARY);
        btnPrint.addActionListener(e -> {
            try {
                area.print();
            } catch (PrinterException ex) {
                Theme.showError(dlg, "Gagal mencetak: " + ex.getMessage());
            }
        });
        JButton btnSave = Theme.createSecondaryButton("Simpan .txt");
        btnSave.addActionListener(e -> {
            JFileChooser fc = new JFileChooser();
            fc.setSelectedFile(new java.io.File(trx.getNomorTransaksi() + ".txt"));
            if (fc.showSaveDialog(dlg) == JFileChooser.APPROVE_OPTION) {
                try (FileWriter fw = new FileWriter(fc.getSelectedFile())) {
                    fw.write(strukText);
                    Theme.showInfo(dlg, "Struk disimpan ke " + fc.getSelectedFile().getAbsolutePath());
                } catch (Exception ex) {
                    Theme.showError(dlg, ex.getMessage());
                }
            }
        });
        JButton btnClose = Theme.createSecondaryButton("Tutup");
        btnClose.addActionListener(e -> dlg.dispose());
        btns.add(btnPrint);
        btns.add(btnSave);
        btns.add(btnClose);
        dlg.add(btns, BorderLayout.SOUTH);
        dlg.pack();
        dlg.setLocationRelativeTo(parent);
        dlg.setVisible(true);
    }
}
