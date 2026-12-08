package com.mycompany.sinar_mart.model;

import java.util.List;

/**
 * Kelas abstrak induk (Generalization) untuk seluruh aktor sistem Toko Sinar Mart:
 * Pemilik, AdminGudang, Kasir, dan PemasokUser.
 */
public abstract class Pengguna {
    private int id;
    private String username;
    private String namaLengkap;
    private String role;
    private Integer pemasokId;
    private boolean aktif;

    public Pengguna() {
    }

    public Pengguna(int id, String username, String namaLengkap, String role, Integer pemasokId, boolean aktif) {
        this.id = id;
        this.username = username;
        this.namaLengkap = namaLengkap;
        this.role = role;
        this.pemasokId = pemasokId;
        this.aktif = aktif;
    }

    public abstract List<String> getAllowedModules();

    public abstract String getRoleDisplayName();

    public boolean canAccessModule(String moduleId) {
        return getAllowedModules().contains(moduleId);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getNamaLengkap() {
        return namaLengkap;
    }

    public void setNamaLengkap(String namaLengkap) {
        this.namaLengkap = namaLengkap;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public Integer getPemasokId() {
        return pemasokId;
    }

    public void setPemasokId(Integer pemasokId) {
        this.pemasokId = pemasokId;
    }

    public boolean isAktif() {
        return aktif;
    }

    public void setAktif(boolean aktif) {
        this.aktif = aktif;
    }

    @Override
    public String toString() {
        return namaLengkap + " (" + getRoleDisplayName() + ")";
    }
}
