package com.mycompany.sinar_mart.ui;

import com.mycompany.sinar_mart.config.SessionManager;
import com.mycompany.sinar_mart.dao.TransaksiDAO;
import com.mycompany.sinar_mart.model.*;
import com.mycompany.sinar_mart.service.KasirService;
import com.mycompany.sinar_mart.service.ReturService;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

/**
 * Panel P5: Retur Pelanggan & Pemisahan Stok Rusak / Kerugian Barang
 * (Aturan 7, Bukti Kejadian 4, Skenario 24 & 25).
 */
public class ReturPanel extends JPanel {

    private final ReturService returService = new ReturService();
    private final TransaksiDAO transaksiDAO = new TransaksiDAO();
    private final DateTimeFormatter dtFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    // Form Pengajuan Retur (Kasir / Pemilik)
    private final JTextField txtNomorTrx = new JTextField(16);
    private final JComboBox<DetailItemOption> cmbItemTrx = new JComboBox<>();
    private final JSpinner spnQty = new JSpinner(new SpinnerNumberModel(1, 1, 99, 1));
    private final JComboBox<String> cmbKondisi = new JComboBox<>(new String[]{"RUSAK", "KEDALUWARSA", "LAYAK_JUAL", "SALAH_BELI"});
    private final JComboBox<String> cmbPenyelesaian = new JComboBox<>(new String[]{"PENGEMBALIAN_UANG", "TUKAR_BARANG"});
    private final JTextField txtAlasan = new JTextField(20);
    private final JLabel lblInfoTrx = new JLabel("Masukkan nomor transaksi / struk lalu klik 'Cek Struk'.");

    // Tabel Daftar Retur & Kerugian Barang
    private final DefaultTableModel returModel;
    private final JTable tblRetur;
    private final DefaultTableModel kerugianModel;
    private List<ReturPelanggan> cachedRetur = new ArrayList<>();
    private final JButton btnSetujui = Theme.createButton("Setujui Retur (Pemilik)", Theme.SUCCESS);
    private final JButton btnTolak = Theme.createButton("Tolak Retur (Pemilik)", Theme.DANGER);

    public ReturPanel() {
        setLayout(new BorderLayout(0, 12));
        setBackground(Theme.BG_LIGHT);
        setBorder(new EmptyBorder(18, 20, 18, 20));

        add(Theme.createPageHeader("P5. Retur Barang Pelanggan & Pencatatan Kerugian",
                "Aturan 7: Retur maksimal 2 hari dengan struk sah. Bukti Kejadian 4: Barang rusak TIDAK kembali ke stok jual melainkan masuk Kerugian Barang."),
                BorderLayout.NORTH);

        // Panel Form Pengajuan
        JPanel formCard = Theme.createCardPanel();
        formCard.setLayout(new BorderLayout(0, 8));
        JLabel lForm = new JLabel("Ajukan Retur Pelanggan (Kasir)");
        lForm.setFont(Theme.FONT_SUBTITLE);

        JPanel formGrid = new JPanel(new GridBagLayout());
        formGrid.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 6, 4, 6);
        g.fill = GridBagConstraints.HORIZONTAL;

        JButton btnCekStruk = Theme.createSecondaryButton("Cek Struk");
        btnCekStruk.addActionListener(e -> cekStruk());

        g.gridx = 0; g.gridy = 0; formGrid.add(new JLabel("Nomor Struk / TRX*:"), g);
        g.gridx = 1; g.weightx = 0.4; formGrid.add(txtNomorTrx, g);
        g.gridx = 2; g.weightx = 0; formGrid.add(btnCekStruk, g);
        g.gridx = 3; g.weightx = 0.5; lblInfoTrx.setFont(Theme.FONT_SMALL); lblInfoTrx.setForeground(Theme.INFO); formGrid.add(lblInfoTrx, g);

        g.gridx = 0; g.gridy = 1; g.weightx = 0; formGrid.add(new JLabel("Barang pada Struk:"), g);
        g.gridx = 1; g.weightx = 0.4; formGrid.add(cmbItemTrx, g);
        g.gridx = 2; g.weightx = 0; formGrid.add(new JLabel("Qty Retur:"), g);
        g.gridx = 3; g.weightx = 0.3; formGrid.add(spnQty, g);

        g.gridx = 0; g.gridy = 2; formGrid.add(new JLabel("Kondisi Barang:"), g);
        g.gridx = 1; formGrid.add(cmbKondisi, g);
        g.gridx = 2; formGrid.add(new JLabel("Penyelesaian:"), g);
        g.gridx = 3; formGrid.add(cmbPenyelesaian, g);

        g.gridx = 0; g.gridy = 3; formGrid.add(new JLabel("Alasan Retur*:"), g);
        g.gridx = 1; g.gridwidth = 2; formGrid.add(txtAlasan, g);
        JButton btnAjukan = Theme.createButton("Ajukan ke Pemilik", Theme.PRIMARY);
        btnAjukan.addActionListener(e -> ajukanRetur());
        g.gridx = 3; g.gridwidth = 1; formGrid.add(btnAjukan, g);

        formCard.add(lForm, BorderLayout.NORTH);
        formCard.add(formGrid, BorderLayout.CENTER);

        // Tengah: Daftar Pengajuan Retur & Otorisasi Pemilik
        JPanel returCard = Theme.createCardPanel();
        returCard.setLayout(new BorderLayout(0, 8));
        JPanel returHead = new JPanel(new BorderLayout());
        returHead.setOpaque(false);
        JLabel lRet = new JLabel("Antrean & Riwayat Retur Pelanggan");
        lRet.setFont(Theme.FONT_SUBTITLE);
        JPanel retBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        retBtns.setOpaque(false);
        btnSetujui.addActionListener(e -> keputusanPemilik(true));
        btnTolak.addActionListener(e -> keputusanPemilik(false));
        JButton btnRef = Theme.createSecondaryButton("Muat Ulang");
        btnRef.addActionListener(e -> refreshData());
        retBtns.add(btnSetujui);
        retBtns.add(btnTolak);
        retBtns.add(btnRef);
        returHead.add(lRet, BorderLayout.WEST);
        returHead.add(retBtns, BorderLayout.EAST);

        returModel = new DefaultTableModel(new String[]{
                "No Retur", "No Transaksi", "Barang", "Qty", "Kondisi", "Penyelesaian", "Refund", "Kasir", "Status", "Alasan & Catatan"
        }, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tblRetur = new JTable(returModel);
        Theme.styleTable(tblRetur);
        returCard.add(returHead, BorderLayout.NORTH);
        returCard.add(new JScrollPane(tblRetur), BorderLayout.CENTER);

        // Bawah: Tabel Kerugian Barang (Barang Rusak / Kedaluwarsa Dipisah dari Stok Jual)
        JPanel rugiCard = Theme.createCardPanel();
        rugiCard.setLayout(new BorderLayout(0, 6));
        rugiCard.setPreferredSize(new Dimension(0, 165));
        JLabel lRugi = new JLabel("Catatan Kerugian Barang Rusak / Kedaluwarsa (TIDAK Ditambahkan ke Stok Jual)");
        lRugi.setFont(Theme.FONT_SUBTITLE);
        lRugi.setForeground(Theme.DANGER);
        kerugianModel = new DefaultTableModel(new String[]{"No Retur", "Barang", "Qty Rusak", "Nilai Kerugian (HPP)", "Keterangan", "Tanggal Catat"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable tblRugi = new JTable(kerugianModel);
        Theme.styleTable(tblRugi);
        rugiCard.add(lRugi, BorderLayout.NORTH);
        rugiCard.add(new JScrollPane(tblRugi), BorderLayout.CENTER);

        JPanel mainBody = new JPanel(new BorderLayout(0, 12));
        mainBody.setOpaque(false);
        mainBody.add(formCard, BorderLayout.NORTH);
        mainBody.add(returCard, BorderLayout.CENTER);
        mainBody.add(rugiCard, BorderLayout.SOUTH);
        add(mainBody, BorderLayout.CENTER);
    }

    public void refreshData() {
        Pengguna user = SessionManager.getCurrentUser();
        boolean isPemilik = user != null && "PEMILIK".equals(user.getRole());
        btnSetujui.setVisible(isPemilik);
        btnTolak.setVisible(isPemilik);

        try {
            cachedRetur = returService.getAllRetur();
            returModel.setRowCount(0);
            for (ReturPelanggan r : cachedRetur) {
                String ket = r.getAlasan() + (r.getCatatanPemilik() != null ? " | Pemilik: " + r.getCatatanPemilik() : "");
                returModel.addRow(new Object[]{
                        r.getNomorRetur(), r.getNomorTransaksi(), r.getNamaBarang(), r.getQtyRetur(),
                        r.getKondisiBarang(), r.getJenisPenyelesaian(),
                        KasirService.formatRupiah(r.getNominalRefund()),
                        r.getNamaKasir(), r.getStatus(), ket
                });
            }

            kerugianModel.setRowCount(0);
            for (KerugianBarang k : returService.getAllKerugian()) {
                kerugianModel.addRow(new Object[]{
                        k.getNomorRetur(), k.getNamaBarang(), k.getQty(),
                        KasirService.formatRupiah(k.getNilaiKerugian()),
                        k.getKeterangan(),
                        k.getTanggalCatat() != null ? k.getTanggalCatat().format(dtFmt) : "-"
                });
            }
        } catch (Exception ex) {
            Theme.showError(this, "Gagal memuat data retur: " + ex.getMessage());
        }
    }

    private void cekStruk() {
        String no = txtNomorTrx.getText().trim();
        cmbItemTrx.removeAllItems();
        if (no.isEmpty()) {
            Theme.showError(this, "Nomor transaksi / struk wajib diisi!");
            return;
        }
        try {
            Transaksi trx = transaksiDAO.findByNomor(no);
            if (trx == null) {
                lblInfoTrx.setText("Struk tidak ditemukan!");
                Theme.showError(this, "Nomor transaksi '" + no + "' tidak ditemukan.");
                return;
            }
            lblInfoTrx.setText("Struk valid: " + trx.getTanggalWaktu().format(dtFmt) + " | Kasir: " + trx.getNamaKasir());
            for (DetailTransaksi d : trx.getItems()) {
                cmbItemTrx.addItem(new DetailItemOption(d));
            }
        } catch (Exception ex) {
            Theme.showError(this, ex.getMessage());
        }
    }

    private void ajukanRetur() {
        DetailItemOption opt = (DetailItemOption) cmbItemTrx.getSelectedItem();
        if (txtNomorTrx.getText().trim().isEmpty()) {
            Theme.showError(this, "Nomor transaksi / struk wajib disertakan untuk proses retur (Aturan 7).");
            return;
        }
        if (opt == null) {
            Theme.showWarning(this, "Klik 'Cek Struk' dan pilih barang terlebih dahulu.");
            return;
        }
        try {
            ReturPelanggan r = returService.ajukanRetur(
                    txtNomorTrx.getText().trim(),
                    opt.item.getBarangId(),
                    (int) spnQty.getValue(),
                    String.valueOf(cmbKondisi.getSelectedItem()),
                    String.valueOf(cmbPenyelesaian.getSelectedItem()),
                    txtAlasan.getText().trim()
            );
            Theme.showInfo(this, "Pengajuan retur " + r.getNomorRetur() + " diterima dan masuk antrean persetujuan Pemilik!");
            txtAlasan.setText("");
            refreshData();
        } catch (Exception ex) {
            Theme.showError(this, ex.getMessage());
        }
    }

    private void keputusanPemilik(boolean setujui) {
        int row = tblRetur.getSelectedRow();
        if (row < 0) {
            Theme.showWarning(this, "Pilih satu pengajuan retur berstatus MENUNGGU_PERSETUJUAN.");
            return;
        }
        ReturPelanggan r = cachedRetur.get(row);
        String catatan = JOptionPane.showInputDialog(this,
                (setujui ? "Catatan persetujuan Pemilik untuk " : "Alasan penolakan Pemilik untuk ") + r.getNomorRetur() + ":",
                setujui ? "Disetujui pengembalian uang; barang rusak dicatat sebagai kerugian" : "Tidak memenuhi syarat retur");
        if (catatan == null) return;
        try {
            returService.prosesKeputusanPemilik(r.getId(), setujui, catatan);
            String info = setujui
                    ? (("RUSAK".equals(r.getKondisiBarang()) || "KEDALUWARSA".equals(r.getKondisiBarang()))
                            ? "Retur DISETUJUI! Barang rusak/kedaluwarsa TIDAK dimasukkan ke stok jual dan telah dicatat pada tabel Kerugian Barang."
                            : "Retur DISETUJUI! Barang layak jual telah dikembalikan ke stok jual.")
                    : "Pengajuan retur telah DITOLAK.";
            Theme.showInfo(this, info);
            refreshData();
        } catch (Exception ex) {
            Theme.showError(this, ex.getMessage());
        }
    }

    private static class DetailItemOption {
        final DetailTransaksi item;
        DetailItemOption(DetailTransaksi item) { this.item = item; }
        @Override public String toString() {
            return item.getKodeBarangSnapshot() + " - " + item.getNamaBarangSnapshot()
                    + " (Beli: " + item.getQty() + " @ " + KasirService.formatRupiah(item.getHargaJualSnapshot()) + ")";
        }
    }
}
