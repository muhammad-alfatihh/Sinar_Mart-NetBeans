package com.mycompany.sinar_mart.ui;

import com.mycompany.sinar_mart.config.SessionManager;
import com.mycompany.sinar_mart.model.Barang;
import com.mycompany.sinar_mart.model.Pengguna;
import com.mycompany.sinar_mart.service.BarangService;
import com.mycompany.sinar_mart.service.KasirService;
import java.awt.*;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

/**
 * Panel P1: Pengelolaan Data Barang & Harga (Skenario 5, 6, 7, 8, 9).
 */
public class BarangPanel extends JPanel {

    private final BarangService barangService = new BarangService();
    private final DefaultTableModel tableModel;
    private final JTable table;
    private final JTextField txtCari = new JTextField(18);
    private final JCheckBox chkOnlyLowStock = new JCheckBox("Hanya Stok Menipis (<= Min)");
    private final JCheckBox chkShowInactive = new JCheckBox("Tampilkan Nonaktif", true);

    // Form fields
    private Integer selectedId = null;
    private final JTextField txtKode = new JTextField(14);
    private final JTextField txtNama = new JTextField(18);
    private final JComboBox<String> cmbKategori = new JComboBox<>(new String[]{
            "Sembako", "Minuman", "Makanan Ringan", "Perlengkapan Mandi", "Kebutuhan Rumah Tangga"
    });
    private final JTextField txtSatuan = new JTextField(10);
    private final JTextField txtHargaBeli = new JTextField(12);
    private final JTextField txtHargaJual = new JTextField(12);
    private final JTextField txtStok = new JTextField(8);
    private final JTextField txtStokMin = new JTextField(8);
    private final JCheckBox chkOtorisasi = new JCheckBox("Otorisasi Khusus Pemilik (Harga Jual < Harga Beli)");
    private final JTextField txtAlasanOtorisasi = new JTextField(18);
    private final JButton btnToggleAktif = Theme.createButton("Nonaktifkan Barang", Theme.DANGER);

    public BarangPanel() {
        setLayout(new BorderLayout(0, 12));
        setBackground(Theme.BG_LIGHT);
        setBorder(new EmptyBorder(18, 20, 18, 20));

        add(Theme.createPageHeader("P1. Pengelolaan Data Barang & Harga",
                "Aturan 1 (Barcode unik & proteksi harga jual >= beli), Aturan 8 (Batas stok minimum), Soft Delete tanpa hapus permanen."),
                BorderLayout.NORTH);

        // Toolbar Filter
        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        filterBar.setOpaque(false);
        filterBar.add(new JLabel("Cari:"));
        filterBar.add(txtCari);
        JButton btnCari = Theme.createSecondaryButton("Cari");
        btnCari.addActionListener(e -> refreshData());
        filterBar.add(btnCari);
        chkOnlyLowStock.setOpaque(false);
        chkShowInactive.setOpaque(false);
        chkOnlyLowStock.addActionListener(e -> refreshData());
        chkShowInactive.addActionListener(e -> refreshData());
        filterBar.add(chkOnlyLowStock);
        filterBar.add(chkShowInactive);

        // Tabel Barang
        tableModel = new DefaultTableModel(new String[]{
                "ID", "Barcode", "Nama Barang", "Kategori", "Satuan", "Harga Beli", "Harga Jual", "Stok", "Stok Min", "Status"
        }, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(tableModel);
        Theme.styleTable(table);
        table.getColumnModel().getColumn(0).setMaxWidth(45);
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int r, int c) {
                super.getTableCellRendererComponent(t, v, sel, foc, r, c);
                setBorder(new EmptyBorder(0, 8, 0, 8));
                String status = String.valueOf(t.getValueAt(r, 9));
                if (!sel) {
                    if (status.contains("MENIPIS") || status.contains("HABIS")) {
                        setBackground(new Color(254, 226, 226));
                        setForeground(new Color(153, 27, 27));
                    } else if (status.equals("NONAKTIF")) {
                        setBackground(new Color(241, 245, 249));
                        setForeground(Theme.TEXT_MUTED);
                    } else {
                        setBackground(Color.WHITE);
                        setForeground(Theme.TEXT_DARK);
                    }
                }
                return this;
            }
        });
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && table.getSelectedRow() >= 0) {
                loadRowToForm(table.getSelectedRow());
            }
        });

        JPanel leftCard = Theme.createCardPanel();
        leftCard.setLayout(new BorderLayout(0, 8));
        leftCard.add(filterBar, BorderLayout.NORTH);
        leftCard.add(new JScrollPane(table), BorderLayout.CENTER);

        // Panel Form Kanan
        JPanel formCard = Theme.createCardPanel();
        formCard.setLayout(new BorderLayout(0, 10));
        formCard.setPreferredSize(new Dimension(360, 0));

        JLabel lblForm = new JLabel("Form Data Barang & Penetapan Harga");
        lblForm.setFont(Theme.FONT_SUBTITLE);
        formCard.add(lblForm, BorderLayout.NORTH);

        JPanel fields = new JPanel(new GridBagLayout());
        fields.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 4, 4, 4);
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1.0;

        int row = 0;
        addField(fields, g, row++, "Kode Barcode*", txtKode);
        addField(fields, g, row++, "Nama Barang*", txtNama);
        addField(fields, g, row++, "Kategori", cmbKategori);
        addField(fields, g, row++, "Satuan*", txtSatuan);
        addField(fields, g, row++, "Harga Beli (Rp)*", txtHargaBeli);
        addField(fields, g, row++, "Harga Jual (Rp)", txtHargaJual);
        addField(fields, g, row++, "Stok", txtStok);
        addField(fields, g, row++, "Batas Stok Minimum", txtStokMin);

        g.gridx = 0; g.gridy = row++; g.gridwidth = 2;
        chkOtorisasi.setOpaque(false);
        chkOtorisasi.setFont(Theme.FONT_SMALL);
        fields.add(chkOtorisasi, g);

        g.gridwidth = 1;
        addField(fields, g, row++, "Alasan Otorisasi", txtAlasanOtorisasi);

        JScrollPane formScroll = new JScrollPane(fields);
        formScroll.setBorder(null);
        formScroll.getViewport().setBackground(Color.WHITE);
        formCard.add(formScroll, BorderLayout.CENTER);

        JPanel btnPanel = new JPanel(new GridLayout(2, 2, 8, 8));
        btnPanel.setOpaque(false);
        JButton btnBaru = Theme.createSecondaryButton("Reset / Baru");
        JButton btnSimpan = Theme.createButton("Simpan Baru", Theme.PRIMARY);
        JButton btnUpdate = Theme.createButton("Simpan Perubahan", Theme.INFO);

        btnBaru.addActionListener(e -> resetForm());
        btnSimpan.addActionListener(e -> simpanBaru());
        btnUpdate.addActionListener(e -> simpanPerubahan());
        btnToggleAktif.addActionListener(e -> toggleAktif());

        btnPanel.add(btnBaru);
        btnPanel.add(btnSimpan);
        btnPanel.add(btnUpdate);
        btnPanel.add(btnToggleAktif);
        formCard.add(btnPanel, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, leftCard, formCard);
        split.setResizeWeight(0.68);
        split.setBorder(null);
        add(split, BorderLayout.CENTER);
    }

    private void addField(JPanel p, GridBagConstraints g, int row, String label, JComponent comp) {
        g.gridx = 0; g.gridy = row; g.weightx = 0.38;
        JLabel l = new JLabel(label);
        l.setFont(Theme.FONT_SMALL);
        p.add(l, g);
        g.gridx = 1; g.weightx = 0.62;
        p.add(comp, g);
    }

    public void refreshData() {
        applyRolePermissions();
        tableModel.setRowCount(0);
        try {
            List<Barang> list = chkOnlyLowStock.isSelected()
                    ? barangService.getStokMenipis()
                    : barangService.getAllBarang(chkShowInactive.isSelected());
            String q = txtCari.getText().trim().toLowerCase();
            for (Barang b : list) {
                if (!q.isEmpty() && !b.getKodeBarang().toLowerCase().contains(q)
                        && !b.getNamaBarang().toLowerCase().contains(q)
                        && !b.getKategori().toLowerCase().contains(q)) {
                    continue;
                }
                String status;
                if (!b.isAktif()) {
                    status = "NONAKTIF";
                } else if (b.getStok() == 0) {
                    status = "HABIS";
                } else if (b.isStokMenipis()) {
                    status = "STOK MENIPIS";
                } else {
                    status = "AKTIF";
                }
                tableModel.addRow(new Object[]{
                        b.getId(), b.getKodeBarang(), b.getNamaBarang(), b.getKategori(), b.getSatuan(),
                        KasirService.formatRupiah(b.getHargaBeli()),
                        KasirService.formatRupiah(b.getHargaJual()),
                        b.getStok(), b.getStokMinimum(), status
                });
            }
        } catch (Exception ex) {
            Theme.showError(this, "Gagal memuat data barang: " + ex.getMessage());
        }
    }

    private void applyRolePermissions() {
        Pengguna user = SessionManager.getCurrentUser();
        boolean isPemilik = user != null && "PEMILIK".equals(user.getRole());
        txtHargaJual.setEnabled(isPemilik);
        txtStokMin.setEnabled(isPemilik);
        chkOtorisasi.setEnabled(isPemilik);
        txtAlasanOtorisasi.setEnabled(isPemilik);
        btnToggleAktif.setEnabled(isPemilik);
        if (!isPemilik) {
            txtHargaJual.setToolTipText("Hanya Pemilik yang dapat menetapkan/mengubah harga jual");
            txtStokMin.setToolTipText("Hanya Pemilik yang dapat menetapkan batas stok minimum");
        }
    }

    private void loadRowToForm(int row) {
        try {
            int id = (int) tableModel.getValueAt(row, 0);
            String kode = String.valueOf(tableModel.getValueAt(row, 1));
            Barang b = barangService.findByKode(kode);
            if (b == null) return;
            selectedId = id;
            txtKode.setText(b.getKodeBarang());
            txtNama.setText(b.getNamaBarang());
            cmbKategori.setSelectedItem(b.getKategori());
            txtSatuan.setText(b.getSatuan());
            txtHargaBeli.setText(String.valueOf((long) b.getHargaBeli()));
            txtHargaJual.setText(String.valueOf((long) b.getHargaJual()));
            txtStok.setText(String.valueOf(b.getStok()));
            txtStokMin.setText(String.valueOf(b.getStokMinimum()));
            chkOtorisasi.setSelected(b.isOtorisasiHargaRendah());
            txtAlasanOtorisasi.setText(b.getAlasanOtorisasiHarga() == null ? "" : b.getAlasanOtorisasiHarga());
            btnToggleAktif.setText(b.isAktif() ? "Nonaktifkan Barang" : "Aktifkan Kembali");
        } catch (Exception ex) {
            Theme.showError(this, ex.getMessage());
        }
    }

    private void resetForm() {
        selectedId = null;
        txtKode.setText("");
        txtNama.setText("");
        txtSatuan.setText("Pcs");
        txtHargaBeli.setText("");
        txtHargaJual.setText("");
        txtStok.setText("0");
        txtStokMin.setText("10");
        chkOtorisasi.setSelected(false);
        txtAlasanOtorisasi.setText("");
        table.clearSelection();
    }

    private Barang readForm() {
        Barang b = new Barang();
        if (selectedId != null) b.setId(selectedId);
        b.setKodeBarang(txtKode.getText().trim());
        b.setNamaBarang(txtNama.getText().trim());
        b.setKategori(String.valueOf(cmbKategori.getSelectedItem()));
        b.setSatuan(txtSatuan.getText().trim().isEmpty() ? "Pcs" : txtSatuan.getText().trim());
        b.setHargaBeli(parseDouble(txtHargaBeli.getText(), "Harga Beli"));
        b.setHargaJual(txtHargaJual.getText().trim().isEmpty() ? 0 : parseDouble(txtHargaJual.getText(), "Harga Jual"));
        b.setStok(parseInt(txtStok.getText(), "Stok"));
        b.setStokMinimum(txtStokMin.getText().trim().isEmpty() ? 10 : parseInt(txtStokMin.getText(), "Stok Minimum"));
        return b;
    }

    private void simpanBaru() {
        try {
            Barang b = readForm();
            barangService.tambahBarang(b, chkOtorisasi.isSelected(), txtAlasanOtorisasi.getText());
            Theme.showInfo(this, "Barang baru '" + b.getNamaBarang() + "' berhasil disimpan!");
            resetForm();
            refreshData();
        } catch (Exception ex) {
            Theme.showError(this, ex.getMessage());
        }
    }

    private void simpanPerubahan() {
        if (selectedId == null) {
            Theme.showWarning(this, "Pilih barang dari tabel terlebih dahulu untuk diubah.");
            return;
        }
        try {
            Barang existing = barangService.findByKode(String.valueOf(tableModel.getValueAt(table.getSelectedRow(), 1)));
            Barang b = readForm();
            b.setId(selectedId);
            b.setAktif(existing == null || existing.isAktif());
            barangService.updateBarang(b, chkOtorisasi.isSelected(), txtAlasanOtorisasi.getText());
            Theme.showInfo(this, "Perubahan data barang berhasil disimpan!");
            refreshData();
        } catch (Exception ex) {
            Theme.showError(this, ex.getMessage());
        }
    }

    private void toggleAktif() {
        if (selectedId == null || table.getSelectedRow() < 0) {
            Theme.showWarning(this, "Pilih barang terlebih dahulu.");
            return;
        }
        try {
            String kode = String.valueOf(tableModel.getValueAt(table.getSelectedRow(), 1));
            Barang b = barangService.findByKode(kode);
            boolean targetStatus = !b.isAktif();
            barangService.setStatusAktifBarang(b.getId(), targetStatus);
            Theme.showInfo(this, targetStatus
                    ? "Barang diaktifkan kembali."
                    : "Barang berhasil dinonaktifkan (soft delete). Riwayat transaksi lama tetap utuh dan barang tidak tampil di kasir.");
            refreshData();
        } catch (Exception ex) {
            Theme.showError(this, ex.getMessage());
        }
    }

    private double parseDouble(String s, String field) {
        try {
            return Double.parseDouble(s.trim().replace(".", "").replace(",", ""));
        } catch (Exception e) {
            throw new IllegalArgumentException(field + " harus berupa angka yang valid.");
        }
    }

    private int parseInt(String s, String field) {
        try {
            return Integer.parseInt(s.trim());
        } catch (Exception e) {
            throw new IllegalArgumentException(field + " harus berupa bilangan bulat.");
        }
    }
}
