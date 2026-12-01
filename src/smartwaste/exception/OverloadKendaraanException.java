package smartwaste.exception;

/**
 * Custom exception yang dibangkitkan ketika total berat sampah di TPS tujuan
 * melebihi kapasitas muat armada kendaraan yang ditugaskan (overload).
 */
public class OverloadKendaraanException extends SmartWasteException {

    public OverloadKendaraanException(String message) {
        super(message);
    }
}
