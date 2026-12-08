package com.mycompany.sinar_mart.model;

import com.mycompany.sinar_mart.config.SessionManager;
import java.util.Arrays;
import java.util.List;

/**
 * Aktor Kasir - Hanya transaksi penjualan, retur pelanggan, dan buka/tutup shift kasir.
 */
public class Kasir extends Pengguna {

    public Kasir() {
        setRole("KASIR");
    }

    public Kasir(int id, String username, String namaLengkap, boolean aktif) {
        super(id, username, namaLengkap, "KASIR", null, aktif);
    }

    @Override
    public List<String> getAllowedModules() {
        return Arrays.asList(
                SessionManager.MODUL_DASHBOARD,
                SessionManager.MODUL_KASIR,
                SessionManager.MODUL_SHIFT,
                SessionManager.MODUL_RETUR
        );
    }

    @Override
    public String getRoleDisplayName() {
        return "Kasir";
    }
}
