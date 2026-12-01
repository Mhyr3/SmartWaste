package smartwaste.exception;

/**
 * Kelas exception dasar (base custom exception) untuk seluruh kesalahan
 * aturan bisnis pada sistem Smart Waste Collection System.
 */
public class SmartWasteException extends Exception {

    public SmartWasteException(String message) {
        super(message);
    }

    public SmartWasteException(String message, Throwable cause) {
        super(message, cause);
    }
}
