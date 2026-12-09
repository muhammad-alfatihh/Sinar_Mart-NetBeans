package com.mycompany.sinar_mart.ui;

import com.mycompany.sinar_mart.config.SessionManager;
import com.mycompany.sinar_mart.model.*;
import com.mycompany.sinar_mart.service.BarangService;
import com.mycompany.sinar_mart.service.KasirService;
import com.mycompany.sinar_mart.service.PengadaanService;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

/**
 * Panel P2: Pengadaan Barang Masuk (Skenario 9, 10, 11, 12, 13 & Bukti Kejadian 3).
 */
public class PengadaanPanel extends JPanel {

    private final PengadaanService pengadaanService = new PengadaanService();
    private final BarangService barangService = new BarangService();
    private final DateTimeFormatter dtFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    // Tab 1: Stok Menipis & Buat PO
    private final DefaultTableModel lowStockModel;
    private final JComboBox<Pemasok> cmbPemasok = new JComboBox<>();
    private final JComboBox<Barang> cmbBarangPo = new JComboBox<>();
    private final JTextField txtQtyPo = new JTextField("24", 6);
    private final JTextField txtCatatanPo = new JTextField(18);
    private final DefaultTableModel poDraftModel;
    private final List<DetailPesananPembelian> poDraftItems = new ArrayList<>();

    // Tab 2: Daftar PO & Catat Barang Masuk
    private final DefaultTableModel poListModel;
    private final JTable tblPoList;
    private List<PesananPembelian> cachedPoList = new ArrayList<>();

    // Tab 3: Penerimaan, Verifikasi Pemilik & Retur Pemasok
    private final DefaultTableModel penerimaanModel;
    private final JTable tblPenerimaan;
    private final DefaultTableModel returPemasokModel;
    private List<PenerimaanBarang> cachedPenerimaan = new ArrayList<>();
    private final JButton btnVerifSetuju = Theme.createButton("Verifikasi & Setujui (Stok Baik Masuk + Retur Rusak)", Theme.SUCCESS);
    private final JButton btnVerifTolak = Theme.createButton("Tolak Penerimaan", Theme.DANGER);
    private final JButton btnLunasiUtang = Theme.createButton("Tandai Utang LUNAS", Theme.INFO);
    private final JTabbedPane tabs = new JTabbedPane();
    private List<Barang> cachedLowStock = new ArrayList<>();

    public PengadaanPanel() {
        setLayout(new BorderLayout(0, 12));
        setBackground(Theme.BG_LIGHT);
        setBorder(new EmptyBorder(18, 20, 18, 20));

        add(Theme.createPageHeader("P2. Pengadaan Barang Masuk & Utang Dagang",
                "Monitoring stok minimum, penerbitan PO, pencatatan barang masuk (baik/rusak), verifikasi Pemilik, dan pelunasan utang pemasok."),
                BorderLayout.NORTH);

        // === TAB 1: STOK MENIPIS & BUAT PO ===
        JPanel tab1 = new JPanel(new BorderLayout(12, 12));
        tab1.setBackground(Theme.BG_LIGHT);
        tab1.setBorder(new EmptyBorder(10, 6, 6, 6));

        lowStockModel = new DefaultTableModel(new String[]{"Barcode", "Nama Barang", "Stok", "Stok Min", "Harga Beli", "Saran Restok"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable tblLow = new JTable(lowStockModel);
        Theme.styleTable(tblLow);
        tblLow.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && tblLow.getSelectedRow() >= 0 && tblLow.getSelectedRow() < cachedLowStock.size()) {
                pilihBarangMenipisKeFormPo(cachedLowStock.get(tblLow.getSelectedRow()));
            }
        });
        JPanel lowCard = Theme.createCardPanel();
        lowCard.setLayout(new BorderLayout(0, 8));
        JPanel lowHead = new JPanel(new BorderLayout());
        lowHead.setOpaque(false);
        JLabel lLow = new JLabel("Peringatan Barang di Bawah / Sama Dengan Stok Minimum (Klik baris untuk pilih ke PO)");
        lLow.setFont(Theme.FONT_SUBTITLE);
        lLow.setForeground(Theme.DANGER);
        JButton btnPilihLow = Theme.createSecondaryButton("Pilih Baris ke Form PO");
        btnPilihLow.addActionListener(e -> {
            int r = tblLow.getSelectedRow();
            if (r >= 0 && r < cachedLowStock.size()) {
                pilihBarangMenipisKeFormPo(cachedLowStock.get(r));
            }
        });
        lowHead.add(lLow, BorderLayout.WEST);
        lowHead.add(btnPilihLow, BorderLayout.EAST);
        lowCard.add(lowHead, BorderLayout.NORTH);
        lowCard.add(new JScrollPane(tblLow), BorderLayout.CENTER);
        lowCard.setPreferredSize(new Dimension(0, 200));

        // Form Buat PO
        JPanel poCard = Theme.createCardPanel();
        poCard.setLayout(new BorderLayout(0, 10));
        JPanel poTop = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        poTop.setOpaque(false);
        poTop.add(new JLabel("Pemasok:"));
        cmbPemasok.setPreferredSize(new Dimension(240, 30));
        poTop.add(cmbPemasok);
        poTop.add(new JLabel("Barang:"));
        cmbBarangPo.setPreferredSize(new Dimension(230, 30));
        poTop.add(cmbBarangPo);
        poTop.add(new JLabel("Qty:"));
        poTop.add(txtQtyPo);
        JButton btnAddItem = Theme.createSecondaryButton("+ Tambah Item PO");
        btnAddItem.addActionListener(e -> addPoDraftItem());
        poTop.add(btnAddItem);

        poDraftModel = new DefaultTableModel(new String[]{"Barcode", "Nama Barang", "Qty Pesan", "Harga Beli", "Subtotal"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable tblDraft = new JTable(poDraftModel);
        Theme.styleTable(tblDraft);

        JPanel poBottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 4));
        poBottom.setOpaque(false);
        poBottom.add(new JLabel("Catatan PO:"));
        poBottom.add(txtCatatanPo);
        JButton btnClearDraft = Theme.createSecondaryButton("Kosongkan");
        btnClearDraft.addActionListener(e -> { poDraftItems.clear(); poDraftModel.setRowCount(0); });
        JButton btnTerbitkanPo = Theme.createButton("Terbitkan Purchase Order (PO)", Theme.PRIMARY);
        btnTerbitkanPo.addActionListener(e -> terbitkanPo());
        poBottom.add(btnClearDraft);
        poBottom.add(btnTerbitkanPo);

        poCard.add(poTop, BorderLayout.NORTH);
        poCard.add(new JScrollPane(tblDraft), BorderLayout.CENTER);
        poCard.add(poBottom, BorderLayout.SOUTH);

        tab1.add(lowCard, BorderLayout.NORTH);
        tab1.add(poCard, BorderLayout.CENTER);

        // === TAB 2: DAFTAR PO & CATAT BARANG MASUK ===
        JPanel tab2 = Theme.createCardPanel();
        tab2.setLayout(new BorderLayout(0, 10));
        poListModel = new DefaultTableModel(new String[]{"ID", "Nomor PO", "Tanggal", "Pemasok", "Item Pesanan", "Total Estimasi", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tblPoList = new JTable(poListModel);
        Theme.styleTable(tblPoList);
        tblPoList.getColumnModel().getColumn(0).setMaxWidth(45);

        JPanel tab2Actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        tab2Actions.setOpaque(false);
        JButton btnTerima = Theme.createButton("Catat Barang Masuk (Faktur & Cek Fisik)", Theme.PRIMARY);
        btnTerima.addActionListener(e -> openDialogTerimaBarang());
        JButton btnRefPo = Theme.createSecondaryButton("Muat Ulang");
        btnRefPo.addActionListener(e -> refreshData());
        tab2Actions.add(btnTerima);
        tab2Actions.add(btnRefPo);

        tab2.add(tab2Actions, BorderLayout.NORTH);
        tab2.add(new JScrollPane(tblPoList), BorderLayout.CENTER);

        // === TAB 3: PENERIMAAN, VERIFIKASI PEMILIK, UTANG & RETUR PEMASOK ===
        JPanel tab3 = new JPanel(new BorderLayout(0, 10));
        tab3.setBackground(Theme.BG_LIGHT);
        tab3.setBorder(new EmptyBorder(8, 4, 4, 4));

        JPanel pbCard = Theme.createCardPanel();
        pbCard.setLayout(new BorderLayout(0, 8));
        JPanel pbActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        pbActions.setOpaque(false);
        btnVerifSetuju.addActionListener(e -> prosesVerifikasi(true));
        btnVerifTolak.addActionListener(e -> prosesVerifikasi(false));
        btnLunasiUtang.addActionListener(e -> lunasiUtang());
        pbActions.add(btnVerifSetuju);
        pbActions.add(btnVerifTolak);
        pbActions.add(btnLunasiUtang);

        penerimaanModel = new DefaultTableModel(new String[]{
                "ID", "No Faktur", "No PO", "Pemasok", "Rincian (Faktur/Baik/Rusak)", "Metode Bayar", "Jatuh Tempo", "Status Bayar", "Status Verifikasi", "Tagihan"
        }, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tblPenerimaan = new JTable(penerimaanModel);
        Theme.styleTable(tblPenerimaan);
        tblPenerimaan.getColumnModel().getColumn(0).setMaxWidth(45);
        pbCard.add(pbActions, BorderLayout.NORTH);
        pbCard.add(new JScrollPane(tblPenerimaan), BorderLayout.CENTER);

        JPanel rpCard = Theme.createCardPanel();
        rpCard.setLayout(new BorderLayout(0, 6));
        rpCard.setPreferredSize(new Dimension(0, 180));
        JLabel lRp = new JLabel("Daftar Klaim Retur ke Pemasok (Barang Rusak / Penyok dari Penerimaan)");
        lRp.setFont(Theme.FONT_SUBTITLE);
        returPemasokModel = new DefaultTableModel(new String[]{"No Faktur", "Pemasok", "Barang", "Qty Retur", "Alasan", "Status", "Tanggal"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable tblRp = new JTable(returPemasokModel);
        Theme.styleTable(tblRp);
        rpCard.add(lRp, BorderLayout.NORTH);
        rpCard.add(new JScrollPane(tblRp), BorderLayout.CENTER);

        tab3.add(pbCard, BorderLayout.CENTER);
        tab3.add(rpCard, BorderLayout.SOUTH);

        tabs.addTab("1. Stok Menipis & Buat PO", tab1);
        tabs.addTab("2. Daftar PO & Terima Barang", tab2);
        tabs.addTab("3. Verifikasi, Utang Dagang & Retur Pemasok", tab3);
        add(tabs, BorderLayout.CENTER);
    }

    public void refreshData() {
        Pengguna user = SessionManager.getCurrentUser();
        boolean isPemilik = user != null && "PEMILIK".equals(user.getRole());
        btnVerifSetuju.setVisible(isPemilik);
        btnVerifTolak.setVisible(isPemilik);

        try {
            // Stok menipis
            lowStockModel.setRowCount(0);
            cachedLowStock = barangService.getStokMenipis();
            for (Barang b : cachedLowStock) {
                int saran = Math.max(b.getStokMinimum() * 2 - b.getStok(), 10);
                lowStockModel.addRow(new Object[]{
                        b.getKodeBarang(), b.getNamaBarang(), b.getStok(), b.getStokMinimum(),
                        KasirService.formatRupiah(b.getHargaBeli()), saran + " " + b.getSatuan()
                });
            }

            // Combo pemasok & barang
            cmbPemasok.removeAllItems();
            for (Pemasok p : pengadaanService.getAllPemasok()) {
                cmbPemasok.addItem(p);
            }
            cmbBarangPo.removeAllItems();
            for (Barang b : barangService.getAllBarang(false)) {
                cmbBarangPo.addItem(b);
            }

            // Daftar PO
            poListModel.setRowCount(0);
            cachedPoList = pengadaanService.getPoList();
            for (PesananPembelian po : cachedPoList) {
                StringBuilder rincian = new StringBuilder();
                for (DetailPesananPembelian d : po.getItems()) {
                    if (rincian.length() > 0) rincian.append(", ");
                    rincian.append(d.getNamaBarang()).append(" x").append(d.getQtyPesan());
                }
                poListModel.addRow(new Object[]{
                        po.getId(), po.getNomorPo(),
                        po.getTanggalPo() != null ? po.getTanggalPo().format(dtFmt) : "-",
                        po.getNamaPemasok(), rincian.toString(),
                        KasirService.formatRupiah(po.getTotalEstimasi()), po.getStatus()
                });
            }

            // Daftar Penerimaan
            penerimaanModel.setRowCount(0);
            cachedPenerimaan = pengadaanService.getPenerimaanList(null);
            for (PenerimaanBarang pb : cachedPenerimaan) {
                StringBuilder det = new StringBuilder();
                for (DetailPenerimaanBarang d : pb.getItems()) {
                    if (det.length() > 0) det.append("; ");
                    det.append(d.getNamaBarang()).append(" [Faktur:").append(d.getQtyFaktur())
                            .append(", Baik:").append(d.getQtyBaik())
                            .append(", Rusak:").append(d.getQtyRusak()).append("]");
                }
                penerimaanModel.addRow(new Object[]{
                        pb.getId(), pb.getNomorFaktur(), pb.getNomorPo(), pb.getNamaPemasok(), det.toString(),
                        pb.getMetodeBayar(),
                        pb.getTanggalJatuhTempo() != null ? pb.getTanggalJatuhTempo().toString() : "-",
                        pb.getStatusBayar(), pb.getStatusVerifikasi(),
                        KasirService.formatRupiah(pb.getTotalTagihan())
                });
            }

            // Retur Pemasok
            returPemasokModel.setRowCount(0);
            for (ReturPemasok rp : pengadaanService.getReturPemasokList()) {
                returPemasokModel.addRow(new Object[]{
                        rp.getNomorFaktur(), rp.getNamaPemasok(), rp.getNamaBarang(), rp.getQtyRetur(),
                        rp.getAlasan(), rp.getStatus(),
                        rp.getTanggalRetur() != null ? rp.getTanggalRetur().format(dtFmt) : "-"
                });
            }
        } catch (Exception ex) {
            Theme.showError(this, "Gagal memuat data pengadaan: " + ex.getMessage());
        }
    }

    private void addPoDraftItem() {
        Barang b = (Barang) cmbBarangPo.getSelectedItem();
        if (b == null) return;
        try {
            int qty = Integer.parseInt(txtQtyPo.getText().trim());
            if (qty <= 0) throw new IllegalArgumentException("Qty harus > 0");
            DetailPesananPembelian d = new DetailPesananPembelian();
            d.setBarangId(b.getId());
            d.setKodeBarang(b.getKodeBarang());
            d.setNamaBarang(b.getNamaBarang());
            d.setHargaBeli(b.getHargaBeli());
            d.setQtyPesan(qty);
            poDraftItems.add(d);
            poDraftModel.addRow(new Object[]{
                    d.getKodeBarang(), d.getNamaBarang(), d.getQtyPesan(),
                    KasirService.formatRupiah(d.getHargaBeli()),
                    KasirService.formatRupiah(d.getSubtotal())
            });
        } catch (Exception ex) {
            Theme.showError(this, "Qty tidak valid: " + ex.getMessage());
        }
    }

    private void terbitkanPo() {
        Pemasok p = (Pemasok) cmbPemasok.getSelectedItem();
        if (p == null) {
            Theme.showWarning(this, "Pilih pemasok terlebih dahulu.");
            return;
        }
        if (poDraftItems.isEmpty()) {
            Theme.showWarning(this, "Tambahkan minimal 1 barang ke daftar pesanan PO.");
            return;
        }
        try {
            PesananPembelian po = pengadaanService.buatPurchaseOrder(p.getId(), poDraftItems, txtCatatanPo.getText().trim());
            Theme.showInfo(this, "Purchase Order berhasil diterbitkan!\nNomor PO: " + po.getNomorPo()
                    + "\nStatus: " + po.getStatus());
            poDraftItems.clear();
            poDraftModel.setRowCount(0);
            txtCatatanPo.setText("");
            refreshData();
        } catch (Exception ex) {
            Theme.showError(this, ex.getMessage());
        }
    }

    private void openDialogTerimaBarang() {
        int row = tblPoList.getSelectedRow();
        if (row < 0) {
            Theme.showWarning(this, "Pilih satu PO berstatus MENUNGGU_PENERIMAAN dari tabel.");
            return;
        }
        PesananPembelian po = cachedPoList.get(row);
        if (!"MENUNGGU_PENERIMAAN".equals(po.getStatus())) {
            Theme.showWarning(this, "PO " + po.getNomorPo() + " sudah diproses (status: " + po.getStatus() + ").");
            return;
        }

        JDialog dlg = new JDialog(SwingUtilities.getWindowAncestor(this), "Catat Barang Masuk - " + po.getNomorPo(), Dialog.ModalityType.APPLICATION_MODAL);
        dlg.setSize(720, 480);
        dlg.setLocationRelativeTo(this);
        JPanel content = new JPanel(new BorderLayout(10, 10));
        content.setBorder(new EmptyBorder(14, 16, 14, 16));

        JPanel formTop = new JPanel(new GridLayout(3, 2, 8, 6));
        JTextField txtFaktur = new JTextField("FAK-" + LocalDate.now().toString().replace("-", "") + "-" + po.getId());
        JComboBox<String> cmbMetode = new JComboBox<>(new String[]{"TUNAI", "UTANG_DAGANG"});
        JTextField txtJatuhTempo = new JTextField(LocalDate.now().plusDays(14).toString());
        txtJatuhTempo.setEnabled(false); // Nonaktif saat TUNAI, aktif otomatis saat UTANG_DAGANG (Skenario 13)
        cmbMetode.addActionListener(ev -> {
            boolean utang = "UTANG_DAGANG".equals(String.valueOf(cmbMetode.getSelectedItem()));
            txtJatuhTempo.setEnabled(utang);
            if (utang && txtJatuhTempo.getText().isBlank()) {
                txtJatuhTempo.setText(LocalDate.now().plusDays(14).toString());
            }
        });
        formTop.add(new JLabel("Nomor Faktur Pembelian*:"));
        formTop.add(txtFaktur);
        formTop.add(new JLabel("Metode Pembayaran ke Pemasok:"));
        formTop.add(cmbMetode);
        formTop.add(new JLabel("Jatuh Tempo Utang (YYYY-MM-DD):"));
        formTop.add(txtJatuhTempo);

        DefaultTableModel itemModel = new DefaultTableModel(new String[]{"BarangID", "Nama Barang", "Qty Faktur", "Qty Baik", "Qty Rusak/Penyok", "Harga Beli", "Keterangan Kondisi"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return c == 3 || c == 4 || c == 6; }
        };
        for (DetailPesananPembelian d : po.getItems()) {
            itemModel.addRow(new Object[]{d.getBarangId(), d.getNamaBarang(), d.getQtyPesan(), d.getQtyPesan(), 0, (long) d.getHargaBeli(), "Baik"});
        }
        JTable tblItems = new JTable(itemModel);
        Theme.styleTable(tblItems);
        tblItems.getColumnModel().getColumn(0).setMaxWidth(60);

        JPanel bottom = new JPanel(new BorderLayout(8, 8));
        JTextField txtCat = new JTextField();
        JPanel catPanel = new JPanel(new BorderLayout(6, 0));
        catPanel.add(new JLabel("Catatan Penerimaan:"), BorderLayout.WEST);
        catPanel.add(txtCat, BorderLayout.CENTER);
        JButton btnSimpan = Theme.createButton("Simpan Penerimaan Barang", Theme.PRIMARY);
        btnSimpan.addActionListener(ev -> {
            if (tblItems.isEditing()) tblItems.getCellEditor().stopCellEditing();
            try {
                List<DetailPenerimaanBarang> dets = new ArrayList<>();
                for (int i = 0; i < itemModel.getRowCount(); i++) {
                    DetailPenerimaanBarang d = new DetailPenerimaanBarang();
                    d.setBarangId(Integer.parseInt(String.valueOf(itemModel.getValueAt(i, 0))));
                    d.setQtyFaktur(Integer.parseInt(String.valueOf(itemModel.getValueAt(i, 2))));
                    d.setQtyBaik(Integer.parseInt(String.valueOf(itemModel.getValueAt(i, 3))));
                    d.setQtyRusak(Integer.parseInt(String.valueOf(itemModel.getValueAt(i, 4))));
                    d.setHargaBeli(Double.parseDouble(String.valueOf(itemModel.getValueAt(i, 5))));
                    d.setKeteranganKondisi(String.valueOf(itemModel.getValueAt(i, 6)));
                    dets.add(d);
                }
                String metode = String.valueOf(cmbMetode.getSelectedItem());
                LocalDate jt = "UTANG_DAGANG".equals(metode) ? LocalDate.parse(txtJatuhTempo.getText().trim()) : null;
                PenerimaanBarang saved = pengadaanService.catatPenerimaanBarang(
                        po.getId(), txtFaktur.getText().trim(), dets, metode, jt, txtCat.getText().trim());
                String pesan = "MENUNGGU_VERIFIKASI_PEMILIK".equals(saved.getStatusVerifikasi())
                        ? "Penerimaan tercatat dengan status MENUNGGU VERIFIKASI PEMILIK.\nStok jual belum ditambahkan hingga Pemilik memverifikasi barang bermasalah."
                        : "Penerimaan terverifikasi (semua kondisi baik). Stok barang telah ditambahkan!";
                Theme.showInfo(dlg, pesan);
                dlg.dispose();
                refreshData();
            } catch (Exception ex) {
                Theme.showError(dlg, ex.getMessage());
            }
        });
        bottom.add(catPanel, BorderLayout.CENTER);
        bottom.add(btnSimpan, BorderLayout.EAST);

        content.add(formTop, BorderLayout.NORTH);
        content.add(new JScrollPane(tblItems), BorderLayout.CENTER);
        content.add(bottom, BorderLayout.SOUTH);
        dlg.setContentPane(content);
        dlg.setVisible(true);
    }

    private void prosesVerifikasi(boolean setujui) {
        int row = tblPenerimaan.getSelectedRow();
        if (row < 0) {
            Theme.showWarning(this, "Pilih baris penerimaan yang berstatus MENUNGGU_VERIFIKASI_PEMILIK.");
            return;
        }
        PenerimaanBarang pb = cachedPenerimaan.get(row);
        String catatan = JOptionPane.showInputDialog(this,
                setujui ? "Masukkan catatan keputusan Pemilik (barang baik masuk stok, rusak masuk klaim retur pemasok):"
                        : "Masukkan alasan penolakan penerimaan:",
                setujui ? "Barang baik masuk stok, barang penyok klaim retur ke pemasok" : "Ditolak");
        if (catatan == null) return;
        try {
            pengadaanService.verifikasiPenerimaanBermasalah(pb.getId(), setujui, catatan);
            Theme.showInfo(this, setujui
                    ? "Verifikasi berhasil! Stok jual telah bertambah sejumlah barang baik dan barang rusak masuk ke daftar Retur Pemasok."
                    : "Penerimaan telah ditolak.");
            refreshData();
        } catch (Exception ex) {
            Theme.showError(this, ex.getMessage());
        }
    }

    public void selectTab(int index) {
        if (index >= 0 && index < tabs.getTabCount()) {
            tabs.setSelectedIndex(index);
        }
    }

    private void pilihBarangMenipisKeFormPo(Barang target) {
        for (int i = 0; i < cmbBarangPo.getItemCount(); i++) {
            Barang item = cmbBarangPo.getItemAt(i);
            if (item != null && item.getId() == target.getId()) {
                cmbBarangPo.setSelectedIndex(i);
                break;
            }
        }
        int saran = Math.max(target.getStokMinimum() * 2 - target.getStok(), 10);
        txtQtyPo.setText(String.valueOf(saran));
    }

    private void lunasiUtang() {
        int row = tblPenerimaan.getSelectedRow();
        if (row < 0) {
            Theme.showWarning(this, "Pilih baris penerimaan berstatus BELUM_LUNAS.");
            return;
        }
        PenerimaanBarang pb = cachedPenerimaan.get(row);
        String cat = JOptionPane.showInputDialog(this, "Catatan pelunasan utang Faktur " + pb.getNomorFaktur() + ":", "Dibayar lunas via transfer bank");
        if (cat == null) return;
        try {
            pengadaanService.lunasiUtangDagang(pb.getId(), cat);
            Theme.showInfo(this, "Status pembayaran Faktur " + pb.getNomorFaktur() + " berhasil diubah menjadi LUNAS (tercatat di Jejak Perubahan).");
            refreshData();
        } catch (Exception ex) {
            Theme.showError(this, ex.getMessage());
        }
    }
}
