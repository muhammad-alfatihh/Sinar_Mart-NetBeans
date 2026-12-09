package com.mycompany.sinar_mart.ui;

import com.mycompany.sinar_mart.config.SessionManager;
import com.mycompany.sinar_mart.model.Pengguna;
import com.mycompany.sinar_mart.model.ShiftKasir;
import com.mycompany.sinar_mart.service.AuthService;
import java.awt.*;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/**
 * Jendela Utama Aplikasi Kasir Terintegrasi Toko Sinar Mart.
 * Menyediakan navigasi berbasis peran (RBAC 4 Aktor) dan proteksi akses modul (Aturan 10).
 */
public class MainFrame extends JFrame {

    private final Pengguna currentUser;
    private final AuthService authService = new AuthService();
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentArea = new JPanel(cardLayout);
    private final Map<String, JButton> sidebarButtons = new LinkedHashMap<>();
    private final JLabel lblTopStatus = new JLabel();

    private DashboardPanel dashboardPanel;
    private BarangPanel barangPanel;
    private PengadaanPanel pengadaanPanel;
    private KasirPanel kasirPanel;
    private ShiftPanel shiftPanel;
    private TransaksiStatusPanel transaksiStatusPanel;
    private ReturPanel returPanel;
    private LaporanPanel laporanPanel;
    private PortalPemasokPanel portalPemasokPanel;
    private PenggunaPanel penggunaPanel;

    public MainFrame(Pengguna user) {
        this.currentUser = user;
        setTitle("Toko Sinar Mart - " + user.getRoleDisplayName() + " (" + user.getNamaLengkap() + ")");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1340, 820);
        setMinimumSize(new Dimension(1120, 700));
        setLocationRelativeTo(null);

        initMenuBar();
        initLayout();

        // Buka halaman default sesuai peran
        if ("PEMASOK".equals(user.getRole())) {
            navigateTo(SessionManager.MODUL_PORTAL_PEMASOK);
        } else {
            navigateTo(SessionManager.MODUL_DASHBOARD);
        }
    }

    /**
     * Menu bar untuk navigasi langsung & pengujian proteksi hak akses (Skenario 4 & 31).
     */
    private void initMenuBar() {
        JMenuBar mb = new JMenuBar();

        JMenu mSesi = new JMenu("Akun & Sesi");
        JMenuItem miLogout = new JMenuItem("Logout / Ganti Aktor");
        miLogout.addActionListener(e -> doLogout());
        JMenuItem miExit = new JMenuItem("Keluar Aplikasi");
        miExit.addActionListener(e -> System.exit(0));
        mSesi.add(miLogout);
        mSesi.addSeparator();
        mSesi.add(miExit);

        JMenu mGuard = new JMenu("Akses Langsung Modul (Uji Proteksi Hak Akses)");
        addGuardItem(mGuard, "Dashboard", SessionManager.MODUL_DASHBOARD);
        addGuardItem(mGuard, "P1. Master Barang & Harga", SessionManager.MODUL_BARANG);
        addGuardItem(mGuard, "P2. Pengadaan & Penerimaan", SessionManager.MODUL_PENGADAAN);
        addGuardItem(mGuard, "P3/P4. Transaksi Kasir (POS)", SessionManager.MODUL_KASIR);
        addGuardItem(mGuard, "P6. Shift & Tutup Kasir", SessionManager.MODUL_SHIFT);
        addGuardItem(mGuard, "P4. Status Transaksi & Duplikat", SessionManager.MODUL_TRANSAKSI_STATUS);
        addGuardItem(mGuard, "P5. Retur Barang Pelanggan", SessionManager.MODUL_RETUR);
        addGuardItem(mGuard, "P6. Laporan Penjualan & Laba Kotor", SessionManager.MODUL_LAPORAN);
        addGuardItem(mGuard, "Portal Pemasok", SessionManager.MODUL_PORTAL_PEMASOK);
        addGuardItem(mGuard, "Manajemen Pengguna & Pemasok", SessionManager.MODUL_PENGGUNA);

        mb.add(mSesi);
        mb.add(mGuard);
        setJMenuBar(mb);
    }

    private void addGuardItem(JMenu menu, String label, String moduleId) {
        JMenuItem item = new JMenuItem(label);
        item.addActionListener(e -> navigateTo(moduleId));
        menu.add(item);
    }

    private void initLayout() {
        JPanel root = new JPanel(new BorderLayout());

        // === SIDEBAR KIRI ===
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(Theme.SIDEBAR_BG);
        sidebar.setPreferredSize(new Dimension(250, 0));

        JPanel brand = new JPanel(new BorderLayout(0, 4));
        brand.setOpaque(false);
        brand.setBorder(new EmptyBorder(20, 18, 18, 18));
        JLabel lTitle = new JLabel("SINAR MART");
        lTitle.setFont(new Font("Segoe UI", Font.BOLD, 22));
        lTitle.setForeground(new Color(45, 212, 191));
        JLabel lRole = new JLabel(currentUser.getRoleDisplayName());
        lRole.setFont(Theme.FONT_SMALL);
        lRole.setForeground(new Color(148, 163, 184));
        brand.add(lTitle, BorderLayout.NORTH);
        brand.add(lRole, BorderLayout.SOUTH);

        JPanel navList = new JPanel();
        navList.setOpaque(false);
        navList.setLayout(new BoxLayout(navList, BoxLayout.Y_AXIS));
        navList.setBorder(new EmptyBorder(4, 10, 10, 10));

        // Hanya tambahkan tombol sidebar sesuai hak akses peran (Skenario 1, 2, 3, 29)
        addNavIfAllowed(navList, SessionManager.MODUL_DASHBOARD, "Dashboard");
        addNavIfAllowed(navList, SessionManager.MODUL_BARANG, "P1. Master Barang & Harga");
        addNavIfAllowed(navList, SessionManager.MODUL_PENGADAAN, "P2. Pengadaan & Utang");
        addNavIfAllowed(navList, SessionManager.MODUL_KASIR, "P3/P4. Transaksi Kasir");
        addNavIfAllowed(navList, SessionManager.MODUL_SHIFT, "P6. Shift & Tutup Kasir");
        addNavIfAllowed(navList, SessionManager.MODUL_TRANSAKSI_STATUS, "Status Transaksi & Duplikat");
        addNavIfAllowed(navList, SessionManager.MODUL_RETUR, "P5. Retur Pelanggan");
        addNavIfAllowed(navList, SessionManager.MODUL_LAPORAN, "P6. Laporan & Laba Rugi");
        addNavIfAllowed(navList, SessionManager.MODUL_PORTAL_PEMASOK, "Portal Pemasok");
        addNavIfAllowed(navList, SessionManager.MODUL_PENGGUNA, "Pengguna & 12 Pemasok");

        JPanel bottomSide = new JPanel(new BorderLayout(0, 8));
        bottomSide.setOpaque(false);
        bottomSide.setBorder(new EmptyBorder(12, 14, 18, 14));
        JLabel lUser = new JLabel("<html><div style='color:#cbd5e1;'>Login sebagai:<br><b>"
                + currentUser.getNamaLengkap() + "</b><br>(" + currentUser.getUsername() + ")</div></html>");
        lUser.setFont(Theme.FONT_SMALL);
        JButton btnLogout = Theme.createButton("Logout / Ganti Akun", Theme.DANGER);
        btnLogout.addActionListener(e -> doLogout());
        bottomSide.add(lUser, BorderLayout.NORTH);
        bottomSide.add(btnLogout, BorderLayout.SOUTH);

        sidebar.add(brand, BorderLayout.NORTH);
        sidebar.add(navList, BorderLayout.CENTER);
        sidebar.add(bottomSide, BorderLayout.SOUTH);

        // === TOP BAR ===
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(Color.WHITE);
        topBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER_COLOR),
                new EmptyBorder(10, 20, 10, 20)
        ));
        JLabel lblApp = new JLabel("Sistem Aplikasi Kasir Terintegrasi — Toko Sinar Mart");
        lblApp.setFont(Theme.FONT_BOLD);
        lblApp.setForeground(Theme.TEXT_DARK);
        lblTopStatus.setFont(Theme.FONT_SMALL);
        lblTopStatus.setForeground(Theme.PRIMARY_DARK);
        topBar.add(lblApp, BorderLayout.WEST);
        topBar.add(lblTopStatus, BorderLayout.EAST);

        // === INIT PANELS ===
        Runnable shiftUpdater = this::updateTopStatus;
        dashboardPanel = new DashboardPanel();
        barangPanel = new BarangPanel();
        pengadaanPanel = new PengadaanPanel();
        kasirPanel = new KasirPanel(shiftUpdater);
        shiftPanel = new ShiftPanel(shiftUpdater);
        transaksiStatusPanel = new TransaksiStatusPanel();
        returPanel = new ReturPanel();
        laporanPanel = new LaporanPanel();
        portalPemasokPanel = new PortalPemasokPanel();
        penggunaPanel = new PenggunaPanel();

        contentArea.add(dashboardPanel, SessionManager.MODUL_DASHBOARD);
        contentArea.add(barangPanel, SessionManager.MODUL_BARANG);
        contentArea.add(pengadaanPanel, SessionManager.MODUL_PENGADAAN);
        contentArea.add(kasirPanel, SessionManager.MODUL_KASIR);
        contentArea.add(shiftPanel, SessionManager.MODUL_SHIFT);
        contentArea.add(transaksiStatusPanel, SessionManager.MODUL_TRANSAKSI_STATUS);
        contentArea.add(returPanel, SessionManager.MODUL_RETUR);
        contentArea.add(laporanPanel, SessionManager.MODUL_LAPORAN);
        contentArea.add(portalPemasokPanel, SessionManager.MODUL_PORTAL_PEMASOK);
        contentArea.add(penggunaPanel, SessionManager.MODUL_PENGGUNA);

        JPanel rightWrap = new JPanel(new BorderLayout());
        rightWrap.add(topBar, BorderLayout.NORTH);
        rightWrap.add(contentArea, BorderLayout.CENTER);

        root.add(sidebar, BorderLayout.WEST);
        root.add(rightWrap, BorderLayout.CENTER);
        setContentPane(root);
        updateTopStatus();
    }

    private void addNavIfAllowed(JPanel container, String moduleId, String label) {
        if (!currentUser.canAccessModule(moduleId)) return;
        JButton btn = new JButton(label);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        btn.setPreferredSize(new Dimension(220, 40));
        btn.setFont(Theme.FONT_BOLD);
        btn.setForeground(new Color(226, 232, 240));
        btn.setBackground(Theme.SIDEBAR_BG);
        btn.setFocusPainted(false);
        btn.setBorder(new EmptyBorder(8, 14, 8, 12));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setOpaque(true);
        btn.addActionListener(e -> navigateTo(moduleId));
        sidebarButtons.put(moduleId, btn);
        container.add(btn);
        container.add(Box.createVerticalStrut(4));
    }

    public void navigateTo(String moduleId) {
        try {
            SessionManager.requireAccess(moduleId);
        } catch (SecurityException ex) {
            Theme.showError(this, ex.getMessage());
            return;
        }

        // Highlight active sidebar button
        for (Map.Entry<String, JButton> entry : sidebarButtons.entrySet()) {
            boolean active = entry.getKey().equals(moduleId);
            entry.getValue().setBackground(active ? Theme.PRIMARY : Theme.SIDEBAR_BG);
            entry.getValue().setForeground(Color.WHITE);
        }

        cardLayout.show(contentArea, moduleId);
        switch (moduleId) {
            case SessionManager.MODUL_DASHBOARD -> dashboardPanel.refreshData();
            case SessionManager.MODUL_BARANG -> barangPanel.refreshData();
            case SessionManager.MODUL_PENGADAAN -> pengadaanPanel.refreshData();
            case SessionManager.MODUL_KASIR -> kasirPanel.refreshData();
            case SessionManager.MODUL_SHIFT -> shiftPanel.refreshData();
            case SessionManager.MODUL_TRANSAKSI_STATUS -> transaksiStatusPanel.refreshData();
            case SessionManager.MODUL_RETUR -> returPanel.refreshData();
            case SessionManager.MODUL_LAPORAN -> laporanPanel.refreshData();
            case SessionManager.MODUL_PORTAL_PEMASOK -> portalPemasokPanel.refreshData();
            case SessionManager.MODUL_PENGGUNA -> penggunaPanel.refreshData();
        }
        updateTopStatus();
    }

    private void updateTopStatus() {
        ShiftKasir s = SessionManager.getActiveShift();
        String shiftStr = (s != null) ? " | Shift Aktif: " + s.getNamaShift() : "";
        lblTopStatus.setText("Pengguna: " + currentUser.getNamaLengkap() + " [" + currentUser.getRoleDisplayName() + "]" + shiftStr);
    }

    private void doLogout() {
        authService.logout();
        dispose();
        new LoginFrame().setVisible(true);
    }

    public KasirPanel getKasirPanel() { return kasirPanel; }
    public ShiftPanel getShiftPanel() { return shiftPanel; }
    public TransaksiStatusPanel getTransaksiStatusPanel() { return transaksiStatusPanel; }
    public LaporanPanel getLaporanPanel() { return laporanPanel; }
    public PortalPemasokPanel getPortalPemasokPanel() { return portalPemasokPanel; }
    public PengadaanPanel getPengadaanPanel() { return pengadaanPanel; }
    public BarangPanel getBarangPanel() { return barangPanel; }
    public ReturPanel getReturPanel() { return returPanel; }
}
