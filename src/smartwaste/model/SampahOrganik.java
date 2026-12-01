package smartwaste.model;

import java.util.Date;

/**
 * Subclass Sampah Organik (Inheritance & Polymorphism).
 * Memperhitungkan faktor lama penumpukan karena sampah organik cepat membusuk.
 */
public class SampahOrganik extends Sampah {
    private int hariPenumpukan;

    public SampahOrganik(String idSampah, double beratKg, int hariPenumpukan) {
        super(idSampah, beratKg);
        this.hariPenumpukan = Math.max(1, hariPenumpukan);
    }

    public SampahOrganik(String idSampah, double beratKg, int hariPenumpukan, Date tanggalMasuk) {
        super(idSampah, beratKg, tanggalMasuk);
        this.hariPenumpukan = Math.max(1, hariPenumpukan);
    }

    // Polymorphism: Organik membusuk cepat, bobot dikalikan 1.5 ditambah faktor hari penumpukan
    @Override
    public double hitungPrioritas() {
        return beratKg * 1.5 + (hariPenumpukan * 2.0);
    }

    @Override
    public String getJenis() {
        return "ORGANIK";
    }

    @Override
    public String getKodeJenis() {
        return "ORGANIK";
    }

    public int getHariPenumpukan() {
        return hariPenumpukan;
    }

    public void setHariPenumpukan(int hariPenumpukan) {
        this.hariPenumpukan = Math.max(1, hariPenumpukan);
    }
}
