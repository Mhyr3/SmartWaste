package smartwaste.view;

import smartwaste.database.DatabaseConnection;
import smartwaste.exception.KapasitasPenuhException;
import smartwaste.exception.OverloadKendaraanException;
import smartwaste.exception.SmartWasteException;
import smartwaste.model.JadwalPengangkutan;
import smartwaste.model.KendaraanPengangkut;
import smartwaste.model.Sampah;
import smartwaste.model.SampahAnorganik;
import smartwaste.model.SampahB3;
import smartwaste.model.SampahOrganik;
import smartwaste.model.TempatPenampungan;
import smartwaste.service.SmartWasteManager;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.print.PrinterException;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.PriorityQueue;

/**
 * Antarmuka GUI Desktop Java Swing utama untuk Smart Waste Collection System.
 * Memuat 3 Tab terintegrasi:
 * 1. Monitoring TPS & Input Sampah (FR-01 s.d. FR-04, NFR-01)
 * 2. Manajemen Armada Kendaraan (FR-05)
 * 3. Penjadwalan Antrean Prioritas, Konfirmasi Supir & Laporan Ringkasan (FR-06 s.d. FR-08)
 */
public class MainFrame extends JFrame {
    private static final Color WARNA_HEADER = new Color(24, 78, 63);
    private static final Color WARNA_AMAN_BG = new Color(220, 245, 228);
    private static final Color WARNA_AMAN_FG = new Color(20, 108, 46);
    private static final Color WARNA_WASPADA_BG = new Color(255, 243, 205);
    private static final Color WARNA_WASPADA_FG = new Color(148, 98, 0);
    private static final Color WARNA_KRITIS_BG = new Color(252, 224, 226);
    private static final Color WARNA_KRITIS_FG = new Color(166, 28, 36);
    private static final Color WARNA_INFO_BG = new Color(224, 238, 255);
    private static final Color WARNA_INFO_FG = new Color(22, 82, 168);

    private final SmartWasteManager manager;

    // Header & Status Bar
    private JLabel lblStatusKoneksi;
    private JLabel lblRingkasanStatus;

    // Komponen Tab 1: Monitoring TPS & Input Sampah
    private DefaultTableModel modelTabelTPS;
    private JTable tabelTPS;
    private DefaultTableModel modelDetailSampah;
    private JTable tabelDetailSampah;
    private JLabel lblJudulDetailTPS;

    private JTextField txtIdTPS;
    private JTextField txtNamaLokasi;
    private JTextField txtKapasitasTPS;

    private JComboBox<String> cmbPilihTPSInput;
    private JTextField txtBeratSampah;
    private JComboBox<String> cmbJenisSampah;
    private JPanel panelAtributDinamis;
    private CardLayout cardAtributLayout;
    private JSpinner spnHariPenumpukan;
    private JComboBox<String> cmbKategoriDaurUlang;
    private JComboBox<Integer> cmbTingkatBahaya;

    // Komponen Tab 2: Manajemen Armada
    private DefaultTableModel modelTabelArmada;
    private JTable tabelArmada;
    private JTextField txtIdKendaraan;
    private JTextField txtNoPlat;
    private JComboBox<String> cmbJenisKendaraan;
    private JTextField txtKapasitasArmada;
    private JComboBox<String> cmbStatusArmada;

    // Komponen Tab 3: Penjadwalan Prioritas, Tugas Supir & Laporan
    private DefaultTableModel modelAntreanPrioritas;
    private JTable tabelAntreanPrioritas;
    private DefaultTableModel modelRiwayatJadwal;
    private JTable tabelRiwayatJadwal;
    private JComboBox<String> cmbTpsJadwal;
    private JComboBox<String> cmbArmadaJadwal;
    private JTextField txtNamaSupir;

    private final SimpleDateFormat formatTanggalWaktu = new SimpleDateFormat("dd-MM-yyyy HH:mm");
    private final SimpleDateFormat formatTanggal = new SimpleDateFormat("dd-MM-yyyy");

    public MainFrame() {
        this.manager = new SmartWasteManager();
        inisialisasiKomponen();
        refreshSemuaData();
    }

    private void inisialisasiKomponen() {
        setTitle("Smart Waste Collection System - UAS PBO D04");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(1120, 720));
        setSize(1200, 760);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(0, 0));

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                DatabaseConnection.closeConnection();
            }
        });

        add(buatHeaderPanel(), BorderLayout.NORTH);

        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.setFont(new Font("SansSerif", Font.BOLD, 13));
        tabbedPane.addTab("1. Monitoring TPS & Input Sampah", buatTabTPS());
        tabbedPane.addTab("2. Manajemen Armada Kendaraan", buatTabArmada());
        tabbedPane.addTab("3. Penjadwalan Prioritas, Supir & Laporan", buatTabPenjadwalan());
        add(tabbedPane, BorderLayout.CENTER);

        add(buatStatusBar(), BorderLayout.SOUTH);
    }

    private JPanel buatHeaderPanel() {
        JPanel header = new JPanel(new BorderLayout(12, 6));
        header.setBackground(WARNA_HEADER);
        header.setBorder(new EmptyBorder(12, 16, 12, 16));

        JPanel panelJudul = new JPanel();
        panelJudul.setOpaque(false);
        panelJudul.setLayout(new BoxLayout(panelJudul, BoxLayout.Y_AXIS));

        JLabel lblJudul = new JLabel("SMART WASTE COLLECTION SYSTEM");
        lblJudul.setForeground(Color.WHITE);
        lblJudul.setFont(new Font("SansSerif", Font.BOLD, 20));

        JLabel lblSubJudul = new JLabel("Sistem Monitoring Kapasitas TPS, Antrean Prioritas (PriorityQueue) & Penugasan Armada");
        lblSubJudul.setForeground(new Color(210, 238, 225));
        lblSubJudul.setFont(new Font("SansSerif", Font.PLAIN, 12));

        panelJudul.add(lblJudul);
        panelJudul.add(Box.createVerticalStrut(2));
        panelJudul.add(lblSubJudul);

        JPanel panelKanan = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        panelKanan.setOpaque(false);

        lblStatusKoneksi = new JLabel();
        lblStatusKoneksi.setOpaque(true);
        lblStatusKoneksi.setBorder(new EmptyBorder(5, 10, 5, 10));
        lblStatusKoneksi.setFont(new Font("SansSerif", Font.BOLD, 11));

        JButton btnRefresh = new JButton("Refresh Data");
        btnRefresh.setFocusPainted(false);
        btnRefresh.addActionListener(e -> refreshSemuaData());

        panelKanan.add(lblStatusKoneksi);
        panelKanan.add(btnRefresh);

        header.add(panelJudul, BorderLayout.WEST);
        header.add(panelKanan, BorderLayout.EAST);
        return header;
    }

    private JPanel buatStatusBar() {
        JPanel statusBar = new JPanel(new BorderLayout());
        statusBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(210, 210, 210)),
                new EmptyBorder(6, 14, 6, 14)
        ));
        lblRingkasanStatus = new JLabel("Memuat ringkasan sistem...");
        lblRingkasanStatus.setFont(new Font("SansSerif", Font.PLAIN, 12));

        JLabel lblLegenda = new JLabel("Indikator NFR-01: Hijau = Aman (<80%) | Kuning = Siap Angkut (>=80%) | Merah = Penuh (100%)");
        lblLegenda.setFont(new Font("SansSerif", Font.ITALIC, 11));
        lblLegenda.setForeground(new Color(90, 90, 90));

        statusBar.add(lblRingkasanStatus, BorderLayout.WEST);
        statusBar.add(lblLegenda, BorderLayout.EAST);
        return statusBar;
    }

    // =========================================================================
    // TAB 1: MONITORING TPS & INPUT SAMPAH
    // =========================================================================

    private JPanel buatTabTPS() {
        JPanel tab = new JPanel(new BorderLayout(10, 10));
        tab.setBorder(new EmptyBorder(10, 10, 10, 10));

        // Panel Kiri: Tabel TPS (atas) + Tabel Detail Sampah TPS (bawah)
        modelTabelTPS = buatModelTabelTidakBisaDiedit(new String[]{
                "ID TPS", "Nama Lokasi", "Kapasitas (kg)", "Terisi (kg)", "Persentase (%)", "Skor Prioritas", "Status"
        });
        tabelTPS = new JTable(modelTabelTPS);
        konfigurasiTabelDasar(tabelTPS);
        tabelTPS.getColumnModel().getColumn(6).setCellRenderer(new StatusTpsCellRenderer());
        tabelTPS.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                aksiPilihBarisTPS();
            }
        });

        JScrollPane scrollTPS = new JScrollPane(tabelTPS);
        scrollTPS.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(), "Daftar Tempat Penampungan Sampah (TPS)",
                TitledBorder.LEFT, TitledBorder.TOP, new Font("SansSerif", Font.BOLD, 12)
        ));

        modelDetailSampah = buatModelTabelTidakBisaDiedit(new String[]{
                "ID Sampah", "Kategori & Detail", "Berat (kg)", "Skor Prioritas", "Waktu Masuk"
        });
        tabelDetailSampah = new JTable(modelDetailSampah);
        konfigurasiTabelDasar(tabelDetailSampah);

        JPanel panelDetail = new JPanel(new BorderLayout(4, 4));
        lblJudulDetailTPS = new JLabel("Pilih baris TPS di atas untuk melihat rincian sampah tertampung.");
        lblJudulDetailTPS.setFont(new Font("SansSerif", Font.ITALIC, 12));
        lblJudulDetailTPS.setBorder(new EmptyBorder(2, 4, 2, 4));
        panelDetail.add(lblJudulDetailTPS, BorderLayout.NORTH);
        panelDetail.add(new JScrollPane(tabelDetailSampah), BorderLayout.CENTER);
        panelDetail.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(), "Rincian Komposisi Sampah pada TPS Terpilih (Composition)",
                TitledBorder.LEFT, TitledBorder.TOP, new Font("SansSerif", Font.BOLD, 12)
        ));

        JSplitPane splitKiri = new JSplitPane(JSplitPane.VERTICAL_SPLIT, scrollTPS, panelDetail);
        splitKiri.setResizeWeight(0.58);

        // Panel Kanan: Form Kelola TPS (FR-01) + Form Input Sampah (FR-02, FR-03, FR-04)
        JPanel panelKanan = new JPanel();
        panelKanan.setLayout(new BoxLayout(panelKanan, BoxLayout.Y_AXIS));
        panelKanan.setPreferredSize(new Dimension(370, 600));
        panelKanan.add(buatPanelFormTPS());
        panelKanan.add(Box.createVerticalStrut(10));
        panelKanan.add(buatPanelInputSampah());
        panelKanan.add(Box.createVerticalGlue());

        tab.add(splitKiri, BorderLayout.CENTER);
        tab.add(panelKanan, BorderLayout.EAST);
        return tab;
    }

    private JPanel buatPanelFormTPS() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(), "Kelola Data TPS (FR-01)",
                TitledBorder.LEFT, TitledBorder.TOP, new Font("SansSerif", Font.BOLD, 12)
        ));

        txtIdTPS = new JTextField(16);
        txtNamaLokasi = new JTextField(16);
        txtKapasitasTPS = new JTextField(16);

        GridBagConstraints gbc = buatGbcStandar();
        tambahBarisForm(panel, gbc, 0, "ID TPS:", txtIdTPS);
        tambahBarisForm(panel, gbc, 1, "Nama Lokasi:", txtNamaLokasi);
        tambahBarisForm(panel, gbc, 2, "Kapasitas Maks (kg):", txtKapasitasTPS);

        JPanel panelTombol = new JPanel(new GridLayout(2, 2, 6, 6));
        JButton btnTambah = new JButton("Tambah TPS");
        JButton btnUbah = new JButton("Ubah TPS");
        JButton btnHapus = new JButton("Hapus TPS");
        JButton btnReset = new JButton("Reset Form");

        btnTambah.addActionListener(e -> aksiTambahTPS());
        btnUbah.addActionListener(e -> aksiUbahTPS());
        btnHapus.addActionListener(e -> aksiHapusTPS());
        btnReset.addActionListener(e -> resetFormTPS());

        panelTombol.add(btnTambah);
        panelTombol.add(btnUbah);
        panelTombol.add(btnHapus);
        panelTombol.add(btnReset);

        gbc.gridx = 0;
        gbc.gridy = 3;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(10, 4, 4, 4);
        panel.add(panelTombol, gbc);

        return panel;
    }

    private JPanel buatPanelInputSampah() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(), "Input Sampah & Hitung Prioritas (FR-02 & FR-03)",
                TitledBorder.LEFT, TitledBorder.TOP, new Font("SansSerif", Font.BOLD, 12)
        ));

        cmbPilihTPSInput = new JComboBox<>();
        cmbPilihTPSInput.setPrototypeDisplayValue("TPS-01 | TPS Pasar Cikurubuk");
        txtBeratSampah = new JTextField(16);
        cmbJenisSampah = new JComboBox<>(new String[]{"ORGANIK", "ANORGANIK", "B3"});

        cardAtributLayout = new CardLayout();
        panelAtributDinamis = new JPanel(cardAtributLayout);

        spnHariPenumpukan = new JSpinner(new SpinnerNumberModel(1, 1, 30, 1));
        panelAtributDinamis.add(buatBarisAtribut("Lama Penumpukan (hari):", spnHariPenumpukan), "ORGANIK");

        cmbKategoriDaurUlang = new JComboBox<>(new String[]{"Plastik", "Kertas", "Logam", "Kaca", "Campuran"});
        cmbKategoriDaurUlang.setEditable(true);
        panelAtributDinamis.add(buatBarisAtribut("Kategori Daur Ulang:", cmbKategoriDaurUlang), "ANORGANIK");

        cmbTingkatBahaya = new JComboBox<>(new Integer[]{1, 2, 3, 4, 5});
        panelAtributDinamis.add(buatBarisAtribut("Tingkat Bahaya (1-5):", cmbTingkatBahaya), "B3");

        cmbJenisSampah.addActionListener(e -> {
            String jenis = (String) cmbJenisSampah.getSelectedItem();
            if (jenis != null) {
                cardAtributLayout.show(panelAtributDinamis, jenis);
            }
        });

        GridBagConstraints gbc = buatGbcStandar();
        tambahBarisForm(panel, gbc, 0, "TPS Tujuan:", cmbPilihTPSInput);
        tambahBarisForm(panel, gbc, 1, "Berat Sampah (kg):", txtBeratSampah);
        tambahBarisForm(panel, gbc, 2, "Jenis Sampah:", cmbJenisSampah);

        gbc.gridx = 0;
        gbc.gridy = 3;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(4, 4, 4, 4);
        panel.add(panelAtributDinamis, gbc);

        JButton btnTambahSampah = new JButton("Simpan Sampah ke TPS");
        btnTambahSampah.setFont(new Font("SansSerif", Font.BOLD, 12));
        btnTambahSampah.addActionListener(e -> aksiTambahSampah());

        gbc.gridy = 4;
        gbc.insets = new Insets(10, 4, 4, 4);
        panel.add(btnTambahSampah, gbc);

        return panel;
    }

    private JPanel buatBarisAtribut(String label, Component komponen) {
        JPanel p = new JPanel(new BorderLayout(8, 0));
        JLabel lbl = new JLabel(label);
        lbl.setPreferredSize(new Dimension(145, 24));
        p.add(lbl, BorderLayout.WEST);
        p.add(komponen, BorderLayout.CENTER);
        return p;
    }

    // =========================================================================
    // TAB 2: MANAJEMEN ARMADA KENDARAAN
    // =========================================================================

    private JPanel buatTabArmada() {
        JPanel tab = new JPanel(new BorderLayout(10, 10));
        tab.setBorder(new EmptyBorder(10, 10, 10, 10));

        modelTabelArmada = buatModelTabelTidakBisaDiedit(new String[]{
                "ID Kendaraan", "No. Plat", "Jenis Kendaraan", "Kapasitas Muat (kg)", "Status"
        });
        tabelArmada = new JTable(modelTabelArmada);
        konfigurasiTabelDasar(tabelArmada);
        tabelArmada.getColumnModel().getColumn(4).setCellRenderer(new StatusArmadaCellRenderer());
        tabelArmada.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                aksiPilihBarisArmada();
            }
        });

        JScrollPane scrollArmada = new JScrollPane(tabelArmada);
        scrollArmada.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(), "Daftar Armada Kendaraan Pengangkut (FR-05)",
                TitledBorder.LEFT, TitledBorder.TOP, new Font("SansSerif", Font.BOLD, 12)
        ));

        JPanel panelForm = new JPanel(new GridBagLayout());
        panelForm.setPreferredSize(new Dimension(360, 400));
        panelForm.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(), "Kelola Data Armada",
                TitledBorder.LEFT, TitledBorder.TOP, new Font("SansSerif", Font.BOLD, 12)
        ));

        txtIdKendaraan = new JTextField(16);
        txtIdKendaraan.setToolTipText("Kosongkan saat menambah armada baru untuk ID otomatis (KND-XX)");
        txtNoPlat = new JTextField(16);
        cmbJenisKendaraan = new JComboBox<>(new String[]{
                "Dump Truck", "Truk Kompaktor Besar", "Truk Arm-Roll", "Roda 3", "Motor Sampah Roda 3"
        });
        cmbJenisKendaraan.setEditable(true);
        txtKapasitasArmada = new JTextField(16);
        cmbStatusArmada = new JComboBox<>(new String[]{"TERSEDIA", "PERAWATAN", "BERTUGAS"});

        GridBagConstraints gbc = buatGbcStandar();
        tambahBarisForm(panelForm, gbc, 0, "ID Kendaraan (opsional):", txtIdKendaraan);
        tambahBarisForm(panelForm, gbc, 1, "No. Plat:", txtNoPlat);
        tambahBarisForm(panelForm, gbc, 2, "Jenis Kendaraan:", cmbJenisKendaraan);
        tambahBarisForm(panelForm, gbc, 3, "Kapasitas Muat (kg):", txtKapasitasArmada);
        tambahBarisForm(panelForm, gbc, 4, "Status Operasional:", cmbStatusArmada);

        JPanel panelTombol = new JPanel(new GridLayout(2, 2, 6, 6));
        JButton btnTambah = new JButton("Tambah Armada");
        JButton btnUbah = new JButton("Ubah Armada");
        JButton btnHapus = new JButton("Hapus Armada");
        JButton btnReset = new JButton("Reset Form");

        btnTambah.addActionListener(e -> aksiTambahArmada());
        btnUbah.addActionListener(e -> aksiUbahArmada());
        btnHapus.addActionListener(e -> aksiHapusArmada());
        btnReset.addActionListener(e -> resetFormArmada());

        panelTombol.add(btnTambah);
        panelTombol.add(btnUbah);
        panelTombol.add(btnHapus);
        panelTombol.add(btnReset);

        gbc.gridx = 0;
        gbc.gridy = 5;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(12, 4, 4, 4);
        panelForm.add(panelTombol, gbc);

        gbc.gridy = 6;
        gbc.weighty = 1.0;
        panelForm.add(Box.createVerticalGlue(), gbc);

        tab.add(scrollArmada, BorderLayout.CENTER);
        tab.add(panelForm, BorderLayout.EAST);
        return tab;
    }

    // =========================================================================
    // TAB 3: PENJADWALAN PRIORITAS, KONFIRMASI SUPIR & LAPORAN
    // =========================================================================

    private JPanel buatTabPenjadwalan() {
        JPanel tab = new JPanel(new BorderLayout(10, 10));
        tab.setBorder(new EmptyBorder(10, 10, 10, 10));

        // Bagian Atas: Antrean Prioritas (kiri) + Form Penugasan (kanan)
        modelAntreanPrioritas = buatModelTabelTidakBisaDiedit(new String[]{
                "Prioritas #", "ID TPS", "Nama Lokasi", "Berat (kg)", "Persentase (%)", "Skor Prioritas", "Status"
        });
        tabelAntreanPrioritas = new JTable(modelAntreanPrioritas);
        konfigurasiTabelDasar(tabelAntreanPrioritas);
        tabelAntreanPrioritas.getColumnModel().getColumn(6).setCellRenderer(new StatusTpsCellRenderer());
        tabelAntreanPrioritas.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int baris = tabelAntreanPrioritas.getSelectedRow();
                if (baris >= 0) {
                    String idTPS = (String) modelAntreanPrioritas.getValueAt(baris, 1);
                    pilihItemComboDenganAwalan(cmbTpsJadwal, idTPS);
                }
            }
        });

        JScrollPane scrollAntrean = new JScrollPane(tabelAntreanPrioritas);
        scrollAntrean.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(), "Antrean Prioritas Pengangkutan - PriorityQueue (FR-06)",
                TitledBorder.LEFT, TitledBorder.TOP, new Font("SansSerif", Font.BOLD, 12)
        ));

        JPanel panelPenugasan = buatPanelBuatPenugasan();

        JPanel panelAtas = new JPanel(new BorderLayout(10, 0));
        panelAtas.add(scrollAntrean, BorderLayout.CENTER);
        panelAtas.add(panelPenugasan, BorderLayout.EAST);

        // Bagian Bawah: Daftar Penugasan & Tugas Supir + Tombol Konfirmasi / Batal / Laporan
        modelRiwayatJadwal = buatModelTabelTidakBisaDiedit(new String[]{
                "ID Jadwal", "Tanggal", "TPS Tujuan", "Armada (No Plat)", "Supir", "Volume (kg)", "Status Jadwal"
        });
        tabelRiwayatJadwal = new JTable(modelRiwayatJadwal);
        konfigurasiTabelDasar(tabelRiwayatJadwal);
        tabelRiwayatJadwal.getColumnModel().getColumn(6).setCellRenderer(new StatusJadwalCellRenderer());

        JScrollPane scrollRiwayat = new JScrollPane(tabelRiwayatJadwal);

        JPanel panelAksiJadwal = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        JButton btnSelesai = new JButton("Konfirmasi Selesai Pengangkutan (Supir)");
        btnSelesai.setFont(new Font("SansSerif", Font.BOLD, 12));
        JButton btnBatal = new JButton("Batalkan Jadwal");
        JButton btnLaporan = new JButton("Lihat & Cetak Laporan Ringkasan (FR-08)");
        btnLaporan.setFont(new Font("SansSerif", Font.BOLD, 12));

        btnSelesai.addActionListener(e -> aksiKonfirmasiSelesai());
        btnBatal.addActionListener(e -> aksiBatalkanJadwal());
        btnLaporan.addActionListener(e -> tampilkanDialogLaporan());

        panelAksiJadwal.add(btnSelesai);
        panelAksiJadwal.add(btnBatal);
        panelAksiJadwal.add(Box.createHorizontalStrut(20));
        panelAksiJadwal.add(btnLaporan);

        JPanel panelBawah = new JPanel(new BorderLayout(4, 4));
        panelBawah.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(), "Tugas Supir & Riwayat Pengangkutan (UC6, UC7 & FR-08)",
                TitledBorder.LEFT, TitledBorder.TOP, new Font("SansSerif", Font.BOLD, 12)
        ));
        panelBawah.add(scrollRiwayat, BorderLayout.CENTER);
        panelBawah.add(panelAksiJadwal, BorderLayout.SOUTH);

        JSplitPane splitVertikal = new JSplitPane(JSplitPane.VERTICAL_SPLIT, panelAtas, panelBawah);
        splitVertikal.setResizeWeight(0.46);
        tab.add(splitVertikal, BorderLayout.CENTER);
        return tab;
    }

    private JPanel buatPanelBuatPenugasan() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setPreferredSize(new Dimension(410, 240));
        panel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(), "Buat Jadwal Penugasan (FR-07 / UC5)",
                TitledBorder.LEFT, TitledBorder.TOP, new Font("SansSerif", Font.BOLD, 12)
        ));

        cmbTpsJadwal = new JComboBox<>();
        cmbTpsJadwal.setPrototypeDisplayValue("TPS-01 | TPS Pasar Cikurubuk (0.0 kg)");
        cmbArmadaJadwal = new JComboBox<>();
        cmbArmadaJadwal.setPrototypeDisplayValue("Z-1357-FLY | Dump Truck (Maks 2000 kg)");
        txtNamaSupir = new JTextField(16);

        GridBagConstraints gbc = buatGbcStandar();
        tambahBarisForm(panel, gbc, 0, "TPS Tujuan:", cmbTpsJadwal);
        tambahBarisForm(panel, gbc, 1, "Armada Tersedia:", cmbArmadaJadwal);
        tambahBarisForm(panel, gbc, 2, "Nama Supir:", txtNamaSupir);

        JButton btnBuatJadwal = new JButton("Terbitkan Jadwal Pengangkutan");
        btnBuatJadwal.setFont(new Font("SansSerif", Font.BOLD, 12));
        btnBuatJadwal.addActionListener(e -> aksiBuatPenugasan());

        gbc.gridx = 0;
        gbc.gridy = 3;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(12, 4, 4, 4);
        panel.add(btnBuatJadwal, gbc);

        gbc.gridy = 4;
        gbc.weighty = 1.0;
        panel.add(Box.createVerticalGlue(), gbc);
        return panel;
    }

    // =========================================================================
    // AKSI PENGGUNA (EVENT HANDLERS)
    // =========================================================================

    private void aksiPilihBarisTPS() {
        int baris = tabelTPS.getSelectedRow();
        if (baris < 0) {
            return;
        }
        String idTPS = (String) modelTabelTPS.getValueAt(baris, 0);
        TempatPenampungan tps = manager.cariTPS(idTPS);
        if (tps == null) {
            return;
        }
        txtIdTPS.setText(tps.getIdTPS());
        txtIdTPS.setEditable(false);
        txtNamaLokasi.setText(tps.getNamaLokasi());
        txtKapasitasTPS.setText(String.valueOf(tps.getKapasitasMaksKg()));
        pilihItemComboDenganAwalan(cmbPilihTPSInput, tps.getIdTPS());
        muatDetailSampah(tps);
    }

    private void aksiTambahTPS() {
        try {
            String id = txtIdTPS.getText().trim();
            String lokasi = txtNamaLokasi.getText().trim();
            double kapasitas = parseAngkaPositif(txtKapasitasTPS.getText(), "Kapasitas Maks");

            TempatPenampungan tps = new TempatPenampungan(id, lokasi, kapasitas);
            manager.tambahTPS(tps);
            refreshSemuaData();
            resetFormTPS();
            tampilkanInfo("TPS " + tps.getIdTPS() + " berhasil ditambahkan.");
        } catch (SmartWasteException | IllegalArgumentException ex) {
            tampilkanError(ex.getMessage());
        }
    }

    private void aksiUbahTPS() {
        try {
            String id = txtIdTPS.getText().trim();
            if (id.isEmpty()) {
                tampilkanPeringatan("Pilih TPS dari tabel terlebih dahulu untuk diubah.");
                return;
            }
            String lokasi = txtNamaLokasi.getText().trim();
            double kapasitas = parseAngkaPositif(txtKapasitasTPS.getText(), "Kapasitas Maks");

            manager.ubahTPS(id, lokasi, kapasitas);
            refreshSemuaData();
            tampilkanInfo("Data TPS " + id + " berhasil diperbarui.");
        } catch (SmartWasteException | IllegalArgumentException ex) {
            tampilkanError(ex.getMessage());
        }
    }

    private void aksiHapusTPS() {
        String id = txtIdTPS.getText().trim();
        if (id.isEmpty()) {
            tampilkanPeringatan("Pilih TPS dari tabel yang akan dihapus.");
            return;
        }
        int konfirmasi = JOptionPane.showConfirmDialog(this,
                "Yakin ingin menghapus TPS " + id + "?",
                "Konfirmasi Hapus TPS", JOptionPane.YES_NO_OPTION);
        if (konfirmasi != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            manager.hapusTPS(id);
            refreshSemuaData();
            resetFormTPS();
            tampilkanInfo("TPS " + id + " berhasil dihapus.");
        } catch (SmartWasteException ex) {
            tampilkanError(ex.getMessage());
        }
    }

    private void resetFormTPS() {
        txtIdTPS.setText("");
        txtIdTPS.setEditable(true);
        txtNamaLokasi.setText("");
        txtKapasitasTPS.setText("");
        tabelTPS.clearSelection();
        modelDetailSampah.setRowCount(0);
        lblJudulDetailTPS.setText("Pilih baris TPS di atas untuk melihat rincian sampah tertampung.");
    }

    private void aksiTambahSampah() {
        String itemTPS = (String) cmbPilihTPSInput.getSelectedItem();
        if (itemTPS == null) {
            tampilkanPeringatan("Belum ada TPS tersedia.");
            return;
        }
        String idTPS = ekstrakKodeAwal(itemTPS);
        String jenis = (String) cmbJenisSampah.getSelectedItem();

        try {
            double berat = parseAngkaPositif(txtBeratSampah.getText(), "Berat Sampah");
            String detail;
            if ("ORGANIK".equals(jenis)) {
                detail = String.valueOf(spnHariPenumpukan.getValue());
            } else if ("ANORGANIK".equals(jenis)) {
                Object val = cmbKategoriDaurUlang.getSelectedItem();
                detail = (val != null) ? val.toString().trim() : "Campuran";
            } else {
                detail = String.valueOf(cmbTingkatBahaya.getSelectedItem());
            }

            Sampah sampah = manager.prosesTambahSampah(idTPS, berat, jenis, detail);
            TempatPenampungan tps = manager.cariTPS(idTPS);
            refreshSemuaData();
            txtBeratSampah.setText("");
            if (tps != null) {
                muatDetailSampah(tps);
                if ("SIAP_ANGKUT".equalsIgnoreCase(tps.getStatus()) || "PENUH".equalsIgnoreCase(tps.getStatus())) {
                    tampilkanPeringatan("PERINGATAN KRITIS (FR-04)!\n"
                            + "TPS " + tps.getNamaLokasi() + " mencapai "
                            + String.format("%.1f%%", tps.getPersentaseKapasitas())
                            + " (" + tps.getStatus() + ").\n"
                            + "Skor prioritas sampah baru: " + String.format("%.1f", sampah.hitungPrioritas())
                            + "\nSegera jadwalkan pengangkutan pada Tab Penjadwalan.");
                    return;
                }
            }
            tampilkanInfo("Sampah " + sampah.getIdSampah() + " berhasil ditambahkan.\nSkor prioritas: "
                    + String.format("%.1f", sampah.hitungPrioritas()));
        } catch (KapasitasPenuhException ex) {
            tampilkanError("KAPASITAS TPS PENUH!\n" + ex.getMessage());
        } catch (SmartWasteException | IllegalArgumentException ex) {
            tampilkanError(ex.getMessage());
        }
    }

    private void aksiPilihBarisArmada() {
        int baris = tabelArmada.getSelectedRow();
        if (baris < 0) {
            return;
        }
        String noPlat = (String) modelTabelArmada.getValueAt(baris, 1);
        KendaraanPengangkut armada = manager.cariArmada(noPlat);
        if (armada == null) {
            return;
        }
        txtIdKendaraan.setText(armada.getIdKendaraan());
        txtIdKendaraan.setEditable(false);
        txtNoPlat.setText(armada.getNoPlat());
        cmbJenisKendaraan.setSelectedItem(armada.getJenisKendaraan());
        txtKapasitasArmada.setText(String.valueOf(armada.getKapasitasMuatKg()));
        cmbStatusArmada.setSelectedItem(armada.getStatus());
    }

    private void aksiTambahArmada() {
        try {
            String idKendaraan = txtIdKendaraan.getText().trim();
            String noPlat = txtNoPlat.getText().trim();
            Object jenisObj = cmbJenisKendaraan.getSelectedItem();
            String jenis = (jenisObj != null) ? jenisObj.toString().trim() : "";
            double kapasitas = parseAngkaPositif(txtKapasitasArmada.getText(), "Kapasitas Muat");

            KendaraanPengangkut armada = idKendaraan.isEmpty()
                    ? new KendaraanPengangkut(noPlat, jenis, kapasitas)
                    : new KendaraanPengangkut(idKendaraan, noPlat, jenis, kapasitas);

            String statusDipilih = (String) cmbStatusArmada.getSelectedItem();
            if ("PERAWATAN".equalsIgnoreCase(statusDipilih)) {
                armada.setStatus("PERAWATAN");
            }

            manager.tambahArmada(armada);
            refreshSemuaData();
            resetFormArmada();
            tampilkanInfo("Armada " + armada.getNoPlat() + " (" + armada.getIdKendaraan() + ") berhasil ditambahkan.");
        } catch (SmartWasteException | IllegalArgumentException ex) {
            tampilkanError(ex.getMessage());
        }
    }

    private void aksiUbahArmada() {
        int baris = tabelArmada.getSelectedRow();
        if (baris < 0) {
            tampilkanPeringatan("Pilih armada dari tabel terlebih dahulu untuk diubah.");
            return;
        }
        String noPlatLama = (String) modelTabelArmada.getValueAt(baris, 1);
        try {
            String noPlatBaru = txtNoPlat.getText().trim();
            Object jenisObj = cmbJenisKendaraan.getSelectedItem();
            String jenisBaru = (jenisObj != null) ? jenisObj.toString().trim() : "";
            double kapasitasBaru = parseAngkaPositif(txtKapasitasArmada.getText(), "Kapasitas Muat");
            String statusBaru = (String) cmbStatusArmada.getSelectedItem();

            manager.ubahArmada(noPlatLama, noPlatBaru, jenisBaru, kapasitasBaru, statusBaru);
            refreshSemuaData();
            resetFormArmada();
            tampilkanInfo("Data armada berhasil diperbarui.");
        } catch (SmartWasteException | IllegalArgumentException ex) {
            tampilkanError(ex.getMessage());
        }
    }

    private void aksiHapusArmada() {
        int baris = tabelArmada.getSelectedRow();
        if (baris < 0) {
            tampilkanPeringatan("Pilih armada dari tabel yang akan dihapus.");
            return;
        }
        String noPlat = (String) modelTabelArmada.getValueAt(baris, 1);
        int konfirmasi = JOptionPane.showConfirmDialog(this,
                "Yakin ingin menghapus armada " + noPlat + "?",
                "Konfirmasi Hapus Armada", JOptionPane.YES_NO_OPTION);
        if (konfirmasi != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            manager.hapusArmada(noPlat);
            refreshSemuaData();
            resetFormArmada();
            tampilkanInfo("Armada " + noPlat + " berhasil dihapus.");
        } catch (SmartWasteException ex) {
            tampilkanError(ex.getMessage());
        }
    }

    private void resetFormArmada() {
        txtIdKendaraan.setText("");
        txtIdKendaraan.setEditable(true);
        txtNoPlat.setText("");
        cmbJenisKendaraan.setSelectedIndex(0);
        txtKapasitasArmada.setText("");
        cmbStatusArmada.setSelectedItem("TERSEDIA");
        tabelArmada.clearSelection();
    }

    private void aksiBuatPenugasan() {
        String itemTPS = (String) cmbTpsJadwal.getSelectedItem();
        String itemArmada = (String) cmbArmadaJadwal.getSelectedItem();
        String supir = txtNamaSupir.getText().trim();

        if (itemTPS == null) {
            tampilkanPeringatan("Belum ada TPS yang terdaftar.");
            return;
        }
        if (itemArmada == null) {
            tampilkanPeringatan("Tidak ada armada berstatus TERSEDIA saat ini.");
            return;
        }
        if (supir.isEmpty()) {
            tampilkanPeringatan("Nama supir harus diisi.");
            return;
        }

        String idTPS = ekstrakKodeAwal(itemTPS);
        String noPlat = ekstrakKodeAwal(itemArmada);

        try {
            JadwalPengangkutan jadwal = manager.buatPenugasan(idTPS, noPlat, supir);
            refreshSemuaData();
            txtNamaSupir.setText("");
            tampilkanInfo("Penugasan berhasil diterbitkan!\n"
                    + "ID Jadwal : " + jadwal.getIdJadwal() + "\n"
                    + "TPS Tujuan: " + jadwal.getTpsTujuan().getNamaLokasi() + "\n"
                    + "Armada    : " + jadwal.getArmada().getNoPlat() + "\n"
                    + "Supir     : " + jadwal.getNamaSupir());
        } catch (OverloadKendaraanException ex) {
            tampilkanError("PERINGATAN OVERLOAD KENDARAAN!\n" + ex.getMessage()
                    + "\nSilakan pilih armada dengan kapasitas muat lebih besar.");
        } catch (SmartWasteException ex) {
            tampilkanError(ex.getMessage());
        }
    }

    private void aksiKonfirmasiSelesai() {
        int baris = tabelRiwayatJadwal.getSelectedRow();
        if (baris < 0) {
            tampilkanPeringatan("Pilih baris jadwal berstatus TERJADWAL pada tabel terlebih dahulu.");
            return;
        }
        String idJadwal = (String) modelRiwayatJadwal.getValueAt(baris, 0);
        try {
            manager.konfirmasiSelesai(idJadwal);
            refreshSemuaData();
            tampilkanInfo("Pengangkutan " + idJadwal + " selesai dikonfirmasi!\n"
                    + "TPS telah dikosongkan (KOSONG) dan armada kembali TERSEDIA.");
        } catch (SmartWasteException ex) {
            tampilkanError(ex.getMessage());
        }
    }

    private void aksiBatalkanJadwal() {
        int baris = tabelRiwayatJadwal.getSelectedRow();
        if (baris < 0) {
            tampilkanPeringatan("Pilih baris jadwal berstatus TERJADWAL yang akan dibatalkan.");
            return;
        }
        String idJadwal = (String) modelRiwayatJadwal.getValueAt(baris, 0);
        int konfirmasi = JOptionPane.showConfirmDialog(this,
                "Batalkan jadwal penugasan " + idJadwal + "?",
                "Konfirmasi Pembatalan", JOptionPane.YES_NO_OPTION);
        if (konfirmasi != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            manager.batalkanJadwal(idJadwal);
            refreshSemuaData();
            tampilkanInfo("Jadwal " + idJadwal + " telah dibatalkan dan armada kembali TERSEDIA.");
        } catch (SmartWasteException ex) {
            tampilkanError(ex.getMessage());
        }
    }

    private void tampilkanDialogLaporan() {
        String teksLaporan = manager.buatTeksLaporanRingkasan();

        JDialog dialog = new JDialog(this, "Laporan Ringkasan Pengelolaan Sampah (FR-08)", true);
        dialog.setSize(760, 540);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout(8, 8));

        JTextArea areaLaporan = new JTextArea(teksLaporan);
        areaLaporan.setEditable(false);
        areaLaporan.setFont(new Font("Monospaced", Font.PLAIN, 12));
        areaLaporan.setMargin(new Insets(10, 12, 10, 12));

        JPanel panelTombol = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        JButton btnSimpan = new JButton("Simpan ke File (.txt)");
        JButton btnCetak = new JButton("Cetak (Print)");
        JButton btnTutup = new JButton("Tutup");

        btnSimpan.addActionListener(e -> simpanLaporanKeFile(dialog, teksLaporan));
        btnCetak.addActionListener(e -> {
            try {
                areaLaporan.print();
            } catch (PrinterException ex) {
                tampilkanError("Gagal mencetak laporan: " + ex.getMessage());
            }
        });
        btnTutup.addActionListener(e -> dialog.dispose());

        panelTombol.add(btnSimpan);
        panelTombol.add(btnCetak);
        panelTombol.add(btnTutup);

        dialog.add(new JScrollPane(areaLaporan), BorderLayout.CENTER);
        dialog.add(panelTombol, BorderLayout.SOUTH);
        dialog.setVisible(true);
    }

    private void simpanLaporanKeFile(Component parent, String isiLaporan) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Simpan Laporan Ringkasan Smart Waste");
        chooser.setSelectedFile(new File("laporan_smart_waste.txt"));
        chooser.setFileFilter(new FileNameExtensionFilter("Berkas Teks (*.txt)", "txt"));

        if (chooser.showSaveDialog(parent) == JFileChooser.APPROVE_OPTION) {
            File file = chooser.getSelectedFile();
            try (FileWriter writer = new FileWriter(file, StandardCharsets.UTF_8)) {
                writer.write(isiLaporan);
                JOptionPane.showMessageDialog(parent,
                        "Laporan berhasil disimpan ke:\n" + file.getAbsolutePath(),
                        "Sukses", JOptionPane.INFORMATION_MESSAGE);
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(parent,
                        "Gagal menyimpan berkas: " + ex.getMessage(),
                        "Kesalahan", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    // =========================================================================
    // PEMBARUAN DATA TAMPILAN
    // =========================================================================

    private void refreshSemuaData() {
        perbaruiStatusKoneksiBadge();
        muatTabelTPS();
        muatDetailSampahTerpilihAtauKosong();
        muatTabelArmada();
        muatAntreanPrioritas();
        muatTabelJadwal();
        muatComboPilihan();
        perbaruiStatusBar();
    }

    private void perbaruiStatusKoneksiBadge() {
        if (manager.isModeDatabase()) {
            lblStatusKoneksi.setText("DB: MySQL (db_smart_waste)");
            lblStatusKoneksi.setBackground(WARNA_AMAN_BG);
            lblStatusKoneksi.setForeground(WARNA_AMAN_FG);
        } else {
            lblStatusKoneksi.setText("Mode: In-Memory (Offline)");
            lblStatusKoneksi.setBackground(WARNA_WASPADA_BG);
            lblStatusKoneksi.setForeground(WARNA_WASPADA_FG);
        }
    }

    private void muatTabelTPS() {
        modelTabelTPS.setRowCount(0);
        for (TempatPenampungan tps : manager.getDaftarTPS()) {
            modelTabelTPS.addRow(new Object[]{
                    tps.getIdTPS(),
                    tps.getNamaLokasi(),
                    String.format("%.1f", tps.getKapasitasMaksKg()),
                    String.format("%.1f", tps.hitungTotalBerat()),
                    String.format("%.1f%%", tps.getPersentaseKapasitas()),
                    String.format("%.1f", tps.hitungTotalSkorPrioritas()),
                    tps.getStatus()
            });
        }
    }

    private void muatDetailSampahTerpilihAtauKosong() {
        int baris = tabelTPS.getSelectedRow();
        if (baris >= 0) {
            String idTPS = (String) modelTabelTPS.getValueAt(baris, 0);
            TempatPenampungan tps = manager.cariTPS(idTPS);
            if (tps != null) {
                muatDetailSampah(tps);
                return;
            }
        }
        modelDetailSampah.setRowCount(0);
        lblJudulDetailTPS.setText("Pilih baris TPS di atas untuk melihat rincian sampah tertampung.");
    }

    private void muatDetailSampah(TempatPenampungan tps) {
        modelDetailSampah.setRowCount(0);
        lblJudulDetailTPS.setText("Detail TPS " + tps.getIdTPS() + " - " + tps.getNamaLokasi()
                + " (" + tps.getDaftarSampah().size() + " entri sampah)");
        for (Sampah s : tps.getDaftarSampah()) {
            String kategoriDanDetail = s.getJenis();
            if (s instanceof SampahOrganik) {
                kategoriDanDetail += " (" + ((SampahOrganik) s).getHariPenumpukan() + " hari)";
            }
            modelDetailSampah.addRow(new Object[]{
                    s.getIdSampah(),
                    kategoriDanDetail,
                    String.format("%.1f", s.getBeratKg()),
                    String.format("%.1f", s.hitungPrioritas()),
                    formatTanggalWaktu.format(s.getTanggalMasuk())
            });
        }
    }

    private void muatTabelArmada() {
        modelTabelArmada.setRowCount(0);
        for (KendaraanPengangkut k : manager.getDaftarArmada()) {
            modelTabelArmada.addRow(new Object[]{
                    k.getIdKendaraan(),
                    k.getNoPlat(),
                    k.getJenisKendaraan(),
                    String.format("%.1f", k.getKapasitasMuatKg()),
                    k.getStatus()
            });
        }
    }

    private void muatAntreanPrioritas() {
        modelAntreanPrioritas.setRowCount(0);
        PriorityQueue<TempatPenampungan> pq = manager.getAntreanPrioritas();
        int urutan = 1;
        while (!pq.isEmpty()) {
            TempatPenampungan tps = pq.poll();
            modelAntreanPrioritas.addRow(new Object[]{
                    "#" + urutan++,
                    tps.getIdTPS(),
                    tps.getNamaLokasi(),
                    String.format("%.1f", tps.hitungTotalBerat()),
                    String.format("%.1f%%", tps.getPersentaseKapasitas()),
                    String.format("%.1f", tps.hitungTotalSkorPrioritas()),
                    tps.getStatus()
            });
        }
    }

    private void muatTabelJadwal() {
        modelRiwayatJadwal.setRowCount(0);
        for (JadwalPengangkutan j : manager.getRiwayatJadwal()) {
            modelRiwayatJadwal.addRow(new Object[]{
                    j.getIdJadwal(),
                    formatTanggal.format(j.getTanggalTugas()),
                    j.getTpsTujuan().getIdTPS() + " - " + j.getTpsTujuan().getNamaLokasi(),
                    j.getArmada().getNoPlat(),
                    j.getNamaSupir(),
                    String.format("%.1f", j.getVolumeKg()),
                    j.getStatusJadwal()
            });
        }
    }

    private void muatComboPilihan() {
        Object tpsInputSebelumnya = cmbPilihTPSInput.getSelectedItem();
        cmbPilihTPSInput.removeAllItems();
        for (TempatPenampungan tps : manager.getDaftarTPS()) {
            cmbPilihTPSInput.addItem(tps.getIdTPS() + " | " + tps.getNamaLokasi());
        }
        if (tpsInputSebelumnya != null) {
            pilihItemComboDenganAwalan(cmbPilihTPSInput, ekstrakKodeAwal(tpsInputSebelumnya.toString()));
        }

        Object tpsJadwalSebelumnya = cmbTpsJadwal.getSelectedItem();
        cmbTpsJadwal.removeAllItems();
        // Tampilkan TPS berisi sampah terurut dari PriorityQueue lebih dulu, lalu TPS kosong
        PriorityQueue<TempatPenampungan> pq = manager.getAntreanPrioritas();
        while (!pq.isEmpty()) {
            TempatPenampungan tps = pq.poll();
            cmbTpsJadwal.addItem(tps.getIdTPS() + " | " + tps.getNamaLokasi()
                    + " (" + String.format("%.1f kg - %s", tps.hitungTotalBerat(), tps.getStatus()) + ")");
        }
        for (TempatPenampungan tps : manager.getDaftarTPS()) {
            if (tps.hitungTotalBerat() <= 0) {
                cmbTpsJadwal.addItem(tps.getIdTPS() + " | " + tps.getNamaLokasi()
                        + " (" + String.format("%.1f kg - %s", 0.0, tps.getStatus()) + ")");
            }
        }
        if (tpsJadwalSebelumnya != null) {
            pilihItemComboDenganAwalan(cmbTpsJadwal, ekstrakKodeAwal(tpsJadwalSebelumnya.toString()));
        }

        cmbArmadaJadwal.removeAllItems();
        for (KendaraanPengangkut k : manager.getDaftarArmada()) {
            if ("TERSEDIA".equalsIgnoreCase(k.getStatus())) {
                cmbArmadaJadwal.addItem(k.getNoPlat() + " | " + k.getJenisKendaraan()
                        + " (Maks " + String.format("%.0f", k.getKapasitasMuatKg()) + " kg)");
            }
        }
    }

    private void perbaruiStatusBar() {
        int tpsKritis = 0;
        for (TempatPenampungan tps : manager.getDaftarTPS()) {
            if (tps.getPersentaseKapasitas() >= 80.0) {
                tpsKritis++;
            }
        }
        int armadaTersedia = 0;
        for (KendaraanPengangkut k : manager.getDaftarArmada()) {
            if ("TERSEDIA".equalsIgnoreCase(k.getStatus())) {
                armadaTersedia++;
            }
        }
        lblRingkasanStatus.setText(String.format(
                "Total TPS: %d (Kritis: %d) | Sampah Tertampung: %.1f kg | Armada Tersedia: %d/%d | Pengangkutan Selesai: %d (%.1f kg)",
                manager.getDaftarTPS().size(),
                tpsKritis,
                manager.hitungTotalVolumeTertampung(),
                armadaTersedia,
                manager.getDaftarArmada().size(),
                manager.hitungJumlahPengangkutanSelesai(),
                manager.hitungTotalVolumeTerangkut()
        ));
    }

    // =========================================================================
    // HELPER UI & RENDERER STATUS WARNA (NFR-01)
    // =========================================================================

    private DefaultTableModel buatModelTabelTidakBisaDiedit(String[] kolom) {
        return new DefaultTableModel(kolom, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private void konfigurasiTabelDasar(JTable tabel) {
        tabel.setRowHeight(26);
        tabel.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabel.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 12));
    }

    private GridBagConstraints buatGbcStandar() {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.weightx = 1.0;
        return gbc;
    }

    private void tambahBarisForm(JPanel panel, GridBagConstraints gbc, int baris, String label, Component field) {
        gbc.gridy = baris;
        gbc.gridx = 0;
        gbc.gridwidth = 1;
        gbc.weightx = 0.35;
        JLabel lbl = new JLabel(label);
        panel.add(lbl, gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.65;
        panel.add(field, gbc);
    }

    private double parseAngkaPositif(String teks, String namaField) {
        if (teks == null || teks.trim().isEmpty()) {
            throw new IllegalArgumentException(namaField + " tidak boleh kosong.");
        }
        try {
            double nilai = Double.parseDouble(teks.trim().replace(',', '.'));
            if (nilai <= 0) {
                throw new IllegalArgumentException(namaField + " harus lebih besar dari 0.");
            }
            return nilai;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(namaField + " harus berupa angka yang valid.");
        }
    }

    private String ekstrakKodeAwal(String teksCombo) {
        int idx = teksCombo.indexOf(" | ");
        return (idx > 0) ? teksCombo.substring(0, idx).trim() : teksCombo.trim();
    }

    private void pilihItemComboDenganAwalan(JComboBox<String> combo, String awalan) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            String item = combo.getItemAt(i);
            if (ekstrakKodeAwal(item).equalsIgnoreCase(awalan)) {
                combo.setSelectedIndex(i);
                return;
            }
        }
    }

    private void tampilkanInfo(String pesan) {
        JOptionPane.showMessageDialog(this, pesan, "Informasi", JOptionPane.INFORMATION_MESSAGE);
    }

    private void tampilkanPeringatan(String pesan) {
        JOptionPane.showMessageDialog(this, pesan, "Peringatan", JOptionPane.WARNING_MESSAGE);
    }

    private void tampilkanError(String pesan) {
        JOptionPane.showMessageDialog(this, pesan, "Kesalahan Validasi", JOptionPane.ERROR_MESSAGE);
    }

    /**
     * Renderer status TPS sesuai NFR-01:
     * Hijau = KOSONG / NORMAL, Kuning = SIAP_ANGKUT (>= 80%), Merah = PENUH (100%).
     */
    private static class StatusTpsCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            setHorizontalAlignment(SwingConstants.CENTER);
            setFont(getFont().deriveFont(Font.BOLD));
            if (isSelected) {
                return c;
            }
            String status = (value != null) ? value.toString().toUpperCase() : "";
            if ("PENUH".equals(status)) {
                c.setBackground(WARNA_KRITIS_BG);
                c.setForeground(WARNA_KRITIS_FG);
            } else if ("SIAP_ANGKUT".equals(status)) {
                c.setBackground(WARNA_WASPADA_BG);
                c.setForeground(WARNA_WASPADA_FG);
            } else {
                c.setBackground(WARNA_AMAN_BG);
                c.setForeground(WARNA_AMAN_FG);
            }
            return c;
        }
    }

    private static class StatusArmadaCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            setHorizontalAlignment(SwingConstants.CENTER);
            setFont(getFont().deriveFont(Font.BOLD));
            if (isSelected) {
                return c;
            }
            String status = (value != null) ? value.toString().toUpperCase() : "";
            if ("TERSEDIA".equals(status)) {
                c.setBackground(WARNA_AMAN_BG);
                c.setForeground(WARNA_AMAN_FG);
            } else if ("BERTUGAS".equals(status)) {
                c.setBackground(WARNA_INFO_BG);
                c.setForeground(WARNA_INFO_FG);
            } else {
                c.setBackground(WARNA_KRITIS_BG);
                c.setForeground(WARNA_KRITIS_FG);
            }
            return c;
        }
    }

    private static class StatusJadwalCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            setHorizontalAlignment(SwingConstants.CENTER);
            setFont(getFont().deriveFont(Font.BOLD));
            if (isSelected) {
                return c;
            }
            String status = (value != null) ? value.toString().toUpperCase() : "";
            if ("SELESAI".equals(status)) {
                c.setBackground(WARNA_AMAN_BG);
                c.setForeground(WARNA_AMAN_FG);
            } else if ("TERJADWAL".equals(status)) {
                c.setBackground(WARNA_WASPADA_BG);
                c.setForeground(WARNA_WASPADA_FG);
            } else {
                c.setBackground(WARNA_KRITIS_BG);
                c.setForeground(WARNA_KRITIS_FG);
            }
            return c;
        }
    }
}
