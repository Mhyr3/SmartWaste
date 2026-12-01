-- Skrip DDL & Data Awal Database Smart Waste Collection System (D04)
-- Selaras dengan docs/RANCANGAN_SISTEM_D04.md, docs/KODE_IMPLEMENTASI_D04.md, dan model Java.

CREATE DATABASE IF NOT EXISTS db_smart_waste;
USE db_smart_waste;

-- Tabel Tempat Penampungan Sampah (TPS)
CREATE TABLE IF NOT EXISTS tps (
    id_tps VARCHAR(20) PRIMARY KEY,
    nama_lokasi VARCHAR(100) NOT NULL,
    kapasitas_maks DOUBLE NOT NULL,
    volume_terisi DOUBLE DEFAULT 0,
    status VARCHAR(30) DEFAULT 'KOSONG'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- Tabel Detail Sampah (menyimpan atribut khusus subclass Organik, Anorganik, B3)
CREATE TABLE IF NOT EXISTS sampah (
    id_sampah VARCHAR(20) PRIMARY KEY,
    id_tps VARCHAR(20) NOT NULL,
    jenis_sampah ENUM('ORGANIK', 'ANORGANIK', 'B3') NOT NULL,
    berat_kg DOUBLE NOT NULL,
    hari_penumpukan INT NULL,
    kategori_daur_ulang VARCHAR(50) NULL,
    tingkat_bahaya INT NULL,
    skor_prioritas DOUBLE NOT NULL,
    tanggal_masuk TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (id_tps) REFERENCES tps(id_tps) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- Tabel Armada Kendaraan Pengangkut
CREATE TABLE IF NOT EXISTS kendaraan (
    id_kendaraan VARCHAR(20) PRIMARY KEY,
    no_plat VARCHAR(15) NOT NULL UNIQUE,
    jenis_kendaraan VARCHAR(50) NOT NULL,
    kapasitas_muat DOUBLE NOT NULL,
    status VARCHAR(20) DEFAULT 'TERSEDIA'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- Tabel Jadwal & Riwayat Transaksi Pengangkutan
CREATE TABLE IF NOT EXISTS jadwal_pengangkutan (
    id_jadwal VARCHAR(20) PRIMARY KEY,
    id_tps VARCHAR(20) NOT NULL,
    id_kendaraan VARCHAR(20) NOT NULL,
    nama_supir VARCHAR(100) NOT NULL,
    tanggal_tugas DATE NOT NULL,
    volume_kg DOUBLE NOT NULL,
    status_jadwal ENUM('TERJADWAL', 'SELESAI', 'BATAL') DEFAULT 'TERJADWAL',
    FOREIGN KEY (id_tps) REFERENCES tps(id_tps),
    FOREIGN KEY (id_kendaraan) REFERENCES kendaraan(id_kendaraan)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- Data awal TPS default (aman dijalankan berulang)
INSERT IGNORE INTO tps (id_tps, nama_lokasi, kapasitas_maks, volume_terisi, status) VALUES
    ('TPS-01', 'TPS Pasar Cikurubuk', 1000.0, 0.0, 'KOSONG'),
    ('TPS-02', 'TPS Kampus Unsil', 500.0, 0.0, 'KOSONG'),
    ('TPS-03', 'TPS RSUD Tasikmalaya', 800.0, 0.0, 'KOSONG');

-- Data awal Armada default (aman dijalankan berulang)
INSERT IGNORE INTO kendaraan (id_kendaraan, no_plat, jenis_kendaraan, kapasitas_muat, status) VALUES
    ('KND-01', 'Z-1357-FLY', 'Dump Truck', 2000.0, 'TERSEDIA'),
    ('KND-02', 'Z-4321-YAN', 'Dump Truck', 1200.0, 'TERSEDIA'),
    ('KND-03', 'Z-1234-IAN', 'Roda 3', 300.0, 'TERSEDIA');
