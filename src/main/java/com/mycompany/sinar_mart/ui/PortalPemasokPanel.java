package com.mycompany.sinar_mart.ui;

import com.mycompany.sinar_mart.config.SessionManager;
import com.mycompany.sinar_mart.dao.PemasokDAO;
import com.mycompany.sinar_mart.model.*;
import com.mycompany.sinar_mart.service.KasirService;
import com.mycompany.sinar_mart.service.PengadaanService;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

/**
 * Panel Eksklusif Aktor Pemasok (Skenario 29, 30, 31).
 * Hanya menampilkan pesanan restok (PO), status penerimaan (faktur/baik/rusak/verifikasi),
 * status pembayaran utang/lunas, dan retur pemasok MILIK PEMASOK YANG LOGIN.
 */
public class PortalPemasokPanel extends JPanel {

    private final PengadaanService pengadaanService = new PengadaanService();
    private final PemasokDAO pemasokDAO = new PemasokDAO();
    private final DateTimeFormatter dtFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final JLabel lblInfoPemasok = new JLabel();
    private final JTextField txtCekPo = new JTextField(16);
    private final DefaultTableModel poModel;
    private final DefaultTableModel pbModel;
    private final DefaultTableModel returModel;
    private final JTabbedPane tabs = new JTabbedPane();

    public PortalPemasokPanel() {
        setLayout(new BorderLayout(0, 12));
        setBackground(Theme.BG_LIGHT);
        setBorder(new EmptyBorder(18, 20, 18, 20));

        JPanel top = new JPanel(new BorderLayout(0, 8));
        top.setOpaque(false);
        top.add(Theme.createPageHeader("Portal Pemasok - Toko Sinar Mart",
                "Pesanan restok, status penerimaan (faktur, baik, rusak, verifikasi), dan status pembayaran utang/lunas khusus pemasok Anda."),
                BorderLayout.NORTH);

        JPanel infoBar = Theme.createCardPanel();
        infoBar.setLayout(new BorderLayout(10, 0));
        lblInfoPemasok.setFont(Theme.FONT_BOLD);
        lblInfoPemasok.setForeground(Theme.PRIMARY_DARK);

        // Input Cek Detail PO by ID/Nomor (menguji Skenario 31 isolasi antar pemasok)
        JPanel cekPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        cekPanel.setOpaque(false);
        cekPanel.add(new JLabel("Cek Detail PO (ID/Nomor):"));
        cekPanel.add(txtCekPo);
        JButton btnCek = Theme.createButton("Buka Detail PO", Theme.INFO);
        btnCek.addActionListener(e -> cekDetailPoProtected());
        JButton btnRef = Theme.createSecondaryButton("Muat Ulang");
        btnRef.addActionListener(e -> refreshData());
        cekPanel.add(btnCek);
        cekPanel.add(btnRef);

        infoBar.add(lblInfoPemasok, BorderLayout.WEST);
        infoBar.add(cekPanel, BorderLayout.EAST);
        top.add(infoBar, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);

        // Tab 1: Pesanan Restok (PO)
        poModel = new DefaultTableModel(new String[]{"ID PO", "Nomor PO", "Tanggal PO", "Rincian Barang Dipesan", "Total Estimasi", "Status PO"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable tblPo = new JTable(poModel);
        Theme.styleTable(tblPo);
        JPanel t1 = Theme.createCardPanel();
        t1.setLayout(new BorderLayout());
        t1.add(new JScrollPane(tblPo), BorderLayout.CENTER);

        // Tab 2: Status Penerimaan & Pembayaran (Utang / Lunas)
        pbModel = new DefaultTableModel(new String[]{
                "No Faktur", "No PO", "Tanggal Terima", "Rincian (Faktur / Baik / Rusak)", "Status Verifikasi", "Metode Bayar", "Jatuh Tempo", "Status Bayar", "Total Tagihan"
        }, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable tblPb = new JTable(pbModel);
        Theme.styleTable(tblPb);
        JPanel t2 = Theme.createCardPanel();
        t2.setLayout(new BorderLayout());
        t2.add(new JScrollPane(tblPb), BorderLayout.CENTER);

        // Tab 3: Klaim Retur Pemasok
        returModel = new DefaultTableModel(new String[]{"No Faktur", "Barang", "Qty Retur", "Alasan", "Status Klaim", "Tanggal"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable tblRet = new JTable(returModel);
        Theme.styleTable(tblRet);
        JPanel t3 = Theme.createCardPanel();
        t3.setLayout(new BorderLayout());
        t3.add(new JScrollPane(tblRet), BorderLayout.CENTER);

        tabs.addTab("1. Pesanan Restok (PO)", t1);
        tabs.addTab("2. Status Penerimaan & Pembayaran Utang/Lunas", t2);
        tabs.addTab("3. Klaim Retur Barang Rusak", t3);
        add(tabs, BorderLayout.CENTER);
    }

    public void refreshData() {
        Pengguna user = SessionManager.getCurrentUser();
        if (user == null || user.getPemasokId() == null) return;
        try {
            Pemasok p = pemasokDAO.findById(user.getPemasokId());
            if (p != null) {
                lblInfoPemasok.setText(p.getKodePemasok() + " — " + p.getNamaPemasok() + " (" + p.getKategoriProduk() + ")");
            }

            poModel.setRowCount(0);
            for (PesananPembelian po : pengadaanService.getPoList()) {
                StringBuilder det = new StringBuilder();
                for (DetailPesananPembelian d : po.getItems()) {
                    if (det.length() > 0) det.append(", ");
                    det.append(d.getNamaBarang()).append(" x").append(d.getQtyPesan());
                }
                poModel.addRow(new Object[]{
                        po.getId(), po.getNomorPo(),
                        po.getTanggalPo() != null ? po.getTanggalPo().format(dtFmt) : "-",
                        det.toString(), KasirService.formatRupiah(po.getTotalEstimasi()), po.getStatus()
                });
            }

            pbModel.setRowCount(0);
            for (PenerimaanBarang pb : pengadaanService.getPenerimaanList(null)) {
                StringBuilder det = new StringBuilder();
                for (DetailPenerimaanBarang d : pb.getItems()) {
                    if (det.length() > 0) det.append("; ");
                    det.append(d.getNamaBarang())
                            .append(" [Faktur: ").append(d.getQtyFaktur())
                            .append(", Baik: ").append(d.getQtyBaik())
                            .append(", Rusak: ").append(d.getQtyRusak()).append("]");
                }
                pbModel.addRow(new Object[]{
                        pb.getNomorFaktur(), pb.getNomorPo(),
                        pb.getTanggalTerima() != null ? pb.getTanggalTerima().format(dtFmt) : "-",
                        det.toString(), pb.getStatusVerifikasi(), pb.getMetodeBayar(),
                        pb.getTanggalJatuhTempo() != null ? pb.getTanggalJatuhTempo().toString() : "-",
                        pb.getStatusBayar(), KasirService.formatRupiah(pb.getTotalTagihan())
                });
            }

            returModel.setRowCount(0);
            for (ReturPemasok rp : pengadaanService.getReturPemasokList()) {
                returModel.addRow(new Object[]{
                        rp.getNomorFaktur(), rp.getNamaBarang(), rp.getQtyRetur(),
                        rp.getAlasan(), rp.getStatus(),
                        rp.getTanggalRetur() != null ? rp.getTanggalRetur().format(dtFmt) : "-"
                });
            }
        } catch (Exception ex) {
            Theme.showError(this, "Gagal memuat data portal pemasok: " + ex.getMessage());
        }
    }

    public void selectTab(int index) {
        if (index >= 0 && index < tabs.getTabCount()) {
            tabs.setSelectedIndex(index);
        }
    }

    private void cekDetailPoProtected() {
        String q = txtCekPo.getText().trim();
        if (q.isEmpty()) {
            Theme.showWarning(this, "Masukkan ID PO atau Nomor PO (contoh: PO-20261205-0001 atau 1).");
            return;
        }
        try {
            PesananPembelian po = pengadaanService.getPoDetailProtected(q);
            StringBuilder sb = new StringBuilder();
            sb.append("Nomor PO : ").append(po.getNomorPo()).append("\n");
            sb.append("Pemasok  : ").append(po.getNamaPemasok()).append("\n");
            sb.append("Status   : ").append(po.getStatus()).append("\n");
            sb.append("Estimasi : ").append(KasirService.formatRupiah(po.getTotalEstimasi())).append("\n\nRincian:\n");
            for (DetailPesananPembelian d : po.getItems()) {
                sb.append(" - ").append(d.getNamaBarang()).append(" x ").append(d.getQtyPesan())
                        .append(" = ").append(KasirService.formatRupiah(d.getSubtotal())).append("\n");
            }
            Theme.showInfo(this, sb.toString());
        } catch (SecurityException ex) {
            Theme.showError(this, ex.getMessage());
        } catch (Exception ex) {
            Theme.showError(this, ex.getMessage());
        }
    }
}
