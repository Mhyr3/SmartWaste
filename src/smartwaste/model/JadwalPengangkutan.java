package smartwaste.model;

import smartwaste.exception.OverloadKendaraanException;
import java.util.Date;

/**
 * Merepresentasikan Jadwal Penugasan Pengangkutan Sampah.
 * Menerapkan Aggregation: JadwalPengangkutan mengagregasi TempatPenampungan dan KendaraanPengangkut
 * yang tetap eksis secara independen di luar objek jadwal.
 */
public class JadwalPengangkutan {
    private String idJadwal;
    private TempatPenampungan tpsTujuan; // Aggregation
    private KendaraanPengangkut armada;  // Aggregation
    private String namaSupir;
    private Date tanggalTugas;
    private double volumeKg;
    private String statusJadwal; // TERJADWAL, SELESAI, BATAL

    /**
     * Membuat jadwal penugasan baru dengan validasi kapasitas armada (Overload Check).
     *
     * @param idJadwal  ID unik jadwal
     * @param tpsTujuan objek TPS tujuan
     * @param armada    objek kendaraan pengangkut
     * @param namaSupir nama petugas / supir
     * @throws OverloadKendaraanException jika berat sampah TPS melebihi kapasitas muat armada
     */
    public JadwalPengangkutan(String idJadwal, TempatPenampungan tpsTujuan,
                              KendaraanPengangkut armada, String namaSupir)
            throws OverloadKendaraanException {
        if (idJadwal == null || idJadwal.trim().isEmpty()) {
            throw new IllegalArgumentException("ID jadwal tidak boleh kosong.");
        }
        if (tpsTujuan == null || armada == null) {
            throw new IllegalArgumentException("TPS dan Armada tidak boleh null.");
        }
        if (namaSupir == null || namaSupir.trim().isEmpty()) {
            throw new IllegalArgumentException("Nama supir tidak boleh kosong.");
        }

        // Aturan bisnis: Kapasitas muat armada harus mencukupi total sampah di TPS
        double volumeSampah = tpsTujuan.hitungTotalBerat();
        if (volumeSampah > armada.getKapasitasMuatKg()) {
            throw new OverloadKendaraanException("Overload! Sampah TPS (" + volumeSampah
                    + " kg) melebihi kapasitas armada " + armada.getNoPlat()
                    + " (" + armada.getKapasitasMuatKg() + " kg).");
        }

        this.idJadwal = idJadwal.trim();
        this.tpsTujuan = tpsTujuan;
        this.armada = armada;
        this.namaSupir = namaSupir.trim();
        this.tanggalTugas = new Date();
        this.volumeKg = volumeSampah;
        this.statusJadwal = "TERJADWAL";

        // Perbarui status armada menjadi sedang bertugas
        this.armada.setStatus("BERTUGAS");
    }

    /**
     * Konstruktor untuk merekonstruksi objek JadwalPengangkutan yang sudah tersimpan di database.
     */
    public JadwalPengangkutan(String idJadwal, TempatPenampungan tpsTujuan, KendaraanPengangkut armada,
                              String namaSupir, Date tanggalTugas, double volumeKg, String statusJadwal) {
        if (tpsTujuan == null || armada == null) {
            throw new IllegalArgumentException("TPS dan Armada tidak boleh null.");
        }
        this.idJadwal = idJadwal;
        this.tpsTujuan = tpsTujuan;
        this.armada = armada;
        this.namaSupir = namaSupir;
        this.tanggalTugas = (tanggalTugas != null) ? new Date(tanggalTugas.getTime()) : new Date();
        this.volumeKg = volumeKg;
        this.statusJadwal = (statusJadwal != null) ? statusJadwal : "TERJADWAL";
    }

    /**
     * Mengeksekusi penyelesaian pengangkutan oleh supir:
     * mengosongkan TPS, mengembalikan status armada menjadi TERSEDIA, dan menandai jadwal SELESAI.
     */
    public void selesaikanPengangkutan() {
        if ("TERJADWAL".equalsIgnoreCase(this.statusJadwal)) {
            tpsTujuan.kosongkanTPS();
            armada.setStatus("TERSEDIA");
            this.statusJadwal = "SELESAI";
        }
    }

    /**
     * Membatalkan jadwal penugasan yang masih berstatus TERJADWAL dan membebaskan armada.
     */
    public void batalkanPengangkutan() {
        if ("TERJADWAL".equalsIgnoreCase(this.statusJadwal)) {
            armada.setStatus("TERSEDIA");
            this.statusJadwal = "BATAL";
        }
    }

    // --- Encapsulation (Getters & Setters) ---

    public String getIdJadwal() {
        return idJadwal;
    }

    public TempatPenampungan getTpsTujuan() {
        return tpsTujuan;
    }

    public KendaraanPengangkut getArmada() {
        return armada;
    }

    public String getNamaSupir() {
        return namaSupir;
    }

    public Date getTanggalTugas() {
        return new Date(tanggalTugas.getTime());
    }

    public double getVolumeKg() {
        return volumeKg;
    }

    public String getStatusJadwal() {
        return statusJadwal;
    }

    public void setStatusJadwal(String statusJadwal) {
        if (statusJadwal != null && !statusJadwal.trim().isEmpty()) {
            this.statusJadwal = statusJadwal.trim().toUpperCase();
        }
    }

    @Override
    public String toString() {
        return idJadwal + " -> " + tpsTujuan.getNamaLokasi()
                + " (" + String.format("%.1f", volumeKg) + " kg)"
                + " | Armada: " + armada.getNoPlat()
                + " | Supir: " + namaSupir + " [" + statusJadwal + "]";
    }
}
