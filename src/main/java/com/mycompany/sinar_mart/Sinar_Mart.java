package com.mycompany.sinar_mart;

import com.mycompany.sinar_mart.ui.LoginFrame;
import com.mycompany.sinar_mart.ui.Theme;
import javax.swing.SwingUtilities;

/**
 * Titik masuk utama Aplikasi Kasir Terintegrasi Toko Sinar Mart (NetBeans Java Swing + MySQL Laragon).
 */
public class Sinar_Mart {
    public static void main(String[] args) {
        Theme.applyGlobalLookAndFeel();
        SwingUtilities.invokeLater(() -> {
            LoginFrame loginFrame = new LoginFrame();
            loginFrame.setVisible(true);
        });
    }
}
