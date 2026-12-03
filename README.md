# SmartWastePBO

Aplikasi desktop Java Swing untuk memantau kapasitas Tempat Penampungan Sampah (TPS), mengurutkan prioritas pengangkutan dengan `PriorityQueue`, dan mengelola penugasan armada pengangkut. Proyek ini dibuat untuk UAS Pemrograman Berorientasi Objek (D04).

Secara default aplikasi terhubung ke database MySQL (`db_smart_waste`). Jika server MySQL belum aktif atau driver JDBC tidak tersedia di classpath, `SmartWasteManager` otomatis berjalan dalam mode in-memory menggunakan data awal bawaan.

## Fitur dan Aturan Sistem

### 1. Monitoring TPS & Input Sampah (Tab 1)
- CRUD data TPS (`idTPS`, `namaLokasi`, `kapasitasMaksKg`). TPS tidak dapat dihapus jika masih menampung sampah atau sudah tercatat pada riwayat jadwal pengangkutan.
- Input sampah ke TPS sesuai jenis (`ORGANIK`, `ANORGANIK`, `B3`) dengan validasi batas kapasitas; penambahan yang melebihi `kapasitasMaksKg` memicu `KapasitasPenuhException`.
- Status TPS dihitung dari persentase volume terisi:
  - `KOSONG`: 0%
  - `NORMAL`: > 0% dan < 80%
  - `SIAP_ANGKUT`: >= 80% dan < 100%
  - `PENUH`: >= 100%
- Sel status pada tabel TPS ditandai warna hijau (`KOSONG` / `NORMAL`), kuning (`SIAP_ANGKUT`), dan merah (`PENUH`).

### 2. Perhitungan Skor Prioritas (`PriorityQueue`)
- Tiap subclass `Sampah` menghitung skor prioritas berbeda lewat `hitungPrioritas()`:
  - `SampahOrganik`: `(beratKg * 1.5) + (hariPenumpukan * 2.0)` dengan `hariPenumpukan >= 1`
  - `SampahAnorganik`: `beratKg * 1.0` (menyimpan `kategoriDaurUlang`, default `Campuran`)
  - `SampahB3`: `(beratKg * 2.5) + (tingkatBahaya * 10.0)` dengan `tingkatBahaya` 1–5
- Skor total TPS adalah akumulasi skor seluruh sampah di dalamnya, ditambah `+50.0` ketika keterisian mencapai `>= 80%`.
- `TempatPenampungan` mengimplementasikan `Comparable` sehingga TPS dengan skor tertinggi (lalu persentase kapasitas tertinggi) berada di urutan teratas `PriorityQueue`.

### 3. Manajemen Armada (Tab 2)
- CRUD data kendaraan (`idKendaraan` otomatis `KND-XX` bila dikosongkan, `noPlat`, `jenisKendaraan`, `kapasitasMuatKg`, serta status `TERSEDIA`, `PERAWATAN`, atau `BERTUGAS`).
- Armada berstatus `BERTUGAS` atau yang sudah tercatat dalam riwayat jadwal tidak dapat dihapus.

### 4. Penjadwalan, Konfirmasi Supir & Laporan (Tab 3)
- Pembuatan jadwal penugasan supir untuk TPS yang berisi sampah menggunakan armada berstatus `TERSEDIA`. Jika berat sampah di TPS melebihi kapasitas muat kendaraan, sistem melempar `OverloadKendaraanException`.
- Saat jadwal diterbitkan (`TERJADWAL`), status armada berubah menjadi `BERTUGAS`.
- Konfirmasi selesai (`SELESAI`) mengosongkan sampah pada TPS terkait dan mengembalikan status armada menjadi `TERSEDIA`. Pembatalan jadwal (`BATAL`) mengembalikan status armada menjadi `TERSEDIA` tanpa mengosongkan TPS.
- Dialog laporan ringkasan menampilkan rekap TPS, volume tertampung per jenis sampah, status armada, dan riwayat pengangkutan, serta dapat disimpan ke berkas `.txt` atau dicetak.

## Struktur Proyek

```text
SmartWaste/
├── database/
│   └── db_smart_waste.sql          # Skrip DDL MySQL (4 tabel) dan data awal TPS & armada
├── dist/
│   ├── SmartWastePBO.jar           # Build JAR siap jalan
│   └── lib/
│       └── mysql-connector-j-26.10.0.jar
├── nbproject/                      # Konfigurasi proyek Ant / NetBeans
└── src/smartwaste/
    ├── Main.java                   # Entry point GUI dan argumen CLI "test"
    ├── TestScenarioRunner.java     # 10 skenario uji otomatis + verifikasi lanjutan
    ├── database/
    │   ├── DatabaseConnection.java # Koneksi JDBC MySQL (localhost:3306)
    │   └── SmartWasteDAO.java      # CRUD & transaksi sinkronisasi MySQL
    ├── exception/
    │   ├── SmartWasteException.java
    │   ├── KapasitasPenuhException.java
    │   └── OverloadKendaraanException.java
    ├── model/
    │   ├── Sampah.java
    │   ├── SampahOrganik.java
    │   ├── SampahAnorganik.java
    │   ├── SampahB3.java
    │   ├── TempatPenampungan.java
    │   ├── KendaraanPengangkut.java
    │   └── JadwalPengangkutan.java
    ├── service/
    │   └── SmartWasteManager.java  # Logika bisnis, PriorityQueue, laporan
    └── view/
        └── MainFrame.java          # Antarmuka desktop Java Swing
```

## Prasyarat & Setup Database

- JDK 26 atau lebih baru (sesuai `javac.source=26` dan `javac.target=26` di [`nbproject/project.properties`](nbproject/project.properties)).
- MySQL / MariaDB (misalnya lewat Laragon atau XAMPP) pada `localhost:3306`.

Langkah menyiapkan database:

1. Jalankan layanan MySQL lokal.
2. Import [`database/db_smart_waste.sql`](database/db_smart_waste.sql) ke MySQL. Skrip ini membuat database `db_smart_waste` beserta tabel `tps`, `sampah`, `kendaraan`, `jadwal_pengangkutan`, dan data awal `TPS-01` s.d. `TPS-03` serta `KND-01` s.d. `KND-03`.
3. Konfigurasi koneksi di [`DatabaseConnection.java`](src/smartwaste/database/DatabaseConnection.java) memakai:
   - URL: `jdbc:mysql://localhost:3306/db_smart_waste?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Jakarta`
   - User: `root`
   - Password: `""` (kosong)

   Sesuaikan konstanta tersebut jika kredensial MySQL lokal berbeda.

## Menjalankan Aplikasi

### Dari JAR yang tersedia

```powershell
java -jar dist/SmartWastePBO.jar
```

### Dari NetBeans

Buka folder `SmartWaste` sebagai proyek NetBeans (`SmartWastePBO`).

Catatan: [`nbproject/project.properties`](nbproject/project.properties) masih merujuk ke path lokal `C:\Users\ryans\Downloads\mysql-connector-j-26.10.0.jar`. Jika build di komputer lain gagal karena library tidak ditemukan, arahkan ulang library `mysql-connector-j-26.10.0.jar` ke [`dist/lib/mysql-connector-j-26.10.0.jar`](dist/lib/mysql-connector-j-26.10.0.jar) lewat *Project Properties -> Libraries*.

### Kompilasi Manual (PowerShell)

```powershell
New-Item -ItemType Directory -Force -Path out | Out-Null
$sources = Get-ChildItem -Recurse -Filter *.java src | ForEach-Object { $_.FullName }
javac -encoding UTF-8 -cp "dist/lib/mysql-connector-j-26.10.0.jar" -d out $sources
java -cp "out;dist/lib/mysql-connector-j-26.10.0.jar" smartwaste.Main
```

*(Di Linux/macOS, ganti pemisah classpath `;` dengan `:`.)*

## Pengujian

Jalankan `TestScenarioRunner` melalui argumen `test`:

```powershell
java -jar dist/SmartWastePBO.jar test
```

Atau menggunakan kelas hasil kompilasi di `build/classes`:

```powershell
java -cp build/classes smartwaste.Main test
```

Runner memverifikasi 10 skenario utama (registrasi TPS & armada, skor polimorfik Organik/Anorganik/B3, status `SIAP_ANGKUT`, `KapasitasPenuhException`, urutan `PriorityQueue`, `OverloadKendaraanException`, penjadwalan sukses, dan konfirmasi selesai) beserta pengujian lanjutan untuk update/hapus TPS & armada, pembatalan jadwal, dan laporan ringkasan. Pengujian berjalan dalam mode in-memory (`new SmartWasteManager(false)`) sehingga tidak mengubah isi database MySQL.
