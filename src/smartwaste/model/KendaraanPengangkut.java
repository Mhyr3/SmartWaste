package smartwaste.model;

/**
 * Merepresentasikan Armada Kendaraan Pengangkut Sampah.
 * Menyimpan identitas kendaraan (idKendaraan dan noPlat), jenis, kapasitas muat, dan status operasional.
 */
public class KendaraanPengangkut {
    private String idKendaraan;
    private String noPlat;
    private String jenisKendaraan; // Contoh: Dump Truck, Truk Kompaktor, Truk Arm-Roll, Roda 3
    private double kapasitasMuatKg;
    private String status; // TERSEDIA, BERTUGAS, PERAWATAN

    /**
     * Konstruktor ringkas yang kompatibel dengan kode dokumentasi (idKendaraan otomatis mengikuti noPlat
     * hingga ditetapkan oleh pengelola armada).
     */
    public KendaraanPengangkut(String noPlat, String jenisKendaraan, double kapasitasMuatKg) {
        this(noPlat, noPlat, jenisKendaraan, kapasitasMuatKg);
    }

    /**
     * Konstruktor lengkap sesuai rancangan Class Diagram dan skema tabel kendaraan.
     *
     * @param idKendaraan     ID unik kendaraan (mis. KND-01)
     * @param noPlat          nomor polisi kendaraan
     * @param jenisKendaraan  jenis kendaraan pengangkut
     * @param kapasitasMuatKg kapasitas muat maksimum dalam kilogram (harus > 0)
     */
    public KendaraanPengangkut(String idKendaraan, String noPlat, String jenisKendaraan, double kapasitasMuatKg) {
        if (noPlat == null || noPlat.trim().isEmpty()) {
            throw new IllegalArgumentException("Nomor plat kendaraan tidak boleh kosong.");
        }
        if (jenisKendaraan == null || jenisKendaraan.trim().isEmpty()) {
            throw new IllegalArgumentException("Jenis kendaraan tidak boleh kosong.");
        }
        if (kapasitasMuatKg <= 0) {
            throw new IllegalArgumentException("Kapasitas muat kendaraan harus lebih dari 0 kg.");
        }
        String platBersih = noPlat.trim().toUpperCase();
        this.idKendaraan = (idKendaraan != null && !idKendaraan.trim().isEmpty())
                ? idKendaraan.trim()
                : platBersih;
        this.noPlat = platBersih;
        this.jenisKendaraan = jenisKendaraan.trim();
        this.kapasitasMuatKg = kapasitasMuatKg;
        this.status = "TERSEDIA";
    }

    // --- Encapsulation (Getters & Setters) ---

    public String getIdKendaraan() {
        return idKendaraan;
    }

    public void setIdKendaraan(String idKendaraan) {
        if (idKendaraan != null && !idKendaraan.trim().isEmpty()) {
            this.idKendaraan = idKendaraan.trim();
        }
    }

    public String getNoPlat() {
        return noPlat;
    }

    public void setNoPlat(String noPlat) {
        if (noPlat == null || noPlat.trim().isEmpty()) {
            throw new IllegalArgumentException("Nomor plat kendaraan tidak boleh kosong.");
        }
        this.noPlat = noPlat.trim().toUpperCase();
    }

    public String getJenisKendaraan() {
        return jenisKendaraan;
    }

    public void setJenisKendaraan(String jenisKendaraan) {
        if (jenisKendaraan == null || jenisKendaraan.trim().isEmpty()) {
            throw new IllegalArgumentException("Jenis kendaraan tidak boleh kosong.");
        }
        this.jenisKendaraan = jenisKendaraan.trim();
    }

    public double getKapasitasMuatKg() {
        return kapasitasMuatKg;
    }

    public void setKapasitasMuatKg(double kapasitasMuatKg) {
        if (kapasitasMuatKg <= 0) {
            throw new IllegalArgumentException("Kapasitas muat kendaraan harus lebih dari 0 kg.");
        }
        this.kapasitasMuatKg = kapasitasMuatKg;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        if (status != null && !status.trim().isEmpty()) {
            this.status = status.trim().toUpperCase();
        }
    }

    @Override
    public String toString() {
        return idKendaraan + " | " + noPlat + " (" + jenisKendaraan + " - " + kapasitasMuatKg + " kg) [" + status + "]";
    }
}
