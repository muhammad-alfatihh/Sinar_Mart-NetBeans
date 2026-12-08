package com.mycompany.sinar_mart.service;

import com.mycompany.sinar_mart.config.SessionManager;
import com.mycompany.sinar_mart.dao.AuditLogDAO;
import com.mycompany.sinar_mart.dao.BarangDAO;
import com.mycompany.sinar_mart.model.Barang;
import com.mycompany.sinar_mart.model.Pengguna;
import java.sql.SQLException;
import java.util.List;

/**
 * Service Pengelolaan Data Barang & Harga (P1, Aturan 1 & 8, Skenario 5-9).
 */
public class BarangService {

    private final BarangDAO barangDAO = new BarangDAO();
    private final AuditLogDAO auditLogDAO = new AuditLogDAO();

    public List<Barang> getAllBarang(boolean includeInactive) throws SQLException {
        return barangDAO.findAll(includeInactive);
    }

    public List<Barang> searchActiveBarang(String keyword) throws SQLException {
        return barangDAO.searchActive(keyword == null ? "" : keyword.trim());
    }

    public List<Barang> getStokMenipis() throws SQLException {
        return barangDAO.findStokMenipis();
    }

    public Barang findByKode(String kode) throws SQLException {
        return barangDAO.findByKode(kode == null ? "" : kode.trim());
    }

    /**
     * Pendaftaran barang baru (Admin Gudang / Pemilik) - Skenario 5 & 6.
     */
    public int tambahBarang(Barang b, boolean otorisasiHargaRendah, String alasanOtorisasi) throws SQLException {
        SessionManager.requireAccess(SessionManager.MODUL_BARANG);
        Pengguna user = SessionManager.getCurrentUser();

        if (b.getKodeBarang() == null || b.getKodeBarang().isBlank()) {
            throw new IllegalArgumentException("Kode barcode wajib diisi.");
        }
        if (b.getNamaBarang() == null || b.getNamaBarang().isBlank()) {
            throw new IllegalArgumentException("Nama barang wajib diisi.");
        }
        if (b.getHargaBeli() < 0 || b.getStok() < 0 || b.getStokMinimum() < 0) {
            throw new IllegalArgumentException("Harga dan stok tidak boleh bernilai negatif.");
        }

        // Skenario 6: Validasi pencegahan duplikasi barcode
        if (barangDAO.existsByKode(b.getKodeBarang().trim(), null)) {
            throw new IllegalArgumentException("Kode barcode sudah digunakan");
        }

        b.setKodeBarang(b.getKodeBarang().trim());
        b.setNamaBarang(b.getNamaBarang().trim());

        // Jika Admin Gudang mendaftar barang baru tanpa hak penetapan harga jual:
        if ("ADMIN_GUDANG".equals(user.getRole())) {
            if (b.getHargaJual() <= 0) {
                // Default awal sama dengan harga beli agar langsung dapat dipindai bila diuji (Skenario 5),
                // kemudian Pemilik menetapkan harga jual resmi & stok minimum (Skenario 7).
                b.setHargaJual(b.getHargaBeli());
            } else if (b.getHargaJual() < b.getHargaBeli()) {
                throw new IllegalArgumentException(
                        "Harga jual tidak boleh lebih rendah dari harga beli kecuali disetujui Pemilik.");
            }
            if (b.getStokMinimum() <= 0) {
                b.setStokMinimum(10);
            }
            b.setOtorisasiHargaRendah(false);
            b.setAlasanOtorisasiHarga(null);
        } else {
            // Pemilik: validasi Aturan 1
            validasiHargaJualPemilik(b.getHargaBeli(), b.getHargaJual(), otorisasiHargaRendah, alasanOtorisasi);
            b.setOtorisasiHargaRendah(b.getHargaJual() < b.getHargaBeli() && otorisasiHargaRendah);
            b.setAlasanOtorisasiHarga(b.isOtorisasiHargaRendah() ? alasanOtorisasi.trim() : null);
        }

        b.setAktif(true);
        int id = barangDAO.insert(b);
        auditLogDAO.record(user, "TAMBAH_BARANG", "BARANG", b.getKodeBarang(),
                String.format("Barang baru '%s' (Barcode: %s, Beli: %.0f, Jual: %.0f, Stok: %d, StokMin: %d)",
                        b.getNamaBarang(), b.getKodeBarang(), b.getHargaBeli(), b.getHargaJual(), b.getStok(), b.getStokMinimum()));
        return id;
    }

    /**
     * Pembaruan barang (Admin Gudang hanya data deskripsi/harga beli; Pemilik bisa ubah harga jual & stok min) - Skenario 7 & 8.
     */
    public void updateBarang(Barang updated, boolean otorisasiHargaRendah, String alasanOtorisasi) throws SQLException {
        SessionManager.requireAccess(SessionManager.MODUL_BARANG);
        Pengguna user = SessionManager.getCurrentUser();

        Barang existing = barangDAO.findById(updated.getId());
        if (existing == null) {
            throw new IllegalArgumentException("Data barang tidak ditemukan.");
        }
        if (barangDAO.existsByKode(updated.getKodeBarang().trim(), updated.getId())) {
            throw new IllegalArgumentException("Kode barcode sudah digunakan");
        }

        boolean isPemilik = "PEMILIK".equals(user.getRole());

        if (!isPemilik) {
            // Admin Gudang tidak berwenang mengubah harga jual / stok minimum (Aturan 1 & P1b)
            if (Double.compare(updated.getHargaJual(), existing.getHargaJual()) != 0
                    || updated.getStokMinimum() != existing.getStokMinimum()) {
                throw new SecurityException("Hanya Pemilik yang berwenang menetapkan atau mengubah harga jual dan batas stok minimum.");
            }
        } else {
            validasiHargaJualPemilik(updated.getHargaBeli(), updated.getHargaJual(), otorisasiHargaRendah, alasanOtorisasi);
            updated.setOtorisasiHargaRendah(updated.getHargaJual() < updated.getHargaBeli() && otorisasiHargaRendah);
            updated.setAlasanOtorisasiHarga(updated.isOtorisasiHargaRendah() ? alasanOtorisasi.trim() : null);
        }

        double oldHargaJual = existing.getHargaJual();
        int oldStokMin = existing.getStokMinimum();

        barangDAO.update(updated);

        StringBuilder detail = new StringBuilder();
        detail.append("Update barang ").append(updated.getKodeBarang()).append(" (").append(updated.getNamaBarang()).append(").");
        if (Double.compare(oldHargaJual, updated.getHargaJual()) != 0) {
            detail.append(String.format(" Harga Jual: %.0f -> %.0f (transaksi lama tidak berubah).", oldHargaJual, updated.getHargaJual()));
        }
        if (oldStokMin != updated.getStokMinimum()) {
            detail.append(String.format(" Stok Min: %d -> %d.", oldStokMin, updated.getStokMinimum()));
        }
        if (updated.isOtorisasiHargaRendah()) {
            detail.append(" [Otorisasi Khusus Harga < Beli: ").append(updated.getAlasanOtorisasiHarga()).append("]");
        }
        auditLogDAO.record(user, "UBAH_BARANG", "BARANG", updated.getKodeBarang(), detail.toString());
    }

    /**
     * Soft delete / penonaktifan atau pengaktifan kembali barang (P1d, Skenario 8).
     * Barang tidak pernah dihapus permanen agar riwayat transaksi tetap utuh.
     */
    public void setStatusAktifBarang(int barangId, boolean aktif) throws SQLException {
        SessionManager.requireAccess(SessionManager.MODUL_BARANG);
        Pengguna user = SessionManager.getCurrentUser();
        if (!"PEMILIK".equals(user.getRole())) {
            throw new SecurityException("Hanya Pemilik yang berwenang menonaktifkan atau mengaktifkan barang.");
        }
        Barang b = barangDAO.findById(barangId);
        if (b == null) {
            throw new IllegalArgumentException("Barang tidak ditemukan.");
        }
        barangDAO.setAktif(barangId, aktif);
        auditLogDAO.record(user, aktif ? "AKTIFKAN_BARANG" : "NONAKTIFKAN_BARANG", "BARANG", b.getKodeBarang(),
                "Status barang '" + b.getNamaBarang() + "' diubah menjadi " + (aktif ? "AKTIF" : "NONAKTIF (soft delete)"));
    }

    private void validasiHargaJualPemilik(double hargaBeli, double hargaJual, boolean otorisasiKhusus, String alasan) {
        if (hargaJual < 0) {
            throw new IllegalArgumentException("Harga jual tidak boleh negatif.");
        }
        if (hargaJual < hargaBeli) {
            if (!otorisasiKhusus) {
                throw new IllegalArgumentException(
                        "Harga jual tidak boleh lebih rendah dari harga beli tanpa otorisasi khusus Pemilik!");
            }
            if (alasan == null || alasan.isBlank()) {
                throw new IllegalArgumentException(
                        "Alasan otorisasi khusus wajib diisi saat menetapkan harga jual di bawah harga beli.");
            }
        }
    }
}
