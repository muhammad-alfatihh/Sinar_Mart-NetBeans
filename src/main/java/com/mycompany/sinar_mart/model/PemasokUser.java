package com.mycompany.sinar_mart.model;

import com.mycompany.sinar_mart.config.SessionManager;
import java.util.Collections;
import java.util.List;

/**
 * Aktor Pemasok - Hanya melihat pesanan restok, status penerimaan, dan status utang/lunas miliknya sendiri.
 */
public class PemasokUser extends Pengguna {

    public PemasokUser() {
        setRole("PEMASOK");
    }

    public PemasokUser(int id, String username, String namaLengkap, Integer pemasokId, boolean aktif) {
        super(id, username, namaLengkap, "PEMASOK", pemasokId, aktif);
    }

    @Override
    public List<String> getAllowedModules() {
        return Collections.singletonList(SessionManager.MODUL_PORTAL_PEMASOK);
    }

    @Override
    public String getRoleDisplayName() {
        return "Pemasok";
    }
}
