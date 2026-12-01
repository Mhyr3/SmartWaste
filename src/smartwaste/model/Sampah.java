package smartwaste.model;

import java.util.Date;

/**
 * Abstract Class Sampah merepresentasikan konsep Abstraction dan Encapsulation pada OOP.
 * Menjadi kelas induk bagi seluruh kategori sampah (Organik, Anorganik, dan B3).
 */
public abstract class Sampah {
    protected String idSampah;
    protected double beratKg;
    protected Date tanggalMasuk;

    /**
     * Konstruktor utama objek Sampah dengan waktu masuk saat ini.
     *
     * @param idSampah kode unik sampah
     * @param beratKg  berat sampah dalam kilogram (harus > 0)
     */
    public Sampah(String idSampah, double beratKg) {
        this(idSampah, beratKg, new Date());
    }

    /**
     * Konstruktor tambahan untuk merekonstruksi objek Sampah dengan tanggal masuk tertentu
     * (misalnya saat memuat data historis dari database MySQL).
     *
     * @param idSampah     kode unik sampah
     * @param beratKg      berat sampah dalam kilogram (harus > 0)
     * @param tanggalMasuk waktu masuk sampah
     */
    public Sampah(String idSampah, double beratKg, Date tanggalMasuk) {
        if (idSampah == null || idSampah.trim().isEmpty()) {
            throw new IllegalArgumentException("ID sampah tidak boleh kosong.");
        }
        if (beratKg <= 0) {
            throw new IllegalArgumentException("Berat sampah harus lebih besar dari 0 kg.");
        }
        this.idSampah = idSampah.trim();
        this.beratKg = beratKg;
        this.tanggalMasuk = (tanggalMasuk != null) ? new Date(tanggalMasuk.getTime()) : new Date();
    }

    /**
     * Menghitung skor prioritas pengambilan sampah sesuai karakteristik jenisnya (Polymorphism).
     *
     * @return nilai skor prioritas
     */
    public abstract double hitungPrioritas();

    /**
     * Mengembalikan label deskriptif jenis sampah untuk tampilan UI dan laporan.
     *
     * @return deskripsi jenis sampah
     */
    public abstract String getJenis();

    /**
     * Mengembalikan kode kategori murni (ORGANIK, ANORGANIK, B3) yang sesuai
     * dengan tipe ENUM pada skema database MySQL.
     *
     * @return kode jenis sampah
     */
    public abstract String getKodeJenis();

    // --- Encapsulation (Getters & Setters) ---

    public String getIdSampah() {
        return idSampah;
    }

    public double getBeratKg() {
        return beratKg;
    }

    public Date getTanggalMasuk() {
        return new Date(tanggalMasuk.getTime());
    }

    public void setTanggalMasuk(Date tanggalMasuk) {
        if (tanggalMasuk != null) {
            this.tanggalMasuk = new Date(tanggalMasuk.getTime());
        }
    }

    @Override
    public String toString() {
        return "[" + getJenis() + "] " + idSampah + " (" + beratKg + " kg) - Prioritas: "
                + String.format("%.2f", hitungPrioritas());
    }
}
