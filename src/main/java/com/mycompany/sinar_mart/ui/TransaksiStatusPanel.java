package com.mycompany.sinar_mart.ui;

import com.mycompany.sinar_mart.dao.TransaksiDAO;
import com.mycompany.sinar_mart.model.Transaksi;
import com.mycompany.sinar_mart.service.KasirService;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

/**
 * Panel Status Transaksi, Penguncian Transaksi Lunas (Aturan 6 / Skenario 22),
 * dan Deteksi / Penandaan 'DIDUGA_DUPLIKAT' (Bukti Kejadian 2 / Skenario 23).
 */
public class TransaksiStatusPanel extends JPanel {

    private final TransaksiDAO transaksiDAO = new TransaksiDAO();
    private final KasirService kasirService = new KasirService();
    private final DateTimeFormatter dtFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    private final DefaultTableModel model;
    private final JTable table;
    private List<Transaksi> cachedList = new ArrayList<>();
    private List<Integer> potentialDupIds = new ArrayList<>();

    public TransaksiStatusPanel() {
        setLayout(new BorderLayout(0, 12));
        setBackground(Theme.BG_LIGHT);
        setBorder(new EmptyBorder(18, 20, 18, 20));

        add(Theme.createPageHeader("Status Transaksi & Penanganan Diduga Duplikat",
                "Aturan 6: Transaksi lunas TERKUNCI (tidak ada aksi Edit/Hapus; koreksi hanya via Retur). Bukti Kejadian 2: Penandaan 'DIDUGA_DUPLIKAT' wajib alasan & tercatat di Jejak Perubahan."),
                BorderLayout.NORTH);

        JPanel card = Theme.createCardPanel();
        card.setLayout(new BorderLayout(0, 10));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        actions.setOpaque(false);
        JButton btnCetakUlang = Theme.createButton("Lihat / Cetak Ulang Struk", Theme.PRIMARY);
        JButton btnTandaiDup = Theme.createButton("Tandai 'DIDUGA_DUPLIKAT'", Theme.WARNING);
        JButton btnValid = Theme.createSecondaryButton("Konfirmasi Valid");
        JButton btnTestImmutable = Theme.createButton("Uji Proteksi Edit/Hapus (Aturan 6)", Theme.DANGER);
        JButton btnRefresh = Theme.createSecondaryButton("Muat Ulang");

        btnCetakUlang.addActionListener(e -> cetakUlang());
        btnTandaiDup.addActionListener(e -> tandai("DIDUGA_DUPLIKAT"));
        btnValid.addActionListener(e -> tandai("TERKONFIRMASI_VALID"));
        btnTestImmutable.addActionListener(e -> ujiImmutability());
        btnRefresh.addActionListener(e -> refreshData());

        actions.add(btnCetakUlang);
        actions.add(btnTandaiDup);
        actions.add(btnValid);
        actions.add(btnTestImmutable);
        actions.add(btnRefresh);

        model = new DefaultTableModel(new String[]{
                "Nomor Transaksi", "Tanggal & Waktu", "Kasir", "Metode", "Subtotal", "Diskon", "Total Bayar", "Idempotency Key", "Status", "Status Duplikat", "Alasan Penandaan"
        }, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model);
        Theme.styleTable(table);
        table.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        int[] colWidths = {155, 140, 80, 75, 85, 75, 88, 125, 115, 125, 180};
        for (int i = 0; i < colWidths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(colWidths[i]);
        }
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int r, int c) {
                super.getTableCellRendererComponent(t, v, sel, foc, r, c);
                setBorder(new EmptyBorder(0, 8, 0, 8));
                if (!sel && r < cachedList.size()) {
                    Transaksi trx = cachedList.get(r);
                    if ("DIDUGA_DUPLIKAT".equals(trx.getStatusDuplikat())) {
                        setBackground(new Color(254, 226, 226));
                        setForeground(new Color(153, 27, 27));
                    } else if (potentialDupIds.contains(trx.getId()) && "NORMAL".equals(trx.getStatusDuplikat())) {
                        setBackground(new Color(254, 243, 199));
                        setForeground(new Color(146, 64, 14));
                    } else {
                        setBackground(Color.WHITE);
                        setForeground(Theme.TEXT_DARK);
                    }
                }
                return this;
            }
        });

        JLabel legend = new JLabel("Keterangan warna: Kuning = terdeteksi berpotensi duplikat (rincian & total sama, selisih <= 5 menit, tanpa idempotency key) | Merah = sudah ditandai DIDUGA_DUPLIKAT.");
        legend.setFont(Theme.FONT_SMALL);
        legend.setForeground(Theme.TEXT_MUTED);

        card.add(actions, BorderLayout.NORTH);
        card.add(new JScrollPane(table), BorderLayout.CENTER);
        card.add(legend, BorderLayout.SOUTH);
        add(card, BorderLayout.CENTER);
    }

    public void refreshData() {
        model.setRowCount(0);
        try {
            cachedList = transaksiDAO.findAll(200);
            potentialDupIds = transaksiDAO.findPotentialDuplicateIds();
            for (Transaksi t : cachedList) {
                String dupLabel = t.getStatusDuplikat();
                if ("NORMAL".equals(dupLabel) && potentialDupIds.contains(t.getId())) {
                    dupLabel = "TERDETEKSI MIRIP (PERLU REVIEW)";
                }
                model.addRow(new Object[]{
                        t.getNomorTransaksi(),
                        t.getTanggalWaktu() != null ? t.getTanggalWaktu().format(dtFmt) : "-",
                        t.getNamaKasir(),
                        t.getMetodeBayar(),
                        KasirService.formatRupiah(t.getSubtotal()),
                        KasirService.formatRupiah(t.getDiskonNominal()),
                        KasirService.formatRupiah(t.getTotalBayar()),
                        t.getIdempotencyKey() == null ? "(TANPA KUNCI)" : t.getIdempotencyKey(),
                        t.getStatus() + " (TERKUNCI)",
                        dupLabel,
                        t.getAlasanDuplikat() == null ? "-" : t.getAlasanDuplikat()
                });
            }
        } catch (Exception ex) {
            Theme.showError(this, "Gagal memuat status transaksi: " + ex.getMessage());
        }
    }

    private void cetakUlang() {
        int row = table.getSelectedRow();
        if (row < 0) {
            Theme.showWarning(this, "Pilih transaksi terlebih dahulu.");
            return;
        }
        try {
            Transaksi full = transaksiDAO.findById(cachedList.get(row).getId());
            KasirPanel.showStrukDialog(this, full);
        } catch (Exception ex) {
            Theme.showError(this, ex.getMessage());
        }
    }

    private void tandai(String status) {
        int[] rows = table.getSelectedRows();
        if (rows == null || rows.length == 0) {
            Theme.showWarning(this, "Pilih satu atau beberapa transaksi terlebih dahulu (gunakan Ctrl+Klik untuk memilih dua transaksi sekaligus).");
            return;
        }
        StringBuilder daftarNo = new StringBuilder();
        for (int i = 0; i < rows.length; i++) {
            if (i > 0) daftarNo.append(", ");
            daftarNo.append(cachedList.get(rows[i]).getNomorTransaksi());
        }
        String alasan = JOptionPane.showInputDialog(this,
                "Masukkan alasan penandaan '" + status + "' untuk " + daftarNo + " (Wajib diisi):",
                "DIDUGA_DUPLIKAT".equals(status)
                        ? "Kiriman ulang otomatis saat jaringan pulih (selisih ±1 menit, rincian identik, struk fisik hanya 1)"
                        : "Sudah diverifikasi sebagai transaksi terpisah yang sah");
        if (alasan == null) return;
        try {
            for (int r : rows) {
                kasirService.tandaiStatusDuplikat(cachedList.get(r).getId(), status, alasan);
            }
            Theme.showInfo(this, rows.length + " transaksi (" + daftarNo + ") berhasil ditandai '" + status
                    + "' dan tercatat di Jejak Perubahan tanpa mengubah/menghapus transaksi lunas.");
            refreshData();
        } catch (Exception ex) {
            Theme.showError(this, ex.getMessage());
        }
    }

    private void ujiImmutability() {
        int row = table.getSelectedRow();
        int id = row >= 0 ? cachedList.get(row).getId() : 1;
        try {
            kasirService.ubahAtauHapusTransaksiLunas(id);
        } catch (UnsupportedOperationException ex) {
            Theme.showWarning(this, ex.getMessage());
        }
    }
}
