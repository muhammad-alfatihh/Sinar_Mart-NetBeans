package com.mycompany.sinar_mart.model;

import com.mycompany.sinar_mart.config.SessionManager;
import java.util.Arrays;
import java.util.List;

/**
 * Aktor Pemilik (Owner / Superadmin) - Akses penuh ke seluruh modul dan laporan.
 */
public class Pemilik extends Pengguna {

    public Pemilik() {
        setRole("PEMILIK");
    }

    public Pemilik(int id, String username, String namaLengkap, boolean aktif) {
        super(id, username, namaLengkap, "PEMILIK", null, aktif);
    }

    @Override
    public List<String> getAllowedModules() {
        return Arrays.asList(
                SessionManager.MODUL_DASHBOARD,
                SessionManager.MODUL_BARANG,
                SessionManager.MODUL_PENGADAAN,
                SessionManager.MODUL_KASIR,
                SessionManager.MODUL_SHIFT,
                SessionManager.MODUL_TRANSAKSI_STATUS,
                SessionManager.MODUL_RETUR,
                SessionManager.MODUL_LAPORAN,
                SessionManager.MODUL_PENGGUNA
        );
    }

    @Override
    public String getRoleDisplayName() {
        return "Pemilik (Owner)";
    }
}
