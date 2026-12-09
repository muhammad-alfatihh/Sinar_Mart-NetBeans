package com.mycompany.sinar_mart.ui;

import com.mycompany.sinar_mart.config.SessionManager;
import com.mycompany.sinar_mart.dao.ShiftDAO;
import com.mycompany.sinar_mart.model.CatatanKasShift;
import com.mycompany.sinar_mart.model.Pengguna;
import com.mycompany.sinar_mart.model.ShiftKasir;
import com.mycompany.sinar_mart.service.KasirService;
import java.awt.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

/**
 * Panel Shift & Tutup Kasir (Aturan 9, P6, Bukti Kejadian 5, Skenario 14 & 26).
 */
public class ShiftPanel extends JPanel {

    private final KasirService kasirService = new KasirService();
    private final ShiftDAO shiftDAO = new ShiftDAO();
    private final DateTimeFormatter dtFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    // Form Buka Shift
    private final JComboBox<String> cmbNamaShift = new JComboBox<>(new String[]{"SHIFT_1", "SHIFT_2"});
    private final JTextField txtModalAwal = new JTextField("200000", 12);
    private final JButton btnBukaShift = Theme.createButton("Buka Shift Baru", Theme.PRIMARY);

    // Ringkasan Shift Aktif & Tutup Shift
    private final JLabel lblActiveInfo = new JLabel();
    private final JTextField txtUangFisik = new JTextField(12);
    private final JTextField txtCatatanTutup = new JTextField(20);
    private final JButton btnTutupShift = Theme.createButton("Tutup & Kunci Shift", Theme.DANGER);

    // Tabel Riwayat Shift & Catatan Kas Laci
    private final DefaultTableModel shiftModel;
    private final JTable tblShift;
    private final DefaultTableModel catatanModel;
    private final JTable tblCatatan;
    private final JButton btnKlarifikasi = Theme.createButton("Klarifikasi Catatan (Pemilik)", Theme.INFO);

    private List<ShiftKasir> cachedShifts = new ArrayList<>();
    private List<CatatanKasShift> cachedCatatan = new ArrayList<>();
    private final Runnable onShiftChanged;

    public ShiftPanel(Runnable onShiftChanged) {
        this.onShiftChanged = onShiftChanged;
        setLayout(new BorderLayout(0, 12));
        setBackground(Theme.BG_LIGHT);
        setBorder(new EmptyBorder(18, 20, 18, 20));

        add(Theme.createPageHeader("Shift Kasir & Tutup Kasir (Rekonsiliasi Laci)",
                "Aturan 9 (1 kasir maks 1 shift aktif), P6 Tutup Shift terkunci, dan pelacakan catatan kas/selisih laci (Bukti Kejadian 5)."),
                BorderLayout.NORTH);

        // Atas: Buka Shift & Tutup Shift Aktif
        JPanel topCards = new JPanel(new GridLayout(1, 2, 12, 0));
        topCards.setOpaque(false);

        JPanel bukaCard = Theme.createCardPanel();
        bukaCard.setLayout(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 4, 4, 4);
        g.fill = GridBagConstraints.HORIZONTAL;
        g.gridx = 0; g.gridy = 0; g.gridwidth = 2;
        JLabel lBuka = new JLabel("Buka Shift Kasir (Shift 1: 07-14, Shift 2: 14-21)");
        lBuka.setFont(Theme.FONT_SUBTITLE);
        bukaCard.add(lBuka, g);

        g.gridwidth = 1;
        g.gridx = 0; g.gridy = 1; bukaCard.add(new JLabel("Pilih Shift:"), g);
        g.gridx = 1; bukaCard.add(cmbNamaShift, g);
        g.gridx = 0; g.gridy = 2; bukaCard.add(new JLabel("Modal Awal Laci (Rp):"), g);
        g.gridx = 1; bukaCard.add(txtModalAwal, g);
        g.gridx = 0; g.gridy = 3; g.gridwidth = 2;
        btnBukaShift.addActionListener(e -> bukaShift());
        bukaCard.add(btnBukaShift, g);

        JPanel tutupCard = Theme.createCardPanel();
        tutupCard.setLayout(new BorderLayout(0, 8));
        lblActiveInfo.setFont(Theme.FONT_SMALL);
        JPanel tutupForm = new JPanel(new GridLayout(3, 2, 6, 6));
        tutupForm.setOpaque(false);
        tutupForm.add(new JLabel("Uang Fisik di Laci (Rp):"));
        tutupForm.add(txtUangFisik);
        tutupForm.add(new JLabel("Catatan Selisih Kasir:"));
        tutupForm.add(txtCatatanTutup);
        JButton btnCatatKas = Theme.createSecondaryButton("+ Catat Ambil Uang Laci");
        btnCatatKas.addActionListener(e -> tambahCatatanKasDialog());
        btnTutupShift.addActionListener(e -> tutupShift());
        tutupForm.add(btnCatatKas);
        tutupForm.add(btnTutupShift);

        tutupCard.add(lblActiveInfo, BorderLayout.NORTH);
        tutupCard.add(tutupForm, BorderLayout.CENTER);

        topCards.add(bukaCard);
        topCards.add(tutupCard);

        // Tengah & Bawah: Riwayat Shift & Detail Catatan Kas (PERLU_KLARIFIKASI)
        JPanel tablesWrap = new JPanel(new GridLayout(2, 1, 0, 12));
        tablesWrap.setOpaque(false);

        JPanel shiftCard = Theme.createCardPanel();
        shiftCard.setLayout(new BorderLayout(0, 6));
        JLabel lHist = new JLabel("Rekap & Riwayat Shift Kasir (Klik baris untuk melihat catatan kas laci)");
        lHist.setFont(Theme.FONT_SUBTITLE);
        shiftModel = new DefaultTableModel(new String[]{
                "ID", "Kasir", "Shift", "Waktu Buka", "Waktu Tutup", "Modal Awal", "Tunai", "QRIS", "Transfer", "Seharusnya", "Fisik", "Selisih", "Status / Kunci"
        }, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tblShift = new JTable(shiftModel);
        Theme.styleTable(tblShift);
        tblShift.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        int[] shiftColW = {36, 75, 68, 120, 120, 92, 92, 75, 75, 95, 92, 82, 140};
        for (int i = 0; i < shiftColW.length; i++) {
            tblShift.getColumnModel().getColumn(i).setPreferredWidth(shiftColW[i]);
        }
        tblShift.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && tblShift.getSelectedRow() >= 0) {
                loadCatatanForShift(cachedShifts.get(tblShift.getSelectedRow()).getId());
            }
        });
        shiftCard.add(lHist, BorderLayout.NORTH);
        shiftCard.add(new JScrollPane(tblShift), BorderLayout.CENTER);

        JPanel catCard = Theme.createCardPanel();
        catCard.setLayout(new BorderLayout(0, 6));
        JPanel catHead = new JPanel(new BorderLayout());
        catHead.setOpaque(false);
        JLabel lCat = new JLabel("Catatan Pengeluaran / Ambil Uang Laci (Bukti Kejadian 5 - Tanpa waktu/tujuan/persetujuan otomatis PERLU_KLARIFIKASI)");
        lCat.setFont(Theme.FONT_SUBTITLE);
        btnKlarifikasi.addActionListener(e -> klarifikasiTerpilih());
        catHead.add(lCat, BorderLayout.WEST);
        catHead.add(btnKlarifikasi, BorderLayout.EAST);

        catatanModel = new DefaultTableModel(new String[]{
                "ID", "Waktu Catat", "Nominal", "Tujuan", "Disetujui Pemilik", "Status Klarifikasi", "Catatan Pemilik"
        }, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tblCatatan = new JTable(catatanModel);
        Theme.styleTable(tblCatatan);
        tblCatatan.getColumnModel().getColumn(0).setMaxWidth(45);
        catCard.add(catHead, BorderLayout.NORTH);
        catCard.add(new JScrollPane(tblCatatan), BorderLayout.CENTER);

        tablesWrap.add(shiftCard);
        tablesWrap.add(catCard);

        JPanel body = new JPanel(new BorderLayout(0, 12));
        body.setOpaque(false);
        body.add(topCards, BorderLayout.NORTH);
        body.add(tablesWrap, BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);
    }

    public void refreshData() {
        Pengguna user = SessionManager.getCurrentUser();
        boolean isPemilik = user != null && "PEMILIK".equals(user.getRole());
        btnKlarifikasi.setVisible(isPemilik);

        try {
            ShiftKasir active = kasirService.getActiveShift();
            if (active != null) {
                lblActiveInfo.setText(String.format(
                        "<html><b>Shift Aktif #%d (%s)</b> | Transaksi: %d | Modal: %s<br>"
                        + "Tunai: %s | QRIS: %s | Transfer: %s | <b>Uang Seharusnya: %s</b></html>",
                        active.getId(), active.getNamaShift(), active.getJumlahTransaksi(),
                        KasirService.formatRupiah(active.getModalAwal()),
                        KasirService.formatRupiah(active.getTotalTunai()),
                        KasirService.formatRupiah(active.getTotalQris()),
                        KasirService.formatRupiah(active.getTotalTransfer()),
                        KasirService.formatRupiah(active.getUangSeharusnya())));
                btnTutupShift.setEnabled(true);
            } else {
                lblActiveInfo.setText("<html><b>Tidak ada shift aktif.</b><br>Silakan buka shift baru di panel sebelah kiri sebelum melayani transaksi.</html>");
                btnTutupShift.setEnabled(false);
            }

            Integer filterKasir = isPemilik ? null : user.getId();
            cachedShifts = shiftDAO.findAll(filterKasir);
            shiftModel.setRowCount(0);
            for (ShiftKasir s : cachedShifts) {
                shiftModel.addRow(new Object[]{
                        s.getId(), s.getNamaKasir(), s.getNamaShift(),
                        s.getWaktuBuka() != null ? s.getWaktuBuka().format(dtFmt) : "-",
                        s.getWaktuTutup() != null ? s.getWaktuTutup().format(dtFmt) : "-",
                        KasirService.formatRupiah(s.getModalAwal()),
                        KasirService.formatRupiah(s.getTotalTunai()),
                        KasirService.formatRupiah(s.getTotalQris()),
                        KasirService.formatRupiah(s.getTotalTransfer()),
                        KasirService.formatRupiah(s.getUangSeharusnya()),
                        s.getUangFisik() != null ? KasirService.formatRupiah(s.getUangFisik()) : "-",
                        s.getSelisih() != null ? KasirService.formatRupiah(s.getSelisih()) : "-",
                        s.getStatus() + (s.isTerkunci() ? " (TERKUNCI)" : "")
                });
            }
            if (!cachedShifts.isEmpty()) {
                loadCatatanForShift(cachedShifts.get(0).getId());
            } else {
                catatanModel.setRowCount(0);
            }
        } catch (Exception ex) {
            Theme.showError(this, "Gagal memuat data shift: " + ex.getMessage());
        }
    }

    private void loadCatatanForShift(int shiftId) {
        catatanModel.setRowCount(0);
        try {
            cachedCatatan = shiftDAO.findCatatanByShift(shiftId);
            for (CatatanKasShift c : cachedCatatan) {
                catatanModel.addRow(new Object[]{
                        c.getId(),
                        c.getWaktuCatat() != null ? c.getWaktuCatat().format(dtFmt) : "(TANPA WAKTU)",
                        KasirService.formatRupiah(c.getNominal()),
                        (c.getTujuan() == null || c.getTujuan().isBlank()) ? "(TANPA TUJUAN)" : c.getTujuan(),
                        c.isDisetujuiPemilik() ? "YA" : "TIDAK",
                        c.getStatusKlarifikasi(),
                        c.getCatatanKlarifikasi() == null ? "-" : c.getCatatanKlarifikasi()
                });
            }
        } catch (Exception ex) {
            Theme.showError(this, ex.getMessage());
        }
    }

    private void bukaShift() {
        try {
            double modal = Double.parseDouble(txtModalAwal.getText().trim().replace(".", "").replace(",", ""));
            ShiftKasir s = kasirService.bukaShift(String.valueOf(cmbNamaShift.getSelectedItem()), modal);
            Theme.showInfo(this, "Shift " + s.getNamaShift() + " berhasil dibuka dengan modal awal " + KasirService.formatRupiah(modal));
            refreshData();
            if (onShiftChanged != null) onShiftChanged.run();
        } catch (Exception ex) {
            Theme.showError(this, ex.getMessage());
        }
    }

    private void tambahCatatanKasDialog() {
        try {
            ShiftKasir active = kasirService.getActiveShift();
            if (active == null) {
                Theme.showWarning(this, "Buka shift terlebih dahulu untuk mencatat pengeluaran kas laci.");
                return;
            }
            JTextField fNom = new JTextField("5000");
            JTextField fTujuan = new JTextField();
            JCheckBox chkSertakanWaktu = new JCheckBox("Sertakan waktu sekarang", false);
            JPanel p = new JPanel(new GridLayout(3, 2, 6, 6));
            p.add(new JLabel("Nominal Diambil (Rp):")); p.add(fNom);
            p.add(new JLabel("Tujuan (kosongkan utk uji Bukti 5):")); p.add(fTujuan);
            p.add(new JLabel("Kelengkapan:")); p.add(chkSertakanWaktu);

            if (JOptionPane.showConfirmDialog(this, p, "Catat Pengeluaran Kas Laci", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
                double nom = Double.parseDouble(fNom.getText().trim());
                kasirService.tambahCatatanKasShift(active.getId(),
                        chkSertakanWaktu.isSelected() ? LocalDateTime.now() : null,
                        nom, fTujuan.getText().trim(), false);
                Theme.showInfo(this, "Catatan kas tersimpan. Catatan tanpa waktu/tujuan/persetujuan pemilik otomatis ditandai PERLU_KLARIFIKASI.");
                refreshData();
            }
        } catch (Exception ex) {
            Theme.showError(this, ex.getMessage());
        }
    }

    private void tutupShift() {
        try {
            ShiftKasir active = kasirService.getActiveShift();
            if (active == null) return;
            double fisik = Double.parseDouble(txtUangFisik.getText().trim().replace(".", "").replace(",", ""));
            ShiftKasir closed = kasirService.tutupShift(active.getId(), fisik, txtCatatanTutup.getText().trim());
            Theme.showInfo(this, String.format(
                    "Shift %s telah DITUTUP & DIKUNCI!\nUang Seharusnya: %s\nUang Fisik: %s\nSelisih: %s",
                    closed.getNamaShift(),
                    KasirService.formatRupiah(closed.getUangSeharusnya()),
                    KasirService.formatRupiah(closed.getUangFisik()),
                    KasirService.formatRupiah(closed.getSelisih())));
            txtUangFisik.setText("");
            txtCatatanTutup.setText("");
            refreshData();
            if (onShiftChanged != null) onShiftChanged.run();
        } catch (Exception ex) {
            Theme.showError(this, ex.getMessage());
        }
    }

    private void klarifikasiTerpilih() {
        int row = tblCatatan.getSelectedRow();
        if (row < 0) {
            Theme.showWarning(this, "Pilih baris catatan kas yang akan diklarifikasi.");
            return;
        }
        CatatanKasShift c = cachedCatatan.get(row);
        String ket = JOptionPane.showInputDialog(this, "Masukkan hasil klarifikasi Pemilik:", "Sudah dikonfirmasi untuk pembelian kantong plastik");
        if (ket == null || ket.isBlank()) return;
        int setuju = JOptionPane.showConfirmDialog(this, "Apakah pengeluaran kas ini disetujui Pemilik?", "Konfirmasi", JOptionPane.YES_NO_OPTION);
        try {
            kasirService.klarifikasiCatatanKas(c.getId(), setuju == JOptionPane.YES_OPTION, ket.trim());
            Theme.showInfo(this, "Catatan kas berhasil diklarifikasi dan masuk Jejak Perubahan.");
            refreshData();
        } catch (Exception ex) {
            Theme.showError(this, ex.getMessage());
        }
    }
}
