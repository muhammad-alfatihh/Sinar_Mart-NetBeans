package com.mycompany.sinar_mart.ui;

import com.mycompany.sinar_mart.config.DatabaseConfig;
import com.mycompany.sinar_mart.model.Pengguna;
import com.mycompany.sinar_mart.service.AuthService;
import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/**
 * Layar Login Multi-User untuk 4 Aktor: Pemilik, Admin Gudang, Kasir, dan Pemasok.
 */
public class LoginFrame extends JFrame {

    private final AuthService authService = new AuthService();
    private final JTextField txtUsername = new JTextField(20);
    private final JPasswordField txtPassword = new JPasswordField(20);
    private final JLabel lblDbStatus = new JLabel();

    public LoginFrame() {
        setTitle("Login - Sistem Aplikasi Kasir Terintegrasi Toko Sinar Mart");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(860, 520);
        setLocationRelativeTo(null);
        setResizable(false);
        initUI();
        checkDbStatus();
    }

    private void initUI() {
        JPanel root = new JPanel(new GridLayout(1, 2));

        // Panel Kiri: Branding & Informasi Akun Uji
        JPanel left = new JPanel(new BorderLayout(0, 16));
        left.setBackground(Theme.SIDEBAR_BG);
        left.setBorder(new EmptyBorder(36, 32, 32, 32));

        JPanel brandBox = new JPanel();
        brandBox.setOpaque(false);
        brandBox.setLayout(new BoxLayout(brandBox, BoxLayout.Y_AXIS));

        JLabel lblBrand = new JLabel("TOKO SINAR MART");
        lblBrand.setFont(new Font("Segoe UI", Font.BOLD, 28));
        lblBrand.setForeground(new Color(45, 212, 191));

        JLabel lblSub = new JLabel("<html>Sistem Aplikasi Kasir Terintegrasi<br>Minimarket Keluarga • Jl. Mawar No. 12</html>");
        lblSub.setFont(Theme.FONT_REGULAR);
        lblSub.setForeground(new Color(203, 213, 225));

        brandBox.add(lblBrand);
        brandBox.add(Box.createVerticalStrut(8));
        brandBox.add(lblSub);

        JPanel infoAkun = new JPanel(new BorderLayout());
        infoAkun.setBackground(new Color(30, 41, 59));
        infoAkun.setBorder(new EmptyBorder(14, 14, 14, 14));
        JLabel lblAkun = new JLabel("<html><div style='color:#e2e8f0;font-family:Segoe UI;'>"
                + "<b style='color:#5eead4;'>4 Aktor & Akun Uji Default:</b><br><br>"
                + "• <b>Pemilik</b>: <code>owner</code> / <code>owner123</code><br>"
                + "• <b>Admin Gudang</b>: <code>gudang1</code> / <code>gudang123</code><br>"
                + "• <b>Kasir</b>: <code>kasir1</code> / <code>kasir123</code> (Rina)<br>"
                + "• <b>Pemasok 1</b>: <code>pemasok1</code> / <code>pemasok123</code><br>"
                + "• <b>Pemasok 2</b>: <code>pemasok2</code> / <code>pemasok123</code>"
                + "</div></html>");
        infoAkun.add(lblAkun, BorderLayout.CENTER);

        lblDbStatus.setFont(Theme.FONT_SMALL);

        left.add(brandBox, BorderLayout.NORTH);
        left.add(infoAkun, BorderLayout.CENTER);
        left.add(lblDbStatus, BorderLayout.SOUTH);

        // Panel Kanan: Form Login
        JPanel right = new JPanel(new GridBagLayout());
        right.setBackground(Color.WHITE);
        right.setBorder(new EmptyBorder(36, 40, 36, 40));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(6, 0, 6, 0);
        gbc.gridx = 0;
        gbc.weightx = 1.0;

        JLabel lblHeading = new JLabel("Masuk ke Sistem");
        lblHeading.setFont(new Font("Segoe UI", Font.BOLD, 24));
        lblHeading.setForeground(Theme.TEXT_DARK);
        gbc.gridy = 0;
        right.add(lblHeading, gbc);

        JLabel lblDesc = new JLabel("Masukkan kredensial akun sesuai peran Anda.");
        lblDesc.setFont(Theme.FONT_SMALL);
        lblDesc.setForeground(Theme.TEXT_MUTED);
        gbc.gridy = 1;
        gbc.insets = new Insets(0, 0, 18, 0);
        right.add(lblDesc, gbc);

        gbc.insets = new Insets(6, 0, 4, 0);
        gbc.gridy = 2;
        JLabel lUser = new JLabel("Username");
        lUser.setFont(Theme.FONT_BOLD);
        right.add(lUser, gbc);

        gbc.gridy = 3;
        txtUsername.setPreferredSize(new Dimension(280, 36));
        right.add(txtUsername, gbc);

        gbc.gridy = 4;
        JLabel lPass = new JLabel("Password");
        lPass.setFont(Theme.FONT_BOLD);
        right.add(lPass, gbc);

        gbc.gridy = 5;
        txtPassword.setPreferredSize(new Dimension(280, 36));
        right.add(txtPassword, gbc);

        JButton btnLogin = Theme.createButton("MASUK", Theme.PRIMARY);
        btnLogin.setPreferredSize(new Dimension(280, 40));
        gbc.gridy = 6;
        gbc.insets = new Insets(18, 0, 8, 0);
        right.add(btnLogin, gbc);

        // Quick-fill buttons untuk memudahkan pengujian 4 aktor saat ujian
        JPanel quickPanel = new JPanel(new GridLayout(2, 2, 6, 6));
        quickPanel.setOpaque(false);
        JButton qOwner = Theme.createSecondaryButton("Isi Pemilik");
        JButton qGudang = Theme.createSecondaryButton("Isi Admin Gudang");
        JButton qKasir = Theme.createSecondaryButton("Isi Kasir");
        JButton qPemasok = Theme.createSecondaryButton("Isi Pemasok");
        qOwner.addActionListener(e -> fill("owner", "owner123"));
        qGudang.addActionListener(e -> fill("gudang1", "gudang123"));
        qKasir.addActionListener(e -> fill("kasir1", "kasir123"));
        qPemasok.addActionListener(e -> fill("pemasok1", "pemasok123"));
        quickPanel.add(qOwner);
        quickPanel.add(qGudang);
        quickPanel.add(qKasir);
        quickPanel.add(qPemasok);

        gbc.gridy = 7;
        gbc.insets = new Insets(10, 0, 0, 0);
        right.add(quickPanel, gbc);

        btnLogin.addActionListener(e -> doLogin());
        txtPassword.addActionListener(e -> doLogin());
        txtUsername.addActionListener(e -> txtPassword.requestFocus());

        root.add(left);
        root.add(right);
        setContentPane(root);
    }

    private void fill(String u, String p) {
        txtUsername.setText(u);
        txtPassword.setText(p);
    }

    private void checkDbStatus() {
        boolean ok = DatabaseConfig.testConnection();
        if (ok) {
            lblDbStatus.setText("● MySQL Laragon Terhubung: " + DatabaseConfig.getDatabaseInfo());
            lblDbStatus.setForeground(new Color(74, 222, 128));
        } else {
            lblDbStatus.setText("● MySQL Belum Terhubung! Pastikan Laragon MySQL aktif.");
            lblDbStatus.setForeground(new Color(248, 113, 113));
        }
    }

    private void doLogin() {
        try {
            Pengguna user = authService.login(txtUsername.getText(), new String(txtPassword.getPassword()));
            dispose();
            MainFrame main = new MainFrame(user);
            main.setVisible(true);
        } catch (Exception ex) {
            Theme.showError(this, ex.getMessage());
        }
    }
}
