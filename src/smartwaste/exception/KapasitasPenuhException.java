package smartwaste.exception;

/**
 * Custom exception yang dibangkitkan ketika penambahan sampah melebihi
 * kapasitas maksimum Tempat Penampungan Sampah (TPS).
 */
public class KapasitasPenuhException extends SmartWasteException {

    public KapasitasPenuhException(String message) {
        super(message);
    }
}
