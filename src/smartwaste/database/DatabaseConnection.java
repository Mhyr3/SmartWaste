package smartwaste.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Pengelola koneksi database MySQL pada localhost:3306 (Laragon / XAMPP).
 * Menggunakan user root tanpa password untuk database db_smart_waste.
 */
public class DatabaseConnection {
    private static final String URL =
            "jdbc:mysql://localhost:3306/db_smart_waste?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Jakarta";
    private static final String USER = "root";
    private static final String PASSWORD = "";

    private static Connection connection = null;

    /**
     * Mengembalikan objek Connection yang aktif ke MySQL db_smart_waste.
     * Jika driver tidak tersedia atau server MySQL belum aktif, sistem akan
     * mengembalikan null dan mencatat peringatan agar aplikasi tetap berjalan (mode in-memory).
     *
     * @return objek Connection aktif, atau null jika koneksi gagal
     */
    public static Connection getConnection() {
        try {
            if (connection == null || connection.isClosed()) {
                Class.forName("com.mysql.cj.jdbc.Driver");
                connection = DriverManager.getConnection(URL, USER, PASSWORD);
                System.out.println("[DB] Terhubung ke MySQL (db_smart_waste)");
            }
        } catch (ClassNotFoundException e) {
            System.err.println("[DB Warning] Driver MySQL JDBC belum ditambahkan ke classpath. Menggunakan mode in-memory.");
        } catch (SQLException e) {
            System.err.println("[DB Warning] Gagal terhubung ke MySQL: " + e.getMessage() + ". Menggunakan mode in-memory.");
            connection = null;
        }
        return connection;
    }

    /**
     * Memeriksa apakah koneksi ke database MySQL sedang terbuka.
     *
     * @return true jika koneksi tersedia dan belum ditutup
     */
    public static boolean isConnected() {
        try {
            return connection != null && !connection.isClosed();
        } catch (SQLException e) {
            return false;
        }
    }

    /**
     * Menutup koneksi database yang aktif jika masih terbuka.
     */
    public static void closeConnection() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                connection = null;
                System.out.println("[DB] Koneksi MySQL ditutup.");
            }
        } catch (SQLException e) {
            System.err.println("[DB Warning] Gagal menutup koneksi MySQL: " + e.getMessage());
        }
    }
}
