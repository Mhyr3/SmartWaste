package smartwaste.service;

import smartwaste.database.SmartWasteDAO;
import smartwaste.exception.SmartWasteException;
import smartwaste.model.JadwalPengangkutan;
import smartwaste.model.KendaraanPengangkut;
import smartwaste.model.Sampah;
import smartwaste.model.SampahAnorganik;
import smartwaste.model.SampahB3;
import smartwaste.model.SampahOrganik;
import smartwaste.model.TempatPenampungan;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.PriorityQueue;

/**
 * Controller / Service utama sistem Smart Waste Collection System.
 * Mengelola koleksi ArrayList dan PriorityQueue, seluruh aturan bisnis,
 * pelaporan ringkasan volume sampah (FR-08), serta sinkronisasi ke MySQL melalui SmartWasteDAO.
 */
public class SmartWasteManager {
    private final List<TempatPenampungan> daftarTPS;
    private final List<KendaraanPengangkut> daftarArmada;
    private final List<JadwalPengangkutan> riwayatJadwal;
    private final SmartWasteDAO dao;
    private boolean modeDatabase;

    private int counterSampah = 1;
    private int counterKendaraan = 1;
    private int counterJadwal = 1;

    /**
     * Konstruktor default: mencoba terhubung dan memuat data dari MySQL (db_smart_waste),
     * dengan fallback otomatis ke mode in-memory jika koneksi database tidak tersedia.
     */
    public SmartWasteManager() {
        this(true);
    }

    /**
     * Konstruktor dengan opsi pengaktifan database (berguna untuk pengujian otomatis in-memory).
     *
     * @param gunakanDatabase true untuk menyinkronkan ke MySQL; false untuk mode in-memory murni
     */
    public SmartWasteManager(boolean gunakanDatabase) {
        this.daftarTPS = new ArrayList<>();
        this.daftarArmada = new ArrayList<>();
        this.riwayatJadwal = new ArrayList<>();
        this.dao = new SmartWasteDAO();
        this.modeDatabase = false;

        if (gunakanDatabase) {
            boolean berhasilMuat = dao.muatSemuaData(daftarTPS, daftarArmada, riwayatJadwal);
            if (berhasilMuat) {
                this.modeDatabase = true;
                if (daftarTPS.isEmpty() && daftarArmada.isEmpty()) {
                    inisialisasiDataAwalKeDatabase();
                }
                sinkronkanCounterId();
                return;
            }
        }

        inisialisasiDataAwal();
        sinkronkanCounterId();
    }

    private void inisialisasiDataAwal() {
        // Data TPS default sesuai rancangan & dokumentasi
        daftarTPS.add(new TempatPenampungan("TPS-01", "TPS Pasar Cikurubuk", 1000.0));
        daftarTPS.add(new TempatPenampungan("TPS-02", "TPS Kampus Unsil", 500.0));
        daftarTPS.add(new TempatPenampungan("TPS-03", "TPS RSUD Tasikmalaya", 800.0));

        // Data Armada default untuk mode in-memory
        daftarArmada.add(new KendaraanPengangkut("KND-01", "Z-8899-TA", "Truk Kompaktor Besar", 2000.0));
        daftarArmada.add(new KendaraanPengangkut("KND-02", "Z-4321-TB", "Truk Arm-Roll", 1200.0));
        daftarArmada.add(new KendaraanPengangkut("KND-03", "Z-1234-TC", "Motor Sampah Roda 3", 300.0));
    }

    private void inisialisasiDataAwalKeDatabase() {
        inisialisasiDataAwal();
        for (TempatPenampungan tps : daftarTPS) {
            try {
                dao.simpanTPS(tps);
            } catch (SmartWasteException e) {
                System.err.println("[DB Warning] Gagal seed TPS awal: " + e.getMessage());
            }
        }
        for (KendaraanPengangkut armada : daftarArmada) {
            try {
                dao.simpanArmada(armada);
            } catch (SmartWasteException e) {
                System.err.println("[DB Warning] Gagal seed armada awal: " + e.getMessage());
            }
        }
    }

    private void sinkronkanCounterId() {
        for (TempatPenampungan tps : daftarTPS) {
            for (Sampah s : tps.getDaftarSampah()) {
                counterSampah = Math.max(counterSampah, ekstrakNomorId(s.getIdSampah()) + 1);
            }
        }
        for (KendaraanPengangkut k : daftarArmada) {
            counterKendaraan = Math.max(counterKendaraan, ekstrakNomorId(k.getIdKendaraan()) + 1);
        }
        for (JadwalPengangkutan j : riwayatJadwal) {
            counterJadwal = Math.max(counterJadwal, ekstrakNomorId(j.getIdJadwal()) + 1);
        }
    }

    private int ekstrakNomorId(String id) {
        if (id == null) {
            return 0;
        }
        int idxStrip = id.lastIndexOf('-');
        if (idxStrip >= 0 && idxStrip < id.length() - 1) {
            try {
                return Integer.parseInt(id.substring(idxStrip + 1).trim());
            } catch (NumberFormatException ignored) {
                return 0;
            }
        }
        return 0;
    }

    // --- Manajemen TPS (FR-01) ---

    public void tambahTPS(TempatPenampungan tps) throws SmartWasteException {
        if (tps == null) {
            throw new SmartWasteException("Data TPS tidak boleh null.");
        }
        if (cariTPS(tps.getIdTPS()) != null) {
            throw new SmartWasteException("ID TPS " + tps.getIdTPS() + " sudah terdaftar!");
        }
        if (modeDatabase) {
            dao.simpanTPS(tps);
        }
        daftarTPS.add(tps);
    }

    public void ubahTPS(String idTPS, String namaLokasiBaru, double kapasitasMaksBaru)
            throws SmartWasteException {
        TempatPenampungan tps = cariTPS(idTPS);
        if (tps == null) {
            throw new SmartWasteException("TPS dengan ID " + idTPS + " tidak ditemukan.");
        }
        String namaLama = tps.getNamaLokasi();
        double kapasitasLama = tps.getKapasitasMaksKg();
        try {
            tps.setNamaLokasi(namaLokasiBaru);
            tps.setKapasitasMaksKg(kapasitasMaksBaru);
            if (modeDatabase) {
                dao.perbaruiTPS(tps);
            }
        } catch (IllegalArgumentException e) {
            throw new SmartWasteException(e.getMessage(), e);
        } catch (SmartWasteException e) {
            tps.setNamaLokasi(namaLama);
            tps.setKapasitasMaksKg(kapasitasLama);
            throw e;
        }
    }

    public void hapusTPS(String idTPS) throws SmartWasteException {
        TempatPenampungan tps = cariTPS(idTPS);
        if (tps == null) {
            throw new SmartWasteException("TPS dengan ID " + idTPS + " tidak ditemukan.");
        }
        if (tps.hitungTotalBerat() > 0) {
            throw new SmartWasteException("TPS " + tps.getNamaLokasi()
                    + " masih menampung sampah (" + tps.hitungTotalBerat() + " kg). Kosongkan melalui pengangkutan terlebih dahulu.");
        }
        for (JadwalPengangkutan j : riwayatJadwal) {
            if (j.getTpsTujuan().getIdTPS().equalsIgnoreCase(idTPS)) {
                throw new SmartWasteException("TPS " + idTPS
                        + " sudah tercatat pada riwayat jadwal pengangkutan dan tidak dapat dihapus.");
            }
        }
        if (modeDatabase) {
            dao.hapusTPS(tps.getIdTPS());
        }
        daftarTPS.remove(tps);
    }

    public TempatPenampungan cariTPS(String idTPS) {
        if (idTPS == null) {
            return null;
        }
        for (TempatPenampungan t : daftarTPS) {
            if (t.getIdTPS().equalsIgnoreCase(idTPS.trim())) {
                return t;
            }
        }
        return null;
    }

    // --- Input & Kategorisasi Sampah (FR-02, FR-03, FR-04) ---

    /**
     * Memproses penambahan sampah baru berdasarkan parameter input dari GUI / controller
     * sesuai alur Sequence Diagram Tambah Sampah & Evaluasi Prioritas.
     *
     * @param idTPS         ID TPS tujuan
     * @param beratKg       berat sampah dalam kg
     * @param jenis         kategori sampah: ORGANIK, ANORGANIK, atau B3
     * @param detailAtribut hari penumpukan (Organik), kategori daur ulang (Anorganik), atau tingkat bahaya 1-5 (B3)
     * @return objek Sampah yang berhasil dibuat dan ditambahkan
     * @throws SmartWasteException jika TPS tidak ditemukan, input tidak valid, atau kapasitas TPS penuh
     */
    public Sampah prosesTambahSampah(String idTPS, double beratKg, String jenis, String detailAtribut)
            throws SmartWasteException {
        if (jenis == null || jenis.trim().isEmpty()) {
            throw new SmartWasteException("Jenis sampah harus dipilih (ORGANIK, ANORGANIK, atau B3).");
        }
        String kodeJenis = jenis.trim().toUpperCase();
        String idSampah = hasilkanIdSampahUnik();

        try {
            Sampah sampah;
            if ("ORGANIK".equals(kodeJenis)) {
                int hari = 1;
                if (detailAtribut != null && !detailAtribut.trim().isEmpty()) {
                    hari = Integer.parseInt(detailAtribut.trim());
                }
                sampah = new SampahOrganik(idSampah, beratKg, hari);
            } else if ("ANORGANIK".equals(kodeJenis)) {
                sampah = new SampahAnorganik(idSampah, beratKg, detailAtribut);
            } else if ("B3".equals(kodeJenis)) {
                int tingkat = 1;
                if (detailAtribut != null && !detailAtribut.trim().isEmpty()) {
                    tingkat = Integer.parseInt(detailAtribut.trim());
                }
                sampah = new SampahB3(idSampah, beratKg, tingkat);
            } else {
                throw new SmartWasteException("Jenis sampah tidak dikenal: " + jenis);
            }
            return prosesTambahSampah(idTPS, sampah);
        } catch (NumberFormatException e) {
            throw new SmartWasteException("Nilai atribut detail harus berupa angka yang valid.", e);
        } catch (IllegalArgumentException e) {
            throw new SmartWasteException(e.getMessage(), e);
        }
    }

    /**
     * Menambahkan objek Sampah yang sudah diinstansiasi ke TPS tujuan dan menyimpannya ke database.
     *
     * @param idTPS  ID TPS tujuan
     * @param sampah objek Sampah polimorfik
     * @return objek Sampah yang berhasil ditambahkan
     * @throws SmartWasteException jika TPS tidak ditemukan atau melebihi kapasitas maksimum
     */
    public Sampah prosesTambahSampah(String idTPS, Sampah sampah) throws SmartWasteException {
        TempatPenampungan tps = cariTPS(idTPS);
        if (tps == null) {
            throw new SmartWasteException("TPS dengan ID " + idTPS + " tidak ditemukan.");
        }
        if (sampah == null) {
            throw new SmartWasteException("Objek sampah tidak boleh null.");
        }

        tps.tambahSampah(sampah);
        if (modeDatabase) {
            try {
                dao.simpanSampahDanUpdateTPS(tps, sampah);
            } catch (SmartWasteException e) {
                // Muat ulang dari database agar state memori selalu konsisten dengan transaksi DB yang di-rollback
                dao.muatSemuaData(daftarTPS, daftarArmada, riwayatJadwal);
                throw e;
            }
        }
        return sampah;
    }

    private String hasilkanIdSampahUnik() {
        String kandidat;
        do {
            kandidat = "SMP-" + String.format("%03d", counterSampah++);
        } while (idSampahSudahAda(kandidat));
        return kandidat;
    }

    private boolean idSampahSudahAda(String idSampah) {
        for (TempatPenampungan tps : daftarTPS) {
            for (Sampah s : tps.getDaftarSampah()) {
                if (s.getIdSampah().equalsIgnoreCase(idSampah)) {
                    return true;
                }
            }
        }
        return false;
    }

    // --- Manajemen Armada (FR-05) ---

    public void tambahArmada(KendaraanPengangkut k) throws SmartWasteException {
        if (k == null) {
            throw new SmartWasteException("Data Armada tidak boleh null.");
        }
        if (cariArmada(k.getNoPlat()) != null) {
            throw new SmartWasteException("No Plat " + k.getNoPlat() + " sudah terdaftar!");
        }
        // Jika menggunakan konstruktor 3 argumen (idKendaraan masih sama dengan noPlat), buat ID KND-XX
        if (k.getIdKendaraan().equalsIgnoreCase(k.getNoPlat()) || cariArmadaById(k.getIdKendaraan()) != null) {
            if (k.getIdKendaraan().equalsIgnoreCase(k.getNoPlat())) {
                k.setIdKendaraan(hasilkanIdKendaraanUnik());
            } else {
                throw new SmartWasteException("ID Kendaraan " + k.getIdKendaraan() + " sudah terdaftar!");
            }
        }
        if (modeDatabase) {
            dao.simpanArmada(k);
        }
        daftarArmada.add(k);
    }

    public void ubahArmada(String noPlatLama, String noPlatBaru, String jenisBaru,
                           double kapasitasBaru, String statusBaru) throws SmartWasteException {
        KendaraanPengangkut armada = cariArmada(noPlatLama);
        if (armada == null) {
            throw new SmartWasteException("Armada dengan No Plat " + noPlatLama + " tidak ditemukan.");
        }
        if (noPlatBaru != null && !noPlatBaru.trim().equalsIgnoreCase(armada.getNoPlat())) {
            if (cariArmada(noPlatBaru) != null) {
                throw new SmartWasteException("No Plat " + noPlatBaru.trim().toUpperCase() + " sudah digunakan armada lain.");
            }
        }
        if ("BERTUGAS".equalsIgnoreCase(armada.getStatus())
                && statusBaru != null
                && !"BERTUGAS".equalsIgnoreCase(statusBaru.trim())) {
            throw new SmartWasteException("Armada " + armada.getNoPlat()
                    + " sedang bertugas pada jadwal aktif. Selesaikan atau batalkan jadwal terlebih dahulu.");
        }

        String platSebelumnya = armada.getNoPlat();
        String jenisSebelumnya = armada.getJenisKendaraan();
        double kapasitasSebelumnya = armada.getKapasitasMuatKg();
        String statusSebelumnya = armada.getStatus();

        try {
            if (noPlatBaru != null && !noPlatBaru.trim().isEmpty()) {
                armada.setNoPlat(noPlatBaru);
            }
            if (jenisBaru != null && !jenisBaru.trim().isEmpty()) {
                armada.setJenisKendaraan(jenisBaru);
            }
            armada.setKapasitasMuatKg(kapasitasBaru);
            if (statusBaru != null && !statusBaru.trim().isEmpty()) {
                armada.setStatus(statusBaru);
            }
            if (modeDatabase) {
                dao.perbaruiArmada(armada);
            }
        } catch (IllegalArgumentException e) {
            throw new SmartWasteException(e.getMessage(), e);
        } catch (SmartWasteException e) {
            armada.setNoPlat(platSebelumnya);
            armada.setJenisKendaraan(jenisSebelumnya);
            armada.setKapasitasMuatKg(kapasitasSebelumnya);
            armada.setStatus(statusSebelumnya);
            throw e;
        }
    }

    public void hapusArmada(String noPlat) throws SmartWasteException {
        KendaraanPengangkut armada = cariArmada(noPlat);
        if (armada == null) {
            throw new SmartWasteException("Armada dengan No Plat " + noPlat + " tidak ditemukan.");
        }
        if ("BERTUGAS".equalsIgnoreCase(armada.getStatus())) {
            throw new SmartWasteException("Armada " + armada.getNoPlat() + " sedang bertugas dan tidak dapat dihapus.");
        }
        for (JadwalPengangkutan j : riwayatJadwal) {
            if (j.getArmada().getIdKendaraan().equalsIgnoreCase(armada.getIdKendaraan())) {
                throw new SmartWasteException("Armada " + armada.getNoPlat()
                        + " sudah tercatat pada riwayat jadwal pengangkutan dan tidak dapat dihapus.");
            }
        }
        if (modeDatabase) {
            dao.hapusArmada(armada.getIdKendaraan());
        }
        daftarArmada.remove(armada);
    }

    public KendaraanPengangkut cariArmada(String noPlat) {
        if (noPlat == null) {
            return null;
        }
        for (KendaraanPengangkut k : daftarArmada) {
            if (k.getNoPlat().equalsIgnoreCase(noPlat.trim())) {
                return k;
            }
        }
        return null;
    }

    public KendaraanPengangkut cariArmadaById(String idKendaraan) {
        if (idKendaraan == null) {
            return null;
        }
        for (KendaraanPengangkut k : daftarArmada) {
            if (k.getIdKendaraan().equalsIgnoreCase(idKendaraan.trim())) {
                return k;
            }
        }
        return null;
    }

    private String hasilkanIdKendaraanUnik() {
        String kandidat;
        do {
            kandidat = "KND-" + String.format("%02d", counterKendaraan++);
        } while (cariArmadaById(kandidat) != null);
        return kandidat;
    }

    // --- Algoritma Antrean Prioritas menggunakan PriorityQueue (FR-06) ---

    public PriorityQueue<TempatPenampungan> getAntreanPrioritas() {
        PriorityQueue<TempatPenampungan> pq = new PriorityQueue<>();
        for (TempatPenampungan tps : daftarTPS) {
            if (tps.hitungTotalBerat() > 0) {
                pq.add(tps);
            }
        }
        return pq;
    }

    // --- Penjadwalan, Penyelesaian & Pembatalan (FR-07) ---

    public JadwalPengangkutan buatPenugasan(String idTPS, String noPlat, String namaSupir)
            throws SmartWasteException {
        TempatPenampungan tps = cariTPS(idTPS);
        if (tps == null) {
            throw new SmartWasteException("TPS dengan ID " + idTPS + " tidak ditemukan.");
        }
        if (tps.hitungTotalBerat() == 0) {
            throw new SmartWasteException("TPS " + tps.getNamaLokasi() + " masih kosong! Tidak perlu pengangkutan.");
        }
        for (JadwalPengangkutan j : riwayatJadwal) {
            if (j.getTpsTujuan().getIdTPS().equalsIgnoreCase(tps.getIdTPS())
                    && "TERJADWAL".equalsIgnoreCase(j.getStatusJadwal())) {
                throw new SmartWasteException("TPS " + tps.getNamaLokasi()
                        + " sudah memiliki jadwal pengangkutan aktif (" + j.getIdJadwal() + ").");
            }
        }

        KendaraanPengangkut armada = cariArmada(noPlat);
        if (armada == null) {
            armada = cariArmadaById(noPlat);
        }
        if (armada == null) {
            throw new SmartWasteException("Armada dengan No Plat " + noPlat + " tidak ditemukan.");
        }
        if (!"TERSEDIA".equalsIgnoreCase(armada.getStatus())) {
            throw new SmartWasteException("Armada " + armada.getNoPlat() + " sedang berstatus: "
                    + armada.getStatus() + " (Tidak dapat ditugaskan).");
        }

        String idJadwal = hasilkanIdJadwalUnik();
        JadwalPengangkutan jadwal;
        try {
            jadwal = new JadwalPengangkutan(idJadwal, tps, armada, namaSupir);
        } catch (IllegalArgumentException e) {
            throw new SmartWasteException(e.getMessage(), e);
        }

        if (modeDatabase) {
            try {
                dao.simpanJadwalBaru(jadwal);
            } catch (SmartWasteException e) {
                armada.setStatus("TERSEDIA");
                throw e;
            }
        }
        riwayatJadwal.add(jadwal);
        return jadwal;
    }

    public void konfirmasiSelesai(String idJadwal) throws SmartWasteException {
        JadwalPengangkutan target = cariJadwal(idJadwal);
        if (target == null) {
            throw new SmartWasteException("Jadwal dengan ID " + idJadwal + " tidak ditemukan.");
        }
        if ("SELESAI".equalsIgnoreCase(target.getStatusJadwal())) {
            throw new SmartWasteException("Jadwal ini sudah diselesaikan sebelumnya.");
        }
        if ("BATAL".equalsIgnoreCase(target.getStatusJadwal())) {
            throw new SmartWasteException("Jadwal ini sudah dibatalkan dan tidak dapat diselesaikan.");
        }

        target.selesaikanPengangkutan();
        if (modeDatabase) {
            try {
                dao.selesaikanJadwal(target);
            } catch (SmartWasteException e) {
                dao.muatSemuaData(daftarTPS, daftarArmada, riwayatJadwal);
                throw e;
            }
        }
    }

    public void batalkanJadwal(String idJadwal) throws SmartWasteException {
        JadwalPengangkutan target = cariJadwal(idJadwal);
        if (target == null) {
            throw new SmartWasteException("Jadwal dengan ID " + idJadwal + " tidak ditemukan.");
        }
        if (!"TERJADWAL".equalsIgnoreCase(target.getStatusJadwal())) {
            throw new SmartWasteException("Hanya jadwal berstatus TERJADWAL yang dapat dibatalkan.");
        }

        target.batalkanPengangkutan();
        if (modeDatabase) {
            try {
                dao.batalkanJadwal(target);
            } catch (SmartWasteException e) {
                dao.muatSemuaData(daftarTPS, daftarArmada, riwayatJadwal);
                throw e;
            }
        }
    }

    public JadwalPengangkutan cariJadwal(String idJadwal) {
        if (idJadwal == null) {
            return null;
        }
        for (JadwalPengangkutan j : riwayatJadwal) {
            if (j.getIdJadwal().equalsIgnoreCase(idJadwal.trim())) {
                return j;
            }
        }
        return null;
    }

    private String hasilkanIdJadwalUnik() {
        String kandidat;
        do {
            kandidat = "JDW-" + String.format("%03d", counterJadwal++);
        } while (cariJadwal(kandidat) != null);
        return kandidat;
    }

    // --- Pelaporan Ringkasan Volume Sampah (FR-08) ---

    public double hitungTotalVolumeTertampung() {
        double total = 0;
        for (TempatPenampungan tps : daftarTPS) {
            total += tps.hitungTotalBerat();
        }
        return total;
    }

    public double hitungTotalVolumeTertampungPerJenis(String kodeJenis) {
        double total = 0;
        for (TempatPenampungan tps : daftarTPS) {
            for (Sampah s : tps.getDaftarSampah()) {
                if (s.getKodeJenis().equalsIgnoreCase(kodeJenis)) {
                    total += s.getBeratKg();
                }
            }
        }
        return total;
    }

    public double hitungTotalVolumeTerangkut() {
        double total = 0;
        for (JadwalPengangkutan j : riwayatJadwal) {
            if ("SELESAI".equalsIgnoreCase(j.getStatusJadwal())) {
                total += j.getVolumeKg();
            }
        }
        return total;
    }

    public int hitungJumlahPengangkutanSelesai() {
        int jumlah = 0;
        for (JadwalPengangkutan j : riwayatJadwal) {
            if ("SELESAI".equalsIgnoreCase(j.getStatusJadwal())) {
                jumlah++;
            }
        }
        return jumlah;
    }

    /**
     * Menyusun teks laporan ringkasan operasional dan volume sampah yang terkelola (FR-08).
     *
     * @return teks laporan siap tampil atau cetak
     */
    public String buatTeksLaporanRingkasan() {
        SimpleDateFormat sdf = new SimpleDateFormat("dd-MM-yyyy HH:mm:ss");
        SimpleDateFormat sdfTanggal = new SimpleDateFormat("dd-MM-yyyy");
        StringBuilder sb = new StringBuilder();

        sb.append("================================================================\n");
        sb.append("          LAPORAN RINGKASAN PENGELOLAAN SAMPAH CERDAS           \n");
        sb.append("================================================================\n");
        sb.append("Waktu Cetak      : ").append(sdf.format(new Date())).append("\n");
        sb.append("Mode Penyimpanan : ").append(modeDatabase ? "MySQL (db_smart_waste)" : "In-Memory").append("\n\n");

        sb.append("[1] RINGKASAN STATUS TPS (Total: ").append(daftarTPS.size()).append(" lokasi)\n");
        sb.append("----------------------------------------------------------------\n");
        for (TempatPenampungan tps : daftarTPS) {
            sb.append(String.format(" - %-7s | %-22s | %6.1f / %6.1f kg (%5.1f%%) | %s%n",
                    tps.getIdTPS(),
                    tps.getNamaLokasi(),
                    tps.hitungTotalBerat(),
                    tps.getKapasitasMaksKg(),
                    tps.getPersentaseKapasitas(),
                    tps.getStatus()));
        }

        sb.append("\n[2] RINCIAN SAMPAH TERTAMPUNG SAAT INI\n");
        sb.append("----------------------------------------------------------------\n");
        sb.append(String.format(" - Organik   : %.1f kg%n", hitungTotalVolumeTertampungPerJenis("ORGANIK")));
        sb.append(String.format(" - Anorganik : %.1f kg%n", hitungTotalVolumeTertampungPerJenis("ANORGANIK")));
        sb.append(String.format(" - B3        : %.1f kg%n", hitungTotalVolumeTertampungPerJenis("B3")));
        sb.append(String.format(" - TOTAL     : %.1f kg%n", hitungTotalVolumeTertampung()));

        int tersedia = 0;
        int bertugas = 0;
        int perawatan = 0;
        for (KendaraanPengangkut k : daftarArmada) {
            if ("TERSEDIA".equalsIgnoreCase(k.getStatus())) {
                tersedia++;
            } else if ("BERTUGAS".equalsIgnoreCase(k.getStatus())) {
                bertugas++;
            } else {
                perawatan++;
            }
        }
        sb.append("\n[3] STATUS ARMADA KENDARAAN (Total: ").append(daftarArmada.size()).append(" unit)\n");
        sb.append("----------------------------------------------------------------\n");
        sb.append(String.format(" - Tersedia: %d | Bertugas: %d | Perawatan: %d%n",
                tersedia, bertugas, perawatan));

        int jadwalAktif = 0;
        int jadwalBatal = 0;
        for (JadwalPengangkutan j : riwayatJadwal) {
            if ("TERJADWAL".equalsIgnoreCase(j.getStatusJadwal())) {
                jadwalAktif++;
            } else if ("BATAL".equalsIgnoreCase(j.getStatusJadwal())) {
                jadwalBatal++;
            }
        }
        sb.append("\n[4] REKAPITULASI RIWAYAT PENGANGKUTAN\n");
        sb.append("----------------------------------------------------------------\n");
        sb.append(String.format(" - Jadwal Aktif (TERJADWAL)   : %d%n", jadwalAktif));
        sb.append(String.format(" - Pengangkutan SELESAI       : %d%n", hitungJumlahPengangkutanSelesai()));
        sb.append(String.format(" - Jadwal DIBATALKAN          : %d%n", jadwalBatal));
        sb.append(String.format(" - Total Volume Terangkut     : %.1f kg%n", hitungTotalVolumeTerangkut()));
        sb.append(String.format(" - Total Sampah Terkelola     : %.1f kg (Terangkut + Tertampung)%n",
                hitungTotalVolumeTerangkut() + hitungTotalVolumeTertampung()));

        if (!riwayatJadwal.isEmpty()) {
            sb.append("\n[5] DAFTAR RIWAYAT PENUGASAN\n");
            sb.append("----------------------------------------------------------------\n");
            for (JadwalPengangkutan j : riwayatJadwal) {
                sb.append(String.format(" - %-7s | %-10s | %-18s | %-11s | %6.1f kg | %-9s | %s%n",
                        j.getIdJadwal(),
                        sdfTanggal.format(j.getTanggalTugas()),
                        j.getTpsTujuan().getNamaLokasi(),
                        j.getArmada().getNoPlat(),
                        j.getVolumeKg(),
                        j.getStatusJadwal(),
                        j.getNamaSupir()));
            }
        }
        sb.append("================================================================\n");
        return sb.toString();
    }

    // --- Getters ---

    public List<TempatPenampungan> getDaftarTPS() {
        return daftarTPS;
    }

    public List<KendaraanPengangkut> getDaftarArmada() {
        return daftarArmada;
    }

    public List<JadwalPengangkutan> getRiwayatJadwal() {
        return riwayatJadwal;
    }

    public boolean isModeDatabase() {
        return modeDatabase;
    }
}
