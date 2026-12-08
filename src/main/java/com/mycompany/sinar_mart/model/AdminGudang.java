package com.mycompany.sinar_mart.model;

import com.mycompany.sinar_mart.config.SessionManager;
import java.util.Arrays;
import java.util.List;

/**
 * Aktor Admin Gudang - Mengelola master barang, stok, monitoring stok minimum, dan pengadaan PO.
 */
public class AdminGudang extends Pengguna {

    public AdminGudang() {
        setRole("ADMIN_GUDANG");
    }

    public AdminGudang(int id, String username, String namaLengkap, boolean aktif) {
        super(id, username, namaLengkap, "ADMIN_GUDANG", null, aktif);
    }

    @Override
    public List<String> getAllowedModules() {
        return Arrays.asList(
                SessionManager.MODUL_DASHBOARD,
                SessionManager.MODUL_BARANG,
                SessionManager.MODUL_PENGADAAN
        );
    }

    @Override
    public String getRoleDisplayName() {
        return "Admin Gudang";
    }
}
