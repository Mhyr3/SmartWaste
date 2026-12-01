package smartwaste.model;

import smartwaste.exception.KapasitasPenuhException;
import java.util.ArrayList;
import java.util.List;

/**
 * Merepresentasikan Tempat Penampungan Sampah (TPS / Smart Bin).
 * Menerapkan Composition: TempatPenampungan memiliki dan mengelola siklus hidup daftar Sampah.
 * Menerapkan Comparable untuk pengurutan otomatis pada PriorityQueue.
 */
public class TempatPenampungan implements Comparable<TempatPenampungan> {
    private String idTPS;
    private String namaLokasi;
    private double kapasitasMaksKg;
    private final List<Sampah> daftarSampah; // Composition
    private String status; // KOSONG, NORMAL, SIAP_ANGKUT, PENUH

    public TempatPenampungan(String idTPS, String namaLokasi, double kapasitasMaksKg) {
        if (idTPS == null || idTPS.trim().isEmpty()) {
            throw new IllegalArgumentException("ID TPS tidak boleh kosong.");
        }
        if (namaLokasi == null || namaLokasi.trim().isEmpty()) {
            throw new IllegalArgumentException("Nama lokasi TPS tidak boleh kosong.");
        }
        if (kapasitasMaksKg <= 0) {
            throw new IllegalArgumentException("Kapasitas maksimum harus lebih dari 0 kg.");
        }
        this.idTPS = idTPS.trim();
        this.namaLokasi = namaLokasi.trim();
        this.kapasitasMaksKg = kapasitasMaksKg;
        this.daftarSampah = new ArrayList<>();
        this.status = "KOSONG";
    }

    /**
     * Menambahkan sampah ke TPS dengan validasi batas kapasitas (Custom Exception Handling).
     *
     * @param s objek sampah yang ditambahkan
     * @throws KapasitasPenuhException jika penambahan melebihi kapasitas maksimum TPS
     */
    public void tambahSampah(Sampah s) throws KapasitasPenuhException {
        if (s == null) {
            throw new IllegalArgumentException("Objek sampah tidak boleh null.");
        }
        double volumeSaatIni = hitungTotalBerat();
        if (volumeSaatIni + s.getBeratKg() > kapasitasMaksKg) {
            throw new KapasitasPenuhException("Gagal menambah sampah! TPS " + namaLokasi
                    + " melebihi kapasitas (" + (volumeSaatIni + s.getBeratKg()) + "/" + kapasitasMaksKg + " kg).");
        }

        daftarSampah.add(s);
        perbaruiStatus();
    }

    /**
     * Memuat objek sampah yang sudah tersimpan di database tanpa memicu eksepsi bisnis baru.
     *
     * @param s objek sampah hasil pembacaan dari database
     */
    public void muatSampahTersimpan(Sampah s) {
        if (s != null) {
            daftarSampah.add(s);
            perbaruiStatus();
        }
    }

    /**
     * Menghitung total berat seluruh sampah di dalam TPS ini.
     *
     * @return total berat dalam kilogram
     */
    public double hitungTotalBerat() {
        double total = 0;
        for (Sampah s : daftarSampah) {
            total += s.getBeratKg();
        }
        return total;
    }

    /**
     * Menghitung total skor prioritas gabungan dari seluruh sampah di TPS ini.
     * Memberikan bobot tambahan +50 jika kapasitas sudah mencapai kondisi kritis (>= 80%).
     *
     * @return total skor prioritas TPS
     */
    public double hitungTotalSkorPrioritas() {
        double skor = 0;
        for (Sampah s : daftarSampah) {
            skor += s.hitungPrioritas();
        }
        double persen = getPersentaseKapasitas();
        if (persen >= 80.0) {
            skor += 50.0;
        }
        return skor;
    }

    /**
     * Menghitung persentase keterisian kapasitas TPS (0% - 100%).
     *
     * @return persentase kapasitas terisi
     */
    public double getPersentaseKapasitas() {
        if (kapasitasMaksKg <= 0) {
            return 0;
        }
        return (hitungTotalBerat() / kapasitasMaksKg) * 100.0;
    }

    /**
     * Memperbarui status TPS secara otomatis sesuai ambang batas persentase kapasitas.
     */
    public void perbaruiStatus() {
        double persen = getPersentaseKapasitas();
        if (persen <= 0) {
            this.status = "KOSONG";
        } else if (persen >= 100.0) {
            this.status = "PENUH";
        } else if (persen >= 80.0) {
            this.status = "SIAP_ANGKUT";
        } else {
            this.status = "NORMAL";
        }
    }

    /**
     * Mengosongkan seluruh sampah di TPS setelah pengangkutan selesai dan mereset status ke KOSONG.
     */
    public void kosongkanTPS() {
        this.daftarSampah.clear();
        this.status = "KOSONG";
    }

    // Comparable untuk antrean prioritas (PriorityQueue): skor tertinggi berada di urutan teratas
    @Override
    public int compareTo(TempatPenampungan other) {
        int cmp = Double.compare(other.hitungTotalSkorPrioritas(), this.hitungTotalSkorPrioritas());
        if (cmp != 0) {
            return cmp;
        }
        cmp = Double.compare(other.getPersentaseKapasitas(), this.getPersentaseKapasitas());
        if (cmp != 0) {
            return cmp;
        }
        return this.idTPS.compareToIgnoreCase(other.idTPS);
    }

    // --- Encapsulation (Getters & Setters) ---

    public String getIdTPS() {
        return idTPS;
    }

    public String getNamaLokasi() {
        return namaLokasi;
    }

    public void setNamaLokasi(String namaLokasi) {
        if (namaLokasi == null || namaLokasi.trim().isEmpty()) {
            throw new IllegalArgumentException("Nama lokasi TPS tidak boleh kosong.");
        }
        this.namaLokasi = namaLokasi.trim();
    }

    public double getKapasitasMaksKg() {
        return kapasitasMaksKg;
    }

    public void setKapasitasMaksKg(double kapasitasMaksKg) {
        if (kapasitasMaksKg <= 0) {
            throw new IllegalArgumentException("Kapasitas maksimum harus lebih dari 0 kg.");
        }
        if (kapasitasMaksKg < hitungTotalBerat()) {
            throw new IllegalArgumentException(
                    "Kapasitas maksimum baru tidak boleh lebih kecil dari berat sampah saat ini ("
                            + hitungTotalBerat() + " kg).");
        }
        this.kapasitasMaksKg = kapasitasMaksKg;
        perbaruiStatus();
    }

    public List<Sampah> getDaftarSampah() {
        return new ArrayList<>(daftarSampah);
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        if (status != null && !status.trim().isEmpty()) {
            this.status = status.trim();
        }
    }

    @Override
    public String toString() {
        return idTPS + " - " + namaLokasi + " [" + String.format("%.1f", getPersentaseKapasitas())
                + "% - " + status + " - Skor: " + String.format("%.1f", hitungTotalSkorPrioritas()) + "]";
    }
}
