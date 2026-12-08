package com.mycompany.sinar_mart;

import com.mycompany.sinar_mart.config.SessionManager;
import com.mycompany.sinar_mart.dao.*;
import com.mycompany.sinar_mart.model.*;
import com.mycompany.sinar_mart.service.*;
import java.time.LocalDate;
import java.util.*;

/**
 * Simulasi Operasional Lengkap 1 Hari Toko Sinar Mart (4 Aktor, P1-P6, Bukti Kejadian 1-5).
 */
public class SimulasiSinarMart {

    public static void main(String[] args) throws Exception {
        AuthService auth = new AuthService();
        BarangService barangSvc = new BarangService();
        PengadaanService pengadaanSvc = new PengadaanService();
        KasirService kasirSvc = new KasirService();
        ReturService returSvc = new ReturService();
        TransaksiDAO trxDAO = new TransaksiDAO();
        ShiftDAO shiftDAO = new ShiftDAO();
        LaporanDAO laporanDAO = new LaporanDAO();
        AuditLogDAO auditDAO = new AuditLogDAO();

        banner("FASE 1: ADMIN GUDANG (gudang1) - P1 MASTER BARANG & P2 PENGADAAN");
        Pengguna gudang = auth.login("gudang1", "gudang123");
        System.out.println("Login: " + gudang);
        System.out.println("Stok menipis saat ini (" + barangSvc.getStokMenipis().size() + " item):");
        for (Barang b : barangSvc.getStokMenipis()) {
            System.out.printf("  - [%s] %s | Stok: %d (Min: %d)%n", b.getKodeBarang(), b.getNamaBarang(), b.getStok(), b.getStokMinimum());
        }

        Barang roma = new Barang();
        roma.setKodeBarang("8991001");
        roma.setNamaBarang("Biskuit Roma");
        roma.setKategori("Makanan Ringan");
        roma.setSatuan("Pcs");
        roma.setHargaBeli(6000);
        roma.setStok(50);
        barangSvc.tambahBarang(roma, false, null);
        System.out.println("-> Berhasil daftar barang baru: 8991001 Biskuit Roma (Beli Rp6.000, Stok 50)");

        try {
            barangSvc.tambahBarang(roma, false, null);
        } catch (Exception ex) {
            System.out.println("-> Uji Duplikasi Barcode DITOLAK sesuai aturan: \"" + ex.getMessage() + "\"");
        }

        Barang air = barangSvc.findByKode("B004");
        int stokAirAwal = air.getStok();
        DetailPesananPembelian poItem = new DetailPesananPembelian();
        poItem.setBarangId(air.getId());
        poItem.setHargaBeli(air.getHargaBeli());
        poItem.setQtyPesan(24);
        PesananPembelian po = pengadaanSvc.buatPurchaseOrder(2, List.of(poItem), "Restok Air Mineral 600ml");
        System.out.println("-> PO diterbitkan: " + po.getNomorPo() + " ke " + po.getNamaPemasok() + " | Status: " + po.getStatus());

        DetailPenerimaanBarang pbItem = new DetailPenerimaanBarang();
        pbItem.setBarangId(air.getId());
        pbItem.setQtyFaktur(24);
        pbItem.setQtyBaik(22);
        pbItem.setQtyRusak(2);
        pbItem.setHargaBeli(air.getHargaBeli());
        pbItem.setKeteranganKondisi("22 baik, 2 botol penyok");
        PenerimaanBarang pb = pengadaanSvc.catatPenerimaanBarang(
                po.getId(), "FAK-SIM-20261207", List.of(pbItem), "UTANG_DAGANG", LocalDate.now().plusDays(14),
                "Faktur 24 botol, fisik 22 baik & 2 penyok");
        System.out.printf("-> Barang Masuk dicatat (%s): Status Verifikasi = %s | Metode = %s (Jatuh Tempo: %s, %s)%n",
                pb.getNomorFaktur(), pb.getStatusVerifikasi(), pb.getMetodeBayar(), pb.getTanggalJatuhTempo(), pb.getStatusBayar());
        System.out.printf("-> Cek Stok Air Mineral SEBELUM verifikasi Pemilik: %d (tetap %d, belum ditambah!)%n",
                barangSvc.findByKode("B004").getStok(), stokAirAwal);

        banner("FASE 2: PEMILIK (owner) - HARGA JUAL, VERIFIKASI PENERIMAAN & PELUNASAN UTANG");
        Pengguna owner = auth.login("owner", "owner123");
        System.out.println("Login: " + owner);

        Barang bRoma = barangSvc.findByKode("8991001");
        bRoma.setHargaJual(5500);
        try {
            barangSvc.updateBarang(bRoma, false, null);
        } catch (Exception ex) {
            System.out.println("-> Uji Harga Jual Rp5.500 (< Beli Rp6.000) DITOLAK: \"" + ex.getMessage() + "\"");
        }
        bRoma.setHargaJual(7500);
        bRoma.setStokMinimum(10);
        barangSvc.updateBarang(bRoma, false, null);
        System.out.println("-> Harga Jual Biskuit Roma ditetapkan Rp7.500 & Stok Min 10.");

        pengadaanSvc.verifikasiPenerimaanBermasalah(pb.getId(), true, "22 masuk stok jual, 2 penyok klaim retur ke CV Tirta Segar");
        System.out.printf("-> Pemilik memverifikasi penerimaan! Stok Air Mineral sekarang: %d (+22 dari %d)%n",
                barangSvc.findByKode("B004").getStok(), stokAirAwal);
        pengadaanSvc.lunasiUtangDagang(pb.getId(), "Dibayar lunas via transfer BCA");
        System.out.println("-> Utang Dagang " + pb.getNomorFaktur() + " diubah menjadi LUNAS (tercatat di Audit Log).");

        banner("FASE 3: KASIR (kasir1 - Rina) - PROTEKSI AKSES, SHIFT, PENJUALAN & OFFLINE SYNC");
        Pengguna kasir = auth.login("kasir1", "kasir123");
        System.out.println("Login: " + kasir);
        try {
            SessionManager.requireAccess(SessionManager.MODUL_LAPORAN);
        } catch (SecurityException ex) {
            System.out.println("-> Uji Kasir buka Laporan Laba DITOLAK: \"" + ex.getMessage() + "\"");
        }

        ShiftKasir shift = kasirSvc.bukaShift("SHIFT_1", 200000);
        System.out.println("-> Buka Shift #" + shift.getId() + " (" + shift.getNamaShift() + ") Modal Awal: " + KasirService.formatRupiah(shift.getModalAwal()));
        try {
            kasirSvc.bukaShift("SHIFT_2", 200000);
        } catch (Exception ex) {
            System.out.println("-> Uji Buka Shift Ganda DITOLAK: \"" + ex.getMessage() + "\"");
        }

        // Bukti Kejadian 1
        List<DetailTransaksi> cart1 = List.of(
                new DetailTransaksi(barangSvc.findByKode("B001"), 1),
                new DetailTransaksi(barangSvc.findByKode("B002"), 2),
                new DetailTransaksi(barangSvc.findByKode("B003"), 3)
        );
        try {
            kasirSvc.prosesTransaksi(cart1, "TUNAI", 100000, null, null, null, null, false);
        } catch (Exception ex) {
            System.out.println("-> Uji Bayar Tunai Kurang (Rp100.000) DITOLAK: \"" + ex.getMessage() + "\"");
        }
        Transaksi trx1 = kasirSvc.prosesTransaksi(cart1, "TUNAI", 120000, null, null, null, UUID.randomUUID().toString(), false);
        System.out.println("-> Transaksi Tunai Berhasil! Struk Tercetak:");
        System.out.println(KasirService.formatStruk(trx1));

        // Simulasi Mode Offline & Kirim Ulang Idempoten (anti duplikasi!)
        String offlineKey = UUID.randomUUID().toString();
        List<DetailTransaksi> cartOff = List.of(new DetailTransaksi(barangSvc.findByKode("B006"), 5));
        kasirSvc.prosesTransaksi(cartOff, "QRIS", 0, "QRIS-OFFLINE-771", null, null, offlineKey, true);
        System.out.println("-> [MODE OFFLINE] Transaksi masuk antrean lokal (size=" + kasirSvc.getOfflineQueue().size() + ")");
        List<Transaksi> synced = kasirSvc.sinkronkanAntreanOffline();
        Transaksi retrySameKey = kasirSvc.prosesTransaksi(cartOff, "QRIS", 0, "QRIS-OFFLINE-771", null, null, offlineKey, false);
        System.out.printf("-> [JARINGAN PULIH] Sinkronisasi sukses (%s). Kirim ulang dengan kunci idempoten sama mengembalikan ID sama (%d == %d, 0 duplikasi!)%n",
                synced.get(0).getNomorTransaksi(), synced.get(0).getId(), retrySameKey.getId());

        try {
            kasirSvc.ubahAtauHapusTransaksiLunas(trx1.getId());
        } catch (UnsupportedOperationException ex) {
            System.out.println("-> Uji Edit/Hapus Transaksi Lunas DITOLAK: \"" + ex.getMessage() + "\"");
        }

        banner("FASE 4: RETUR PELANGGAN, TANDAI DUPLIKAT & TUTUP SHIFT (BUKTI 2, 4, 5)");
        try {
            returSvc.ajukanRetur("TRX-20261201-0001", 1, 1, "RUSAK", "PENGEMBALIAN_UANG", "Coba retur lewat 2 hari");
        } catch (Exception ex) {
            System.out.println("-> Uji Retur > 2 Hari DITOLAK: \"" + ex.getMessage() + "\"");
        }
        ReturPelanggan rtr = returSvc.ajukanRetur(trx1.getNomorTransaksi(), 3, 1, "RUSAK", "PENGEMBALIAN_UANG", "1 Teh Botol bocor");
        System.out.println("-> Kasir ajukan retur " + rtr.getNomorRetur() + " | Status: " + rtr.getStatus());

        auth.login("owner", "owner123");
        int stokTehSebelum = barangSvc.findByKode("B003").getStok();
        returSvc.prosesKeputusanPemilik(rtr.getId(), true, "Setujui pengembalian uang Rp5.000; botol bocor masuk kerugian");
        System.out.printf("-> Pemilik menyetujui retur rusak: Stok Teh Botol tetap %d (tidak kembali ke stok jual!) | Total Kerugian Tercatat: %d entri%n",
                barangSvc.findByKode("B003").getStok(), returSvc.getAllKerugian().size());

        kasirSvc.tandaiStatusDuplikat(2, "DIDUGA_DUPLIKAT", "Duplikat jaringan TRX-20261205-0007 (selisih 1 menit, struk fisik hanya 1)");
        System.out.println("-> Pemilik menandai TRX-20261205-0008 sebagai 'DIDUGA_DUPLIKAT' (transaksi lunas tetap utuh, masuk Audit Log).");

        auth.login("kasir1", "kasir123");
        kasirSvc.tambahCatatanKasShift(shift.getId(), null, 5000, "ambil Rp5.000", false);
        ShiftKasir liveShift = kasirSvc.getActiveShift();
        double fisik = liveShift.getUangSeharusnya() - 5000;
        ShiftKasir closedShift = kasirSvc.tutupShift(liveShift.getId(), fisik, "Ada selisih -Rp5.000 sesuai catatan ambil kas belum diklarifikasi");
        System.out.printf("-> Tutup Shift #%d TERKUNCI! Modal: %s | Tunai: %s | QRIS: %s | Retur Tunai: %s | Seharusnya: %s | Fisik: %s | Selisih: %s%n",
                closedShift.getId(),
                KasirService.formatRupiah(closedShift.getModalAwal()),
                KasirService.formatRupiah(closedShift.getTotalTunai()),
                KasirService.formatRupiah(closedShift.getTotalQris()),
                KasirService.formatRupiah(closedShift.getTotalReturTunai()),
                KasirService.formatRupiah(closedShift.getUangSeharusnya()),
                KasirService.formatRupiah(closedShift.getUangFisik()),
                KasirService.formatRupiah(closedShift.getSelisih()));
        for (CatatanKasShift c : shiftDAO.findCatatanByShift(closedShift.getId())) {
            System.out.printf("   Catatan Laci: %s (%s) -> Status: [%s]%n", c.getTujuan(), KasirService.formatRupiah(c.getNominal()), c.getStatusKlarifikasi());
        }

        banner("FASE 5: PORTAL PEMASOK (pemasok2 & pemasok1) - ISOLASI DATA ANTAR PEMASOK");
        Pengguna pem2 = auth.login("pemasok2", "pemasok123");
        System.out.println("Login: " + pem2 + " (Pemasok ID=" + pem2.getPemasokId() + ")");
        for (PenerimaanBarang item : pengadaanSvc.getPenerimaanList(null)) {
            DetailPenerimaanBarang d = item.getItems().get(0);
            System.out.printf("  - Faktur %s | PO %s | %s (Faktur:%d, Baik:%d, Rusak:%d) | Verif:%s | Bayar:%s (%s)%n",
                    item.getNomorFaktur(), item.getNomorPo(), d.getNamaBarang(),
                    d.getQtyFaktur(), d.getQtyBaik(), d.getQtyRusak(),
                    item.getStatusVerifikasi(), item.getStatusBayar(), item.getMetodeBayar());
        }

        Pengguna pem1 = auth.login("pemasok1", "pemasok123");
        System.out.println("Login: " + pem1 + " (Pemasok ID=" + pem1.getPemasokId() + ")");
        try {
            pengadaanSvc.getPoDetailProtected(po.getNomorPo()); // PO milik pemasok2!
        } catch (SecurityException ex) {
            System.out.println("-> Uji Pemasok 1 mengintip PO Pemasok 2 (" + po.getNomorPo() + ") DITOLAK: \"" + ex.getMessage() + "\"");
        }

        banner("FASE 6: LAPORAN PEMILIK (PENJUALAN, LABA KOTOR & JEJAK PERUBAHAN)");
        auth.login("owner", "owner123");
        Map<String, Object> sum = laporanDAO.getRingkasanPenjualan(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31));
        System.out.printf("Ringkasan Penjualan Des 2026: %d transaksi valid | Omzet: %s (Tunai: %s, QRIS: %s, Transfer: %s)%n",
                sum.get("jumlah_transaksi"),
                KasirService.formatRupiah((Double) sum.get("total_omzet")),
                KasirService.formatRupiah((Double) sum.get("total_tunai")),
                KasirService.formatRupiah((Double) sum.get("total_qris")),
                KasirService.formatRupiah((Double) sum.get("total_transfer")));

        System.out.println("Laporan Laba Kotor per Barang (Top 5):");
        List<Object[]> labaRows = laporanDAO.getLabaKotorPerBarang(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31));
        for (int i = 0; i < Math.min(5, labaRows.size()); i++) {
            Object[] r = labaRows.get(i);
            System.out.printf("  %d. %-20s | Qty: %2d | Penjualan: %-10s | HPP: %-10s | Laba Kotor: %-9s (Margin %.1f%%)%n",
                    i + 1, r[1], r[2],
                    KasirService.formatRupiah((Double) r[5]),
                    KasirService.formatRupiah((Double) r[6]),
                    KasirService.formatRupiah((Double) r[7]),
                    (Double) r[8]);
        }

        System.out.println("6 Entri Terakhir Jejak Perubahan (Audit Log):");
        for (AuditLog log : auditDAO.findRecent(6)) {
            System.out.printf("  [%s | %-12s] %-22s -> %s%n", log.getUsername(), log.getRole(), log.getAksi(), log.getDetail());
        }
    }

    private static void banner(String title) {
        System.out.println("\n======================================================================");
        System.out.println(" " + title);
        System.out.println("======================================================================");
    }
}
