package smartwaste;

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

import java.util.PriorityQueue;

/**
 * Runner otomatis untuk memverifikasi 10 Skenario Pengujian BAB V
 * sesuai docs/KODE_IMPLEMENTASI_D04.md serta kebutuhan fungsional & nonfungsional.
 */
public class TestScenarioRunner {

    public static void main(String[] args) {
        runAllTests();
    }

    /**
     * Menjalankan seluruh 10 skenario pengujian utama dalam mode in-memory yang terisolasi
     * agar data pada database MySQL produksi tetap bersih.
     */
    public static void runAllTests() {
        long mulaiNs = System.nanoTime();
        int totalLulus = 0;
        int totalSkenario = 10;

        System.out.println("==========================================================================");
        System.out.println("     PENGUJIAN OTOMATIS 10 SKENARIO SMART WASTE COLLECTION SYSTEM (D04)   ");
        System.out.println("==========================================================================");

        SmartWasteManager manager = new SmartWasteManager(false);

        // Skenario 01: Registrasi TPS dan Armada Baru
        try {
            TempatPenampungan tps04 = new TempatPenampungan("TPS-04", "TPS Indihiang", 600.0);
            KendaraanPengangkut armada04 = new KendaraanPengangkut("KND-04", "Z-5555-TD", "Truk Arm-Roll", 1000.0);
            manager.tambahTPS(tps04);
            manager.tambahArmada(armada04);

            boolean valid = manager.cariTPS("TPS-04") != null && manager.cariArmada("Z-5555-TD") != null;
            if (cetakHasil("01", "Registrasi TPS dan Armada Baru", valid,
                    "TPS-04 & Z-5555-TD tersimpan valid di List")) {
                totalLulus++;
            }
        } catch (Exception e) {
            cetakHasil("01", "Registrasi TPS dan Armada Baru", false, e.getMessage());
        }

        // Skenario 02: Input Sampah Organik (Polimorfisme Faktor Pembusukan)
        try {
            Sampah organik = new SampahOrganik("SMP-T01", 200.0, 3);
            double skor = organik.hitungPrioritas(); // (200 * 1.5) + (3 * 2.0) = 306.0
            manager.prosesTambahSampah("TPS-01", organik);

            boolean valid = Math.abs(skor - 306.0) < 0.001;
            if (cetakHasil("02", "Input Sampah Organik (Polimorfisme Faktor Pembusukan)", valid,
                    "Skor prioritas = " + skor + " (harapan 306.0)")) {
                totalLulus++;
            }
        } catch (Exception e) {
            cetakHasil("02", "Input Sampah Organik (Polimorfisme Faktor Pembusukan)", false, e.getMessage());
        }

        // Skenario 03: Input Sampah Anorganik (Polimorfisme Bobot Daur Ulang)
        try {
            Sampah anorganik = new SampahAnorganik("SMP-T02", 100.0, "Plastik PET");
            double skor = anorganik.hitungPrioritas(); // 100 * 1.0 = 100.0
            manager.prosesTambahSampah("TPS-02", anorganik);

            boolean valid = Math.abs(skor - 100.0) < 0.001;
            if (cetakHasil("03", "Input Sampah Anorganik (Polimorfisme Bobot Daur Ulang)", valid,
                    "Skor prioritas = " + skor + " (harapan 100.0)")) {
                totalLulus++;
            }
        } catch (Exception e) {
            cetakHasil("03", "Input Sampah Anorganik (Polimorfisme Bobot Daur Ulang)", false, e.getMessage());
        }

        // Skenario 04: Input Sampah B3 (Polimorfisme Pengali Bahaya)
        try {
            Sampah b3 = new SampahB3("SMP-T03", 150.0, 5);
            double skor = b3.hitungPrioritas(); // (150 * 2.5) + (5 * 10.0) = 425.0
            manager.prosesTambahSampah("TPS-03", b3);

            boolean valid = Math.abs(skor - 425.0) < 0.001;
            if (cetakHasil("04", "Input Sampah B3 (Polimorfisme Pengali Bahaya)", valid,
                    "Skor prioritas = " + skor + " (harapan 425.0)")) {
                totalLulus++;
            }
        } catch (Exception e) {
            cetakHasil("04", "Input Sampah B3 (Polimorfisme Pengali Bahaya)", false, e.getMessage());
        }

        // Skenario 05: Deteksi Otomatis Status Kritis (Kapasitas >= 80%)
        try {
            manager.prosesTambahSampah("TPS-01", 650.0, "ANORGANIK", "Campuran");
            TempatPenampungan tps01 = manager.cariTPS("TPS-01");
            boolean valid = tps01 != null
                    && Math.abs(tps01.getPersentaseKapasitas() - 85.0) < 0.001
                    && "SIAP_ANGKUT".equals(tps01.getStatus());
            if (cetakHasil("05", "Deteksi Otomatis Status Kritis (Kapasitas >= 80%)", valid,
                    "Kapasitas TPS-01 = " + tps01.getPersentaseKapasitas() + "%, Status = " + tps01.getStatus())) {
                totalLulus++;
            }
        } catch (Exception e) {
            cetakHasil("05", "Deteksi Otomatis Status Kritis (Kapasitas >= 80%)", false, e.getMessage());
        }

        // Skenario 06: Exception Handling Kapasitas Penuh
        try {
            boolean tertangkap = false;
            String pesan = "";
            try {
                manager.prosesTambahSampah("TPS-01", 200.0, "ORGANIK", "1");
            } catch (KapasitasPenuhException ex) {
                tertangkap = true;
                pesan = ex.getMessage();
            }
            TempatPenampungan tps01 = manager.cariTPS("TPS-01");
            boolean valid = tertangkap && Math.abs(tps01.hitungTotalBerat() - 850.0) < 0.001;
            if (cetakHasil("06", "Exception Handling Kapasitas Penuh", valid, pesan)) {
                totalLulus++;
            }
        } catch (Exception e) {
            cetakHasil("06", "Exception Handling Kapasitas Penuh", false, e.getMessage());
        }

        // Skenario 07: Pengurutan Cerdas Antrean Prioritas (PriorityQueue)
        try {
            PriorityQueue<TempatPenampungan> pq = manager.getAntreanPrioritas();
            TempatPenampungan teratas = pq.poll();
            boolean valid = teratas != null && "TPS-01".equals(teratas.getIdTPS());
            if (cetakHasil("07", "Pengurutan Cerdas Antrean Prioritas (PriorityQueue)", valid,
                    "Urutan #1 = " + (teratas != null ? teratas.getNamaLokasi() + " (Skor: " + teratas.hitungTotalSkorPrioritas() + ")" : "null"))) {
                totalLulus++;
            }
        } catch (Exception e) {
            cetakHasil("07", "Pengurutan Cerdas Antrean Prioritas (PriorityQueue)", false, e.getMessage());
        }

        // Skenario 08: Exception Handling Kelebihan Muatan (Overload)
        try {
            boolean tertangkap = false;
            String pesan = "";
            try {
                manager.buatPenugasan("TPS-01", "Z-1234-TC", "Budi Santoso");
            } catch (OverloadKendaraanException ex) {
                tertangkap = true;
                pesan = ex.getMessage();
            }
            KendaraanPengangkut motor = manager.cariArmada("Z-1234-TC");
            boolean valid = tertangkap
                    && manager.getRiwayatJadwal().isEmpty()
                    && motor != null && "TERSEDIA".equals(motor.getStatus());
            if (cetakHasil("08", "Exception Handling Kelebihan Muatan (Overload)", valid, pesan)) {
                totalLulus++;
            }
        } catch (Exception e) {
            cetakHasil("08", "Exception Handling Kelebihan Muatan (Overload)", false, e.getMessage());
        }

        // Skenario 09: Penjadwalan Sukses Armada yang Sesuai
        JadwalPengangkutan jadwalAktif = null;
        try {
            jadwalAktif = manager.buatPenugasan("TPS-01", "Z-8899-TA", "Asep Supriatna");
            KendaraanPengangkut trukBesar = manager.cariArmada("Z-8899-TA");
            boolean valid = jadwalAktif != null
                    && "JDW-002".equals(jadwalAktif.getIdJadwal())
                    && "TERJADWAL".equals(jadwalAktif.getStatusJadwal())
                    && trukBesar != null && "BERTUGAS".equals(trukBesar.getStatus());
            if (cetakHasil("09", "Penjadwalan Sukses Armada yang Sesuai", valid,
                    "Jadwal " + jadwalAktif.getIdJadwal() + " terbit, Armada Z-8899-TA status " + trukBesar.getStatus())) {
                totalLulus++;
            }
        } catch (Exception e) {
            cetakHasil("09", "Penjadwalan Sukses Armada yang Sesuai", false, e.getMessage());
        }

        // Skenario 10: Konfirmasi Selesai Pengangkutan
        try {
            String idJadwal = (jadwalAktif != null) ? jadwalAktif.getIdJadwal() : "JDW-002";
            manager.konfirmasiSelesai(idJadwal);
            TempatPenampungan tps01 = manager.cariTPS("TPS-01");
            KendaraanPengangkut trukBesar = manager.cariArmada("Z-8899-TA");

            boolean valid = tps01 != null && tps01.hitungTotalBerat() == 0.0
                    && "KOSONG".equals(tps01.getStatus())
                    && trukBesar != null && "TERSEDIA".equals(trukBesar.getStatus())
                    && jadwalAktif != null && "SELESAI".equals(jadwalAktif.getStatusJadwal());
            if (cetakHasil("10", "Konfirmasi Selesai Pengangkutan", valid,
                    "TPS-01 = 0.0 kg (" + tps01.getStatus() + "), Armada Z-8899-TA = " + trukBesar.getStatus())) {
                totalLulus++;
            }
        } catch (Exception e) {
            cetakHasil("10", "Konfirmasi Selesai Pengangkutan", false, e.getMessage());
        }

        // Verifikasi tambahan CRUD & Laporan Ringkasan (FR-01, FR-05, FR-07, FR-08, NFR-03)
        boolean verifikasiTambahan = verifikasiFiturLanjutan(manager);

        long durasiMs = (System.nanoTime() - mulaiNs) / 1_000_000;
        System.out.println("--------------------------------------------------------------------------");
        System.out.println("RINGKASAN PENGUJIAN BAB V : " + totalLulus + "/" + totalSkenario + " Skenario LULUS");
        System.out.println("VERIFIKASI FITUR LANJUTAN : " + (verifikasiTambahan ? "LULUS" : "GAGAL")
                + " (CRUD, Batal Jadwal & Laporan FR-08)");
        System.out.println("WAKTU EKSEKUSI (NFR-03)   : " + durasiMs + " ms (batas < 2000 ms)");
        System.out.println("==========================================================================");

        if (totalLulus != totalSkenario || !verifikasiTambahan || durasiMs >= 2000) {
            throw new IllegalStateException("Terdapat skenario pengujian yang gagal!");
        }
    }

    private static boolean verifikasiFiturLanjutan(SmartWasteManager manager) {
        try {
            // Update & Hapus TPS (FR-01)
            manager.ubahTPS("TPS-04", "TPS Indihiang Baru", 750.0);
            if (!"TPS Indihiang Baru".equals(manager.cariTPS("TPS-04").getNamaLokasi())) {
                return false;
            }
            manager.hapusTPS("TPS-04");
            if (manager.cariTPS("TPS-04") != null) {
                return false;
            }

            // Update & Hapus Armada (FR-05)
            manager.ubahArmada("Z-5555-TD", "Z-5555-TD", "Dump Truck Baru", 1500.0, "PERAWATAN");
            if (!"PERAWATAN".equals(manager.cariArmada("Z-5555-TD").getStatus())) {
                return false;
            }
            manager.hapusArmada("Z-5555-TD");
            if (manager.cariArmada("Z-5555-TD") != null) {
                return false;
            }

            // Pembatalan Jadwal (FR-07)
            JadwalPengangkutan jBatal = manager.buatPenugasan("TPS-02", "Z-4321-TB", "Dedi");
            manager.batalkanJadwal(jBatal.getIdJadwal());
            if (!"BATAL".equals(jBatal.getStatusJadwal())
                    || !"TERSEDIA".equals(manager.cariArmada("Z-4321-TB").getStatus())) {
                return false;
            }

            // Laporan Ringkasan Volume Sampah (FR-08)
            String laporan = manager.buatTeksLaporanRingkasan();
            String angkaTerangkut = String.format("%.1f kg", 850.0);
            return Math.abs(manager.hitungTotalVolumeTerangkut() - 850.0) < 0.001
                    && Math.abs(manager.hitungTotalVolumeTertampung() - 250.0) < 0.001
                    && laporan.contains(angkaTerangkut)
                    && laporan.contains("LAPORAN RINGKASAN PENGELOLAAN SAMPAH CERDAS");
        } catch (SmartWasteException e) {
            System.err.println("[Error Verifikasi Lanjutan] " + e.getMessage());
            return false;
        }
    }

    private static boolean cetakHasil(String nomor, String namaSkenario, boolean lulus, String detail) {
        String status = lulus ? "PASSED" : "FAILED";
        System.out.printf("[%s] Skenario %s - %s%n       -> %s%n", status, nomor, namaSkenario, detail);
        return lulus;
    }
}
