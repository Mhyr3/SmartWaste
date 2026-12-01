package smartwaste.database;

import smartwaste.exception.SmartWasteException;
import smartwaste.model.JadwalPengangkutan;
import smartwaste.model.KendaraanPengangkut;
import smartwaste.model.Sampah;
import smartwaste.model.SampahAnorganik;
import smartwaste.model.SampahB3;
import smartwaste.model.SampahOrganik;
import smartwaste.model.TempatPenampungan;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.Date;
import java.util.List;

/**
 * Data Access Object (DAO) untuk menyinkronkan entitas domain Smart Waste
 * dengan database MySQL db_smart_waste melalui JDBC.
 */
public class SmartWasteDAO {

    /**
     * Memuat seluruh data TPS, detail sampah, armada kendaraan, dan jadwal pengangkutan
     * dari database MySQL ke koleksi memori.
     *
     * @return true jika database tersedia dan data berhasil dimuat; false jika mode in-memory
     */
    public boolean muatSemuaData(List<TempatPenampungan> daftarTPS,
                                 List<KendaraanPengangkut> daftarArmada,
                                 List<JadwalPengangkutan> riwayatJadwal) {
        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) {
            return false;
        }

        daftarTPS.clear();
        daftarArmada.clear();
        riwayatJadwal.clear();

        try {
            muatTPS(conn, daftarTPS);
            muatSampah(conn, daftarTPS);
            muatArmada(conn, daftarArmada);
            muatJadwal(conn, daftarTPS, daftarArmada, riwayatJadwal);
            return true;
        } catch (SQLException e) {
            System.err.println("[DB Warning] Gagal memuat data dari MySQL: " + e.getMessage());
            daftarTPS.clear();
            daftarArmada.clear();
            riwayatJadwal.clear();
            return false;
        }
    }

    private void muatTPS(Connection conn, List<TempatPenampungan> daftarTPS) throws SQLException {
        String sql = "SELECT id_tps, nama_lokasi, kapasitas_maks, status FROM tps ORDER BY id_tps";
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                TempatPenampungan tps = new TempatPenampungan(
                        rs.getString("id_tps"),
                        rs.getString("nama_lokasi"),
                        rs.getDouble("kapasitas_maks")
                );
                tps.setStatus(rs.getString("status"));
                daftarTPS.add(tps);
            }
        }
    }

    private void muatSampah(Connection conn, List<TempatPenampungan> daftarTPS) throws SQLException {
        String sql = "SELECT id_sampah, id_tps, jenis_sampah, berat_kg, hari_penumpukan, "
                + "kategori_daur_ulang, tingkat_bahaya, tanggal_masuk "
                + "FROM sampah ORDER BY tanggal_masuk, id_sampah";
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                String idSampah = rs.getString("id_sampah");
                String idTPS = rs.getString("id_tps");
                String jenis = rs.getString("jenis_sampah");
                double beratKg = rs.getDouble("berat_kg");
                Timestamp ts = rs.getTimestamp("tanggal_masuk");
                Date tanggalMasuk = (ts != null) ? new Date(ts.getTime()) : new Date();

                Sampah sampah;
                if ("ORGANIK".equalsIgnoreCase(jenis)) {
                    int hari = rs.getInt("hari_penumpukan");
                    if (rs.wasNull()) {
                        hari = 1;
                    }
                    sampah = new SampahOrganik(idSampah, beratKg, hari, tanggalMasuk);
                } else if ("B3".equalsIgnoreCase(jenis)) {
                    int tingkat = rs.getInt("tingkat_bahaya");
                    if (rs.wasNull()) {
                        tingkat = 1;
                    }
                    sampah = new SampahB3(idSampah, beratKg, tingkat, tanggalMasuk);
                } else {
                    String kategori = rs.getString("kategori_daur_ulang");
                    sampah = new SampahAnorganik(idSampah, beratKg, kategori, tanggalMasuk);
                }

                TempatPenampungan tps = cariTPSById(daftarTPS, idTPS);
                if (tps != null) {
                    tps.muatSampahTersimpan(sampah);
                }
            }
        }
    }

    private void muatArmada(Connection conn, List<KendaraanPengangkut> daftarArmada) throws SQLException {
        String sql = "SELECT id_kendaraan, no_plat, jenis_kendaraan, kapasitas_muat, status "
                + "FROM kendaraan ORDER BY id_kendaraan";
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                KendaraanPengangkut armada = new KendaraanPengangkut(
                        rs.getString("id_kendaraan"),
                        rs.getString("no_plat"),
                        rs.getString("jenis_kendaraan"),
                        rs.getDouble("kapasitas_muat")
                );
                armada.setStatus(rs.getString("status"));
                daftarArmada.add(armada);
            }
        }
    }

    private void muatJadwal(Connection conn,
                            List<TempatPenampungan> daftarTPS,
                            List<KendaraanPengangkut> daftarArmada,
                            List<JadwalPengangkutan> riwayatJadwal) throws SQLException {
        String sql = "SELECT id_jadwal, id_tps, id_kendaraan, nama_supir, tanggal_tugas, volume_kg, status_jadwal "
                + "FROM jadwal_pengangkutan ORDER BY id_jadwal";
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                TempatPenampungan tps = cariTPSById(daftarTPS, rs.getString("id_tps"));
                KendaraanPengangkut armada = cariArmadaById(daftarArmada, rs.getString("id_kendaraan"));
                if (tps != null && armada != null) {
                    java.sql.Date sqlDate = rs.getDate("tanggal_tugas");
                    Date tanggalTugas = (sqlDate != null) ? new Date(sqlDate.getTime()) : new Date();
                    JadwalPengangkutan jadwal = new JadwalPengangkutan(
                            rs.getString("id_jadwal"),
                            tps,
                            armada,
                            rs.getString("nama_supir"),
                            tanggalTugas,
                            rs.getDouble("volume_kg"),
                            rs.getString("status_jadwal")
                    );
                    riwayatJadwal.add(jadwal);
                }
            }
        }
    }

    // --- Operasi CRUD TPS ---

    public void simpanTPS(TempatPenampungan tps) throws SmartWasteException {
        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) {
            return;
        }
        String sql = "INSERT INTO tps (id_tps, nama_lokasi, kapasitas_maks, volume_terisi, status) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tps.getIdTPS());
            ps.setString(2, tps.getNamaLokasi());
            ps.setDouble(3, tps.getKapasitasMaksKg());
            ps.setDouble(4, tps.hitungTotalBerat());
            ps.setString(5, tps.getStatus());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new SmartWasteException("Gagal menyimpan TPS ke database: " + e.getMessage(), e);
        }
    }

    public void perbaruiTPS(TempatPenampungan tps) throws SmartWasteException {
        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) {
            return;
        }
        String sql = "UPDATE tps SET nama_lokasi = ?, kapasitas_maks = ?, volume_terisi = ?, status = ? WHERE id_tps = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tps.getNamaLokasi());
            ps.setDouble(2, tps.getKapasitasMaksKg());
            ps.setDouble(3, tps.hitungTotalBerat());
            ps.setString(4, tps.getStatus());
            ps.setString(5, tps.getIdTPS());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new SmartWasteException("Gagal memperbarui TPS di database: " + e.getMessage(), e);
        }
    }

    public void hapusTPS(String idTPS) throws SmartWasteException {
        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) {
            return;
        }
        String sql = "DELETE FROM tps WHERE id_tps = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idTPS);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new SmartWasteException("Gagal menghapus TPS dari database: " + e.getMessage(), e);
        }
    }

    // --- Operasi Transaksi Sampah ---

    public void simpanSampahDanUpdateTPS(TempatPenampungan tps, Sampah sampah) throws SmartWasteException {
        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) {
            return;
        }
        String sqlInsert = "INSERT INTO sampah "
                + "(id_sampah, id_tps, jenis_sampah, berat_kg, hari_penumpukan, kategori_daur_ulang, tingkat_bahaya, skor_prioritas, tanggal_masuk) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        String sqlUpdateTps = "UPDATE tps SET volume_terisi = ?, status = ? WHERE id_tps = ?";

        boolean autoCommitSebelumnya = true;
        try {
            autoCommitSebelumnya = conn.getAutoCommit();
            conn.setAutoCommit(false);

            try (PreparedStatement ps = conn.prepareStatement(sqlInsert)) {
                ps.setString(1, sampah.getIdSampah());
                ps.setString(2, tps.getIdTPS());
                ps.setString(3, sampah.getKodeJenis());
                ps.setDouble(4, sampah.getBeratKg());

                if (sampah instanceof SampahOrganik) {
                    ps.setInt(5, ((SampahOrganik) sampah).getHariPenumpukan());
                    ps.setNull(6, Types.VARCHAR);
                    ps.setNull(7, Types.INTEGER);
                } else if (sampah instanceof SampahAnorganik) {
                    ps.setNull(5, Types.INTEGER);
                    ps.setString(6, ((SampahAnorganik) sampah).getKategoriDaurUlang());
                    ps.setNull(7, Types.INTEGER);
                } else if (sampah instanceof SampahB3) {
                    ps.setNull(5, Types.INTEGER);
                    ps.setNull(6, Types.VARCHAR);
                    ps.setInt(7, ((SampahB3) sampah).getTingkatBahaya());
                } else {
                    ps.setNull(5, Types.INTEGER);
                    ps.setNull(6, Types.VARCHAR);
                    ps.setNull(7, Types.INTEGER);
                }

                ps.setDouble(8, sampah.hitungPrioritas());
                ps.setTimestamp(9, new Timestamp(sampah.getTanggalMasuk().getTime()));
                ps.executeUpdate();
            }

            try (PreparedStatement psTps = conn.prepareStatement(sqlUpdateTps)) {
                psTps.setDouble(1, tps.hitungTotalBerat());
                psTps.setString(2, tps.getStatus());
                psTps.setString(3, tps.getIdTPS());
                psTps.executeUpdate();
            }

            conn.commit();
        } catch (SQLException e) {
            rollbackAman(conn);
            throw new SmartWasteException("Gagal menyimpan data sampah ke database: " + e.getMessage(), e);
        } finally {
            pulihkanAutoCommit(conn, autoCommitSebelumnya);
        }
    }

    // --- Operasi CRUD Armada ---

    public void simpanArmada(KendaraanPengangkut armada) throws SmartWasteException {
        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) {
            return;
        }
        String sql = "INSERT INTO kendaraan (id_kendaraan, no_plat, jenis_kendaraan, kapasitas_muat, status) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, armada.getIdKendaraan());
            ps.setString(2, armada.getNoPlat());
            ps.setString(3, armada.getJenisKendaraan());
            ps.setDouble(4, armada.getKapasitasMuatKg());
            ps.setString(5, armada.getStatus());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new SmartWasteException("Gagal menyimpan armada ke database: " + e.getMessage(), e);
        }
    }

    public void perbaruiArmada(KendaraanPengangkut armada) throws SmartWasteException {
        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) {
            return;
        }
        String sql = "UPDATE kendaraan SET no_plat = ?, jenis_kendaraan = ?, kapasitas_muat = ?, status = ? WHERE id_kendaraan = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, armada.getNoPlat());
            ps.setString(2, armada.getJenisKendaraan());
            ps.setDouble(3, armada.getKapasitasMuatKg());
            ps.setString(4, armada.getStatus());
            ps.setString(5, armada.getIdKendaraan());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new SmartWasteException("Gagal memperbarui armada di database: " + e.getMessage(), e);
        }
    }

    public void hapusArmada(String idKendaraan) throws SmartWasteException {
        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) {
            return;
        }
        String sql = "DELETE FROM kendaraan WHERE id_kendaraan = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idKendaraan);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new SmartWasteException("Gagal menghapus armada dari database: " + e.getMessage(), e);
        }
    }

    // --- Operasi Transaksi Jadwal Pengangkutan ---

    public void simpanJadwalBaru(JadwalPengangkutan jadwal) throws SmartWasteException {
        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) {
            return;
        }
        String sqlJadwal = "INSERT INTO jadwal_pengangkutan "
                + "(id_jadwal, id_tps, id_kendaraan, nama_supir, tanggal_tugas, volume_kg, status_jadwal) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        String sqlArmada = "UPDATE kendaraan SET status = ? WHERE id_kendaraan = ?";

        boolean autoCommitSebelumnya = true;
        try {
            autoCommitSebelumnya = conn.getAutoCommit();
            conn.setAutoCommit(false);

            try (PreparedStatement ps = conn.prepareStatement(sqlJadwal)) {
                ps.setString(1, jadwal.getIdJadwal());
                ps.setString(2, jadwal.getTpsTujuan().getIdTPS());
                ps.setString(3, jadwal.getArmada().getIdKendaraan());
                ps.setString(4, jadwal.getNamaSupir());
                ps.setDate(5, new java.sql.Date(jadwal.getTanggalTugas().getTime()));
                ps.setDouble(6, jadwal.getVolumeKg());
                ps.setString(7, jadwal.getStatusJadwal());
                ps.executeUpdate();
            }

            try (PreparedStatement psArmada = conn.prepareStatement(sqlArmada)) {
                psArmada.setString(1, jadwal.getArmada().getStatus());
                psArmada.setString(2, jadwal.getArmada().getIdKendaraan());
                psArmada.executeUpdate();
            }

            conn.commit();
        } catch (SQLException e) {
            rollbackAman(conn);
            throw new SmartWasteException("Gagal menyimpan jadwal pengangkutan ke database: " + e.getMessage(), e);
        } finally {
            pulihkanAutoCommit(conn, autoCommitSebelumnya);
        }
    }

    public void selesaikanJadwal(JadwalPengangkutan jadwal) throws SmartWasteException {
        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) {
            return;
        }
        String sqlJadwal = "UPDATE jadwal_pengangkutan SET status_jadwal = ? WHERE id_jadwal = ?";
        String sqlArmada = "UPDATE kendaraan SET status = ? WHERE id_kendaraan = ?";
        String sqlHapusSampah = "DELETE FROM sampah WHERE id_tps = ?";
        String sqlResetTps = "UPDATE tps SET volume_terisi = 0, status = 'KOSONG' WHERE id_tps = ?";

        boolean autoCommitSebelumnya = true;
        try {
            autoCommitSebelumnya = conn.getAutoCommit();
            conn.setAutoCommit(false);

            try (PreparedStatement ps = conn.prepareStatement(sqlJadwal)) {
                ps.setString(1, jadwal.getStatusJadwal());
                ps.setString(2, jadwal.getIdJadwal());
                ps.executeUpdate();
            }

            try (PreparedStatement ps = conn.prepareStatement(sqlArmada)) {
                ps.setString(1, jadwal.getArmada().getStatus());
                ps.setString(2, jadwal.getArmada().getIdKendaraan());
                ps.executeUpdate();
            }

            try (PreparedStatement ps = conn.prepareStatement(sqlHapusSampah)) {
                ps.setString(1, jadwal.getTpsTujuan().getIdTPS());
                ps.executeUpdate();
            }

            try (PreparedStatement ps = conn.prepareStatement(sqlResetTps)) {
                ps.setString(1, jadwal.getTpsTujuan().getIdTPS());
                ps.executeUpdate();
            }

            conn.commit();
        } catch (SQLException e) {
            rollbackAman(conn);
            throw new SmartWasteException("Gagal memperbarui penyelesaian pengangkutan di database: " + e.getMessage(), e);
        } finally {
            pulihkanAutoCommit(conn, autoCommitSebelumnya);
        }
    }

    public void batalkanJadwal(JadwalPengangkutan jadwal) throws SmartWasteException {
        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) {
            return;
        }
        String sqlJadwal = "UPDATE jadwal_pengangkutan SET status_jadwal = ? WHERE id_jadwal = ?";
        String sqlArmada = "UPDATE kendaraan SET status = ? WHERE id_kendaraan = ?";

        boolean autoCommitSebelumnya = true;
        try {
            autoCommitSebelumnya = conn.getAutoCommit();
            conn.setAutoCommit(false);

            try (PreparedStatement ps = conn.prepareStatement(sqlJadwal)) {
                ps.setString(1, jadwal.getStatusJadwal());
                ps.setString(2, jadwal.getIdJadwal());
                ps.executeUpdate();
            }

            try (PreparedStatement ps = conn.prepareStatement(sqlArmada)) {
                ps.setString(1, jadwal.getArmada().getStatus());
                ps.setString(2, jadwal.getArmada().getIdKendaraan());
                ps.executeUpdate();
            }

            conn.commit();
        } catch (SQLException e) {
            rollbackAman(conn);
            throw new SmartWasteException("Gagal membatalkan jadwal di database: " + e.getMessage(), e);
        } finally {
            pulihkanAutoCommit(conn, autoCommitSebelumnya);
        }
    }

    // --- Helper ---

    private TempatPenampungan cariTPSById(List<TempatPenampungan> daftarTPS, String idTPS) {
        for (TempatPenampungan t : daftarTPS) {
            if (t.getIdTPS().equalsIgnoreCase(idTPS)) {
                return t;
            }
        }
        return null;
    }

    private KendaraanPengangkut cariArmadaById(List<KendaraanPengangkut> daftarArmada, String idKendaraan) {
        for (KendaraanPengangkut k : daftarArmada) {
            if (k.getIdKendaraan().equalsIgnoreCase(idKendaraan)) {
                return k;
            }
        }
        return null;
    }

    private void rollbackAman(Connection conn) {
        try {
            conn.rollback();
        } catch (SQLException ignored) {
        }
    }

    private void pulihkanAutoCommit(Connection conn, boolean statusAwal) {
        try {
            conn.setAutoCommit(statusAwal);
        } catch (SQLException ignored) {
        }
    }
}
