package com.mycompany.sinar_mart.ui;

import com.mycompany.sinar_mart.config.SessionManager;
import com.mycompany.sinar_mart.dao.LaporanDAO;
import com.mycompany.sinar_mart.model.Barang;
import com.mycompany.sinar_mart.model.Pengguna;
import com.mycompany.sinar_mart.service.BarangService;
import com.mycompany.sinar_mart.service.KasirService;
import java.awt.*;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

public class DashboardPanel extends JPanel {

    private final LaporanDAO laporanDAO = new LaporanDAO();
    private final BarangService barangService = new BarangService();
    private final JPanel kpiGrid = new JPanel(new GridLayout(1, 4, 12, 12));
    private final DefaultTableModel alertModel;
    private final JLabel lblInfoRole = new JLabel();

    public DashboardPanel() {
        setLayout(new BorderLayout(0, 14));
        setBackground(Theme.BG_LIGHT);
        setBorder(new EmptyBorder(18, 20, 18, 20));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(Theme.createPageHeader("Dashboard Toko Sinar Mart", "Ringkasan operasional, peringatan stok menipis, dan antrean verifikasi."), BorderLayout.WEST);
        JButton btnRefresh = Theme.createSecondaryButton("Muat Ulang");
        btnRefresh.addActionListener(e -> refreshData());
        JPanel rWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        rWrap.setOpaque(false);
        rWrap.add(btnRefresh);
        top.add(rWrap, BorderLayout.EAST);

        kpiGrid.setOpaque(false);

        JPanel center = new JPanel(new BorderLayout(0, 14));
        center.setOpaque(false);
        center.add(kpiGrid, BorderLayout.NORTH);

        // Tabel Peringatan Stok Menipis (Aturan 8)
        JPanel alertCard = Theme.createCardPanel();
        alertCard.setLayout(new BorderLayout(0, 10));
        JLabel lblAlert = new JLabel("Peringatan Stok di Bawah / Sama Dengan Batas Minimum (Aturan 8)");
        lblAlert.setFont(Theme.FONT_SUBTITLE);
        lblAlert.setForeground(Theme.DANGER);
        alertCard.add(lblAlert, BorderLayout.NORTH);

        alertModel = new DefaultTableModel(new String[]{"Barcode", "Nama Barang", "Kategori", "Satuan", "Stok Saat Ini", "Stok Minimum", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable tblAlert = new JTable(alertModel);
        Theme.styleTable(tblAlert);
        alertCard.add(new JScrollPane(tblAlert), BorderLayout.CENTER);

        lblInfoRole.setFont(Theme.FONT_SMALL);
        lblInfoRole.setForeground(Theme.TEXT_MUTED);
        alertCard.add(lblInfoRole, BorderLayout.SOUTH);

        center.add(alertCard, BorderLayout.CENTER);

        add(top, BorderLayout.NORTH);
        add(center, BorderLayout.CENTER);
    }

    public void refreshData() {
        kpiGrid.removeAll();
        alertModel.setRowCount(0);
        Pengguna user = SessionManager.getCurrentUser();
        try {
            Map<String, Integer> c = laporanDAO.getDashboardCounters();
            Map<String, Object> today = laporanDAO.getRingkasanPenjualan(LocalDate.now(), LocalDate.now());

            if (user != null && "PEMILIK".equals(user.getRole())) {
                kpiGrid.add(Theme.createKpiCard("Omzet Hari Ini",
                        KasirService.formatRupiah((Double) today.getOrDefault("total_omzet", 0.0)),
                        c.get("transaksi_hari_ini") + " transaksi lunas", Theme.PRIMARY));
                kpiGrid.add(Theme.createKpiCard("Stok Menipis",
                        String.valueOf(c.get("stok_menipis")),
                        "Perlu restok ke pemasok", Theme.DANGER));
                kpiGrid.add(Theme.createKpiCard("Menunggu Verifikasi",
                        String.valueOf(c.get("penerimaan_pending") + c.get("retur_pending")),
                        c.get("penerimaan_pending") + " Penerimaan • " + c.get("retur_pending") + " Retur", Theme.WARNING));
                kpiGrid.add(Theme.createKpiCard("Utang & Klarifikasi Kas",
                        c.get("utang_belum_lunas") + " / " + c.get("catatan_perlu_klarifikasi"),
                        "Utang belum lunas / Kas perlu klarifikasi", Theme.INFO));
                lblInfoRole.setText("Hak Akses Pemilik (Superadmin): Akses penuh ke penetapan harga, verifikasi penerimaan bermasalah, otorisasi retur, dan laporan laba rugi.");
            } else if (user != null && "ADMIN_GUDANG".equals(user.getRole())) {
                kpiGrid.add(Theme.createKpiCard("Barang Stok Menipis",
                        String.valueOf(c.get("stok_menipis")),
                        "Segera buat PO ke pemasok", Theme.DANGER));
                kpiGrid.add(Theme.createKpiCard("Penerimaan Ditahan",
                        String.valueOf(c.get("penerimaan_pending")),
                        "Menunggu verifikasi Pemilik", Theme.WARNING));
                kpiGrid.add(Theme.createKpiCard("Utang Dagang Aktif",
                        String.valueOf(c.get("utang_belum_lunas")),
                        "Belum lunas ke pemasok", Theme.INFO));
                kpiGrid.add(Theme.createKpiCard("Peran Aktif",
                        "Admin Gudang",
                        "Master Barang & Pengadaan PO", Theme.PRIMARY));
                lblInfoRole.setText("Hak Akses Admin Gudang: Kelola pendaftaran barang baru, pantau stok minimum, buat PO, dan catat barang masuk.");
            } else {
                boolean shiftOpen = SessionManager.getActiveShift() != null;
                kpiGrid.add(Theme.createKpiCard("Status Shift Kasir",
                        shiftOpen ? "TERBUKA" : "BELUM BUKA",
                        shiftOpen ? SessionManager.getActiveShift().getNamaShift() : "Buka shift sebelum transaksi",
                        shiftOpen ? Theme.SUCCESS : Theme.WARNING));
                kpiGrid.add(Theme.createKpiCard("Transaksi Hari Ini",
                        String.valueOf(c.get("transaksi_hari_ini")),
                        "Format otomatis TRX-YYYYMMDD-XXXX", Theme.PRIMARY));
                kpiGrid.add(Theme.createKpiCard("Retur Menunggu Pemilik",
                        String.valueOf(c.get("retur_pending")),
                        "Maksimal retur 2 hari dengan struk", Theme.INFO));
                kpiGrid.add(Theme.createKpiCard("Stok Menipis",
                        String.valueOf(c.get("stok_menipis")),
                        "Info ketersediaan rak", Theme.DANGER));
                lblInfoRole.setText("Hak Akses Kasir: Buka/Tutup Shift, Transaksi Penjualan POS, Pembayaran, dan Pengajuan Retur Pelanggan.");
            }

            List<Barang> low = barangService.getStokMenipis();
            for (Barang b : low) {
                alertModel.addRow(new Object[]{
                        b.getKodeBarang(), b.getNamaBarang(), b.getKategori(), b.getSatuan(),
                        b.getStok(), b.getStokMinimum(),
                        b.getStok() == 0 ? "HABIS (RESTOK SEGERA)" : "MENIPIS (PERLU RESTOK)"
                });
            }
        } catch (Exception ex) {
            Theme.showError(this, "Gagal memuat dashboard: " + ex.getMessage());
        }
        kpiGrid.revalidate();
        kpiGrid.repaint();
    }
}
