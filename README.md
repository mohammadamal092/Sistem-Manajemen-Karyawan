# SIMKA SGP v2
Sistem Informasi Manajemen Data Karyawan - PT SGP Elektronik Indonesia (Java Swing + MySQL/MariaDB)

Versi rapi dari project `Master_Admin`: fitur yang sama, kode dan database dibersihkan, tampilan modern.

![Dashboard](docs/2-dashboard.png)

## Menjalankan

**Kebutuhan:** JDK 17+ dan MySQL 8 / MariaDB 10.4+.

1. **Buat database** (instalasi baru):
   ```
   mysql -u root -p < database/schema.sql
   mysql -u root -p < database/seed_admin.sql      # akun awal: admin / Admin@12345 (wajib diganti saat login pertama)
   ```
2. **Atur koneksi** di `config/app.properties` (url, user, password). Password juga bisa lewat variabel lingkungan `SIMKA_DB_PASSWORD`.
3. **Build & jalankan:** `./build.sh && ./run.sh` (Windows: `build.bat` lalu `run.bat`).

### Memindahkan data dari aplikasi lama
Setelah langkah 1 (tanpa `seed_admin.sql`), dengan database lama bernama `admin` masih ada:
```
java -cp "simka-sgp.jar;lib/*" com.sgp.simka.tools.MigrasiDataLama admin     # Linux/macOS: pakai ':' bukan ';'
```
Semua yang diperbaiki otomatis dicatat di `migrasi_laporan.txt`. Semua password lama di-hash dan **wajib diganti** saat login pertama.

## Hak akses
| Menu | Super Admin | Admin | Karyawan |
|---|:-:|:-:|:-:|
| Dashboard | ✔ | ✔ | ✔ (profil + saldo cuti) |
| Karyawan, Departemen, Jabatan, Absensi, Mutasi | ✔ | ✔ | - |
| Cuti / Resign / Gaji | kelola semua | kelola semua | ajukan & lihat milik sendiri |
| Akun Pengguna, Log Aktivitas | ✔ | - | - |

Pemeriksaan hak akses dilakukan di lapisan service, bukan hanya dengan menyembunyikan menu.

## Yang diperbaiki dibanding versi lama
**Keamanan:** password di-hash BCrypt (sebelumnya teks biasa); akun terkunci 5 menit setelah 5 kali salah; kebijakan password (min. 8, huruf + angka); karyawan resign tidak bisa login; tidak bisa menyetujui pengajuan sendiri; semua SQL memakai PreparedStatement; log aktivitas (audit).

**Database:** 13 foreign key + CHECK constraint; 4 tabel mutasi yang tumpang tindih jadi 1; trigger nomor diganti penomoran aman di aplikasi; `jenis_cuti` jadi tabel master; gaji unik per karyawan per periode; tabel kosong tak terpakai dibuang (`detail_penggajian`, `saldo_cuti`, `import_absensi_log`, `jenis_cuti` lama).

**Aturan bisnis baru/diperbaiki:** mutasi benar-benar mengubah departemen/jabatan karyawan (sebelumnya hanya dicatat); cuti memeriksa bentrok tanggal dan kuota tahunan; resign yang disetujui otomatis menonaktifkan karyawan saat tanggalnya tiba; gaji berstatus draft → final → dibayar, bisa diproses massal dari data absensi; slip gaji PDF.

**Hasil migrasi data contohmu:** 22 perbaikan otomatis, di antaranya 7 relasi yatim (departemen/jabatan id 3 dan 4 yang tidak ada di master), `gaji_bersih` yang salah 10x lipat (mis. 40.000.000 padahal 4.000.000), 4 periode gaji berbulan 0, dan 1 gaji ganda.

**Kode:** arsitektur berlapis `ui → service → dao → Db` (sebelumnya query bercampur di form); 1 kerangka tabel (`CrudPage`) dipakai semua halaman; dependensi tinggal 3 jar (sebelumnya puluhan, termasuk JasperReports).

## Struktur
```
src/com/sgp/simka/
  config/   AppConfig, Db (JDBC helper), DataAccessException
  model/    record/entitas
  dao/      semua query SQL
  service/  aturan bisnis + validasi + hak akses
  ui/       Swing: tema, komponen, halaman
  report/   slip gaji PDF
  tools/    MigrasiDataLama
database/   schema.sql, seed_admin.sql
test/       SmokeTest (32 pemeriksaan aturan bisnis), UiShot (tangkapan layar)
```

## Catatan jujur
- Diuji di Linux (JDK 21, MariaDB 10.11) dengan layar virtual. **Belum dicoba di Windows**; huruf akan memakai Segoe UI otomatis.
- Tema bawaan Nimbus yang disesuaikan. Untuk tampilan lebih halus, taruh `flatlaf-3.x.jar` di `lib/` lalu build ulang; otomatis terpakai tanpa ubah kode.
- Laporan JasperReports lama diganti ekspor PDF/CSV dari tabel + slip gaji PDF. Template `.jrxml` lama tidak ikut dipindah.
- Impor absensi dari mesin (`import_absensi_log`) belum dipindah; absensi saat ini diinput manual.
- Operasi database berjalan di thread UI; nyaman untuk DB lokal/LAN, tapi bila server jauh/lambat, layar bisa terasa menggantung sesaat.
- `pom.xml` disediakan untuk Maven tetapi belum diuji (build resmi: `build.sh`/`build.bat`).
- Data contoh lama masih berisi data uji (mis. "klnadflk", "IT Suppport"); bersihkan sebelum dipakai nyata.
- Tunjangan hanya satu angka total per slip; komponen tunjangan terperinci belum ada.
