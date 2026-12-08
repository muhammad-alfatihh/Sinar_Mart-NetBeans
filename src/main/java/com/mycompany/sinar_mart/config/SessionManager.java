package com.mycompany.sinar_mart.config;

import com.mycompany.sinar_mart.model.Pengguna;
import com.mycompany.sinar_mart.model.ShiftKasir;

/**
 * Mengelola sesi pengguna yang sedang login, shift aktif, dan otorisasi akses modul (Aturan 10).
 */
public class SessionManager {

    public static final String ACCESS_DENIED_MESSAGE =
            "Akses Ditolak: Anda tidak memiliki wewenang untuk membuka modul ini";

    // Konstanta ID Modul
    public static final String MODUL_DASHBOARD = "DASHBOARD";
    public static final String MODUL_BARANG = "BARANG";
    public static final String MODUL_PENGADAAN = "PENGADAAN";
    public static final String MODUL_KASIR = "KASIR";
    public static final String MODUL_SHIFT = "SHIFT";
    public static final String MODUL_TRANSAKSI_STATUS = "TRANSAKSI_STATUS";
    public static final String MODUL_RETUR = "RETUR";
    public static final String MODUL_LAPORAN = "LAPORAN";
    public static final String MODUL_PORTAL_PEMASOK = "PORTAL_PEMASOK";
    public static final String MODUL_PENGGUNA = "PENGGUNA";

    private static Pengguna currentUser;
    private static ShiftKasir activeShift;

    public static Pengguna getCurrentUser() {
        return currentUser;
    }

    public static void setCurrentUser(Pengguna user) {
        currentUser = user;
        activeShift = null;
    }

    public static ShiftKasir getActiveShift() {
        return activeShift;
    }

    public static void setActiveShift(ShiftKasir shift) {
        activeShift = shift;
    }

    public static void logout() {
        currentUser = null;
        activeShift = null;
    }

    public static boolean isLoggedIn() {
        return currentUser != null;
    }

    /**
     * Memeriksa apakah pengguna saat ini berwenang mengakses modul tertentu.
     */
    public static boolean canAccess(String moduleId) {
        if (currentUser == null) {
            return false;
        }
        return currentUser.canAccessModule(moduleId);
    }

    /**
     * Memastikan pengguna berwenang membuka modul; melempar SecurityException jika ditolak.
     */
    public static void requireAccess(String moduleId) {
        if (!canAccess(moduleId)) {
            throw new SecurityException(ACCESS_DENIED_MESSAGE);
        }
    }

    /**
     * Memastikan Pemasok hanya dapat mengakses data miliknya sendiri (Skenario 31).
     */
    public static void requirePemasokOwnership(int targetPemasokId) {
        if (currentUser == null) {
            throw new SecurityException(ACCESS_DENIED_MESSAGE);
        }
        if ("PEMASOK".equals(currentUser.getRole())) {
            Integer myPemasokId = currentUser.getPemasokId();
            if (myPemasokId == null || myPemasokId != targetPemasokId) {
                throw new SecurityException(ACCESS_DENIED_MESSAGE);
            }
        }
    }
}
