-- Hanya untuk INSTALASI BARU (bukan migrasi). Membuat 1 akun Super Admin awal.
--   username : admin
--   password : Admin@12345   (WAJIB diganti saat login pertama)
USE simka_sgp;
INSERT INTO karyawan (id_karyawan, nama_karyawan, jenis_kelamin, tanggal_masuk, tipe_karyawan)
VALUES ('ADM-001', 'Administrator Sistem', 'Laki-Laki', CURDATE(), 'Tetap');
INSERT INTO users (id_karyawan, username, password_hash, level_akses, wajib_ganti_password)
VALUES ('ADM-001', 'admin', '$2a$10$LRHBqPKnM8wzG1GLv0IzB.6iMAeoED7hvkneYC5MeUSXiM7o9e2s2', 'Super Admin', 1);
