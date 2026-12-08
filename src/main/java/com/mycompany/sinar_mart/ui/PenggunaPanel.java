package com.mycompany.sinar_mart.ui;

import com.mycompany.sinar_mart.dao.PemasokDAO;
import com.mycompany.sinar_mart.model.Pemasok;
import com.mycompany.sinar_mart.model.Pengguna;
import com.mycompany.sinar_mart.service.AuthService;
import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

/**
 * Panel Manajemen Pengguna (4 Aktor) & Daftar 12 Pemasok Tetap (Eksklusif Pemilik).
 */
public class PenggunaPanel extends JPanel {

    private final AuthService authService = new AuthService();
    private final PemasokDAO pemasokDAO = new PemasokDAO();

    private final DefaultTableModel userModel;
    private final DefaultTableModel pemasokModel;
    private final JTextField txtUser = new JTextField(12);
    private final JPasswordField txtPass = new JPasswordField(12);
    private final JTextField txtNama = new JTextField(16);
    private final JComboBox<String> cmbRole = new JComboBox<>(new String[]{"KASIR", "ADMIN_GUDANG", "PEMASOK", "PEMILIK"});
    private final JComboBox<Pemasok> cmbLinkPemasok = new JComboBox<>();

    public PenggunaPanel() {
        setLayout(new BorderLayout(0, 12));
        setBackground(Theme.BG_LIGHT);
        setBorder(new EmptyBorder(18, 20, 18, 20));

        add(Theme.createPageHeader("Manajemen Pengguna (4 Aktor) & 12 Pemasok Tetap",
                "Kelola akun Pemilik, Admin Gudang, Kasir, dan Pemasok serta daftar distributor tetap Toko Sinar Mart."),
                BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();

        // Tab 1: Pengguna
        JPanel t1 = Theme.createCardPanel();
        t1.setLayout(new BorderLayout(0, 10));

        JPanel form = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        form.setOpaque(false);
        form.add(new JLabel("Username:")); form.add(txtUser);
        form.add(new JLabel("Password:")); form.add(txtPass);
        form.add(new JLabel("Nama:")); form.add(txtNama);
        form.add(new JLabel("Role:")); form.add(cmbRole);
        form.add(new JLabel("Pemasok (jika role PEMASOK):")); form.add(cmbLinkPemasok);
        JButton btnAdd = Theme.createButton("+ Tambah Akun", Theme.PRIMARY);
        btnAdd.addActionListener(e -> tambahPengguna());
        form.add(btnAdd);

        userModel = new DefaultTableModel(new String[]{"ID", "Username", "Nama Lengkap", "Role", "Pemasok ID", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable tblUser = new JTable(userModel);
        Theme.styleTable(tblUser);
        t1.add(form, BorderLayout.NORTH);
        t1.add(new JScrollPane(tblUser), BorderLayout.CENTER);

        // Tab 2: 12 Pemasok Tetap
        JPanel t2 = Theme.createCardPanel();
        t2.setLayout(new BorderLayout());
        pemasokModel = new DefaultTableModel(new String[]{"Kode", "Nama Pemasok", "Kontak", "Telepon", "Kategori Produk", "Alamat"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable tblPem = new JTable(pemasokModel);
        Theme.styleTable(tblPem);
        t2.add(new JScrollPane(tblPem), BorderLayout.CENTER);

        tabs.addTab("1. Akun Pengguna (4 Aktor)", t1);
        tabs.addTab("2. Daftar 12 Pemasok Tetap", t2);
        add(tabs, BorderLayout.CENTER);
    }

    public void refreshData() {
        try {
            userModel.setRowCount(0);
            for (Pengguna u : authService.getAllUsers()) {
                userModel.addRow(new Object[]{
                        u.getId(), u.getUsername(), u.getNamaLengkap(), u.getRoleDisplayName(),
                        u.getPemasokId() == null ? "-" : u.getPemasokId(),
                        u.isAktif() ? "AKTIF" : "NONAKTIF"
                });
            }

            pemasokModel.setRowCount(0);
            cmbLinkPemasok.removeAllItems();
            for (Pemasok p : pemasokDAO.findAll(false)) {
                cmbLinkPemasok.addItem(p);
                pemasokModel.addRow(new Object[]{
                        p.getKodePemasok(), p.getNamaPemasok(), p.getKontak(), p.getTelepon(), p.getKategoriProduk(), p.getAlamat()
                });
            }
        } catch (Exception ex) {
            Theme.showError(this, ex.getMessage());
        }
    }

    private void tambahPengguna() {
        try {
            String role = String.valueOf(cmbRole.getSelectedItem());
            Integer pid = null;
            if ("PEMASOK".equals(role)) {
                Pemasok sel = (Pemasok) cmbLinkPemasok.getSelectedItem();
                if (sel != null) pid = sel.getId();
            }
            authService.createUser(txtUser.getText(), new String(txtPass.getPassword()), txtNama.getText(), role, pid);
            Theme.showInfo(this, "Akun pengguna baru berhasil ditambahkan!");
            txtUser.setText("");
            txtPass.setText("");
            txtNama.setText("");
            refreshData();
        } catch (Exception ex) {
            Theme.showError(this, ex.getMessage());
        }
    }
}
