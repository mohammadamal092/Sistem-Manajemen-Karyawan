# Menjalankan SIMKA SGP di NetBeans

Kebutuhan: NetBeans 12+ (disarankan 17+), JDK 17+, MySQL/MariaDB (bisa dari Laragon/XAMPP).

1. **Siapkan database** (sekali saja) - jalankan di HeidiSQL/phpMyAdmin/terminal MySQL:
   `database/schema.sql`, lalu `database/seed_admin.sql` (akun awal: `admin` / `Admin@12345`).
2. **Atur koneksi** di `config/app.properties` (db.user, db.password). Port Laragon biasanya 3306, password root kosong.
3. **Buka proyek**: File > Open Project > pilih folder `SIMKA-SGP` (ikon cangkir kopi = proyek Java Ant).
4. **Pastikan JDK 17+**: klik kanan proyek > Properties > Libraries > Java Platform. Jika perlu, tambah JDK 17+ lewat Tools > Java Platforms.
5. **Run**: tekan F6 (Run Project). Kelas utama sudah diset `com.sgp.simka.App`. Build ulang: Shift+F11 (Clean and Build); hasil jar ada di `dist/`.

Catatan
- Jar di `lib/` (MySQL, jBCrypt, iText) sudah terdaftar di Libraries. Bila ingin tampilan FlatLaf, taruh `flatlaf-3.x.jar` di `lib/`, lalu klik kanan Libraries > Add JAR/Folder.
- `config/app.properties` dibaca relatif terhadap folder proyek; NetBeans menjalankan dari folder itu, jadi aman. Jika menjalankan jar dari `dist/`, salin folder `config/` ke samping `dist/` atau pakai `-Dsimka.config=PATH`.
- `test/SmokeTest.java` bisa dijalankan dengan klik kanan > Run File (menyentuh database, pakai DB uji).
- `pom.xml` dipindah ke `extras/pom.xml.maven` agar NetBeans tidak bingung antara proyek Ant dan Maven. File `build.bat`/`run.bat` lama tetap berfungsi.
