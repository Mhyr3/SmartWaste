package smartwaste.model;

import java.util.Date;

/**
 * Subclass Sampah Anorganik (Inheritance & Polymorphism).
 * Menyimpan kategori material daur ulang seperti Plastik, Kertas, Logam, atau Kaca.
 */
public class SampahAnorganik extends Sampah {
    private String kategoriDaurUlang;

    public SampahAnorganik(String idSampah, double beratKg, String kategoriDaurUlang) {
        super(idSampah, beratKg);
        this.kategoriDaurUlang = normalisasiKategori(kategoriDaurUlang);
    }

    public SampahAnorganik(String idSampah, double beratKg, String kategoriDaurUlang, Date tanggalMasuk) {
        super(idSampah, beratKg, tanggalMasuk);
        this.kategoriDaurUlang = normalisasiKategori(kategoriDaurUlang);
    }

    private static String normalisasiKategori(String kategori) {
        return (kategori != null && !kategori.trim().isEmpty()) ? kategori.trim() : "Campuran";
    }

    // Polymorphism: Anorganik relatif stabil, prioritas murni berbasis berat
    @Override
    public double hitungPrioritas() {
        return beratKg * 1.0;
    }

    @Override
    public String getJenis() {
        return "ANORGANIK (" + kategoriDaurUlang + ")";
    }

    @Override
    public String getKodeJenis() {
        return "ANORGANIK";
    }

    public String getKategoriDaurUlang() {
        return kategoriDaurUlang;
    }

    public void setKategoriDaurUlang(String kategoriDaurUlang) {
        this.kategoriDaurUlang = normalisasiKategori(kategoriDaurUlang);
    }
}
