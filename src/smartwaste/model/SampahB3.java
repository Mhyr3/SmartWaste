package smartwaste.model;

import java.util.Date;

/**
 * Subclass Sampah Bahan Berbahaya dan Beracun / B3 (Inheritance & Polymorphism).
 * Memiliki bobot prioritas tertinggi berdasarkan skala tingkat bahaya (1 - 5).
 */
public class SampahB3 extends Sampah {
    private int tingkatBahaya; // Skala 1 (ringan) - 5 (sangat beracun/infeksius)

    public SampahB3(String idSampah, double beratKg, int tingkatBahaya) {
        super(idSampah, beratKg);
        this.tingkatBahaya = Math.min(5, Math.max(1, tingkatBahaya));
    }

    public SampahB3(String idSampah, double beratKg, int tingkatBahaya, Date tanggalMasuk) {
        super(idSampah, beratKg, tanggalMasuk);
        this.tingkatBahaya = Math.min(5, Math.max(1, tingkatBahaya));
    }

    // Polymorphism: Sampah B3 memiliki pengali berat dan penalti tingkat bahaya tertinggi
    @Override
    public double hitungPrioritas() {
        return beratKg * 2.5 + (tingkatBahaya * 10.0);
    }

    @Override
    public String getJenis() {
        return "B3 (Bahaya Tk." + tingkatBahaya + ")";
    }

    @Override
    public String getKodeJenis() {
        return "B3";
    }

    public int getTingkatBahaya() {
        return tingkatBahaya;
    }

    public void setTingkatBahaya(int tingkatBahaya) {
        this.tingkatBahaya = Math.min(5, Math.max(1, tingkatBahaya));
    }
}
