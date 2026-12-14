
CREATE DATABASE IF NOT EXISTS simka_sgp CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE simka_sgp;

CREATE TABLE line_no (
  id_line_no int(11) NOT NULL AUTO_INCREMENT,
  nama_line_no varchar(50) NOT NULL,
  keterangan varchar(100) DEFAULT NULL,
  created_at timestamp NOT NULL DEFAULT current_timestamp(),
  PRIMARY KEY (id_line_no),
  UNIQUE KEY uq_line_no_nama (nama_line_no)
) ENGINE=InnoDB;

CREATE TABLE jabatan (
  id_jabatan   INT           NOT NULL AUTO_INCREMENT,
  nama_jabatan VARCHAR(100)  NOT NULL,
  gaji_pokok   DECIMAL(15,2) NOT NULL DEFAULT 0,
  keterangan   VARCHAR(255)  NULL,
  created_at   TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id_jabatan),
  UNIQUE KEY uq_jabatan_nama (nama_jabatan),
  CONSTRAINT ck_jabatan_gaji CHECK (gaji_pokok >= 0)
) ENGINE=InnoDB;

CREATE TABLE karyawan (
  id_karyawan   VARCHAR(20)  NOT NULL,
  nip           VARCHAR(30)  NULL,
  nama_karyawan VARCHAR(100) NOT NULL,
  jenis_kelamin ENUM('Laki-Laki','Perempuan') NOT NULL,
  tanggal_lahir DATE         NULL,
  alamat        TEXT         NULL,
  no_telepon    VARCHAR(20)  NULL,
  email         VARCHAR(100) NULL,
  tanggal_masuk DATE         NOT NULL,
  tipe_karyawan ENUM('Tetap','Bulanan Kontrak','Harian Kontrak','Harian Lepas','Magang','Prakerin','Masa Tenggang')
                NOT NULL DEFAULT 'Bulanan Kontrak',
  status_kerja  ENUM('Aktif','Resign') NOT NULL DEFAULT 'Aktif',
  id_line_no INT          NULL,
  id_jabatan    INT          NULL,
  gaji_pokok    DECIMAL(15,2) NOT NULL DEFAULT 0,
  foto          MEDIUMBLOB   NULL,
  created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  id_golongan   int(11)      NULL,
  PRIMARY KEY (id_karyawan),
  UNIQUE KEY uq_karyawan_nip (nip),
  KEY ix_karyawan_nama (nama_karyawan),
  KEY ix_karyawan_status (status_kerja),
  CONSTRAINT fk_karyawan_line_no FOREIGN KEY (id_line_no) REFERENCES line_no (id_line_no) ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT fk_karyawan_jabatan    FOREIGN KEY (id_jabatan)    REFERENCES jabatan (id_jabatan)       ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT ck_karyawan_gaji CHECK (gaji_pokok >= 0)
) ENGINE=InnoDB;


CREATE TABLE users (
  id_user              INT          NOT NULL AUTO_INCREMENT,
  id_karyawan          VARCHAR(20)  NOT NULL,
  username             VARCHAR(50)  NOT NULL,
  password_hash        VARCHAR(100) NOT NULL,
  level_akses          ENUM('Super Admin','Admin','Karyawan') NOT NULL DEFAULT 'Karyawan',
  aktif                TINYINT(1)   NOT NULL DEFAULT 1,
  wajib_ganti_password TINYINT(1)   NOT NULL DEFAULT 0,
  terakhir_login       DATETIME     NULL,
  created_at           TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id_user),
  UNIQUE KEY uq_users_username (username),
  UNIQUE KEY uq_users_karyawan (id_karyawan),
  CONSTRAINT fk_users_karyawan FOREIGN KEY (id_karyawan) REFERENCES karyawan (id_karyawan) ON UPDATE CASCADE ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE jenis_cuti (
  id_jenis_cuti        INT          NOT NULL AUTO_INCREMENT,
  nama_jenis_cuti      VARCHAR(100) NOT NULL,
  jatah_hari_per_tahun INT          NULL COMMENT 'NULL = tidak dibatasi',
  PRIMARY KEY (id_jenis_cuti),
  UNIQUE KEY uq_jenis_cuti_nama (nama_jenis_cuti)
) ENGINE=InnoDB;

CREATE TABLE cuti (
  id_cuti             INT          NOT NULL AUTO_INCREMENT,
  nomor_cuti          VARCHAR(30)  NOT NULL,
  id_karyawan         VARCHAR(20)  NOT NULL,
  id_jenis_cuti       INT          NOT NULL,
  tanggal_pengajuan   DATE         NOT NULL,
  tanggal_mulai       DATE         NOT NULL,
  tanggal_selesai     DATE         NOT NULL,
  jumlah_hari         INT          NOT NULL,
  alasan              TEXT         NOT NULL,
  status_cuti         ENUM('Menunggu','Disetujui','Ditolak') NOT NULL DEFAULT 'Menunggu',
  keterangan_approval TEXT         NULL,
  disetujui_oleh      VARCHAR(100) NULL,
  tanggal_keputusan   DATETIME     NULL,
  created_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id_cuti),
  UNIQUE KEY uq_cuti_nomor (nomor_cuti),
  KEY ix_cuti_karyawan (id_karyawan, tanggal_mulai),
  KEY ix_cuti_status (status_cuti),
  CONSTRAINT fk_cuti_karyawan FOREIGN KEY (id_karyawan)   REFERENCES karyawan (id_karyawan)     ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT fk_cuti_jenis    FOREIGN KEY (id_jenis_cuti) REFERENCES jenis_cuti (id_jenis_cuti) ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT ck_cuti_tanggal CHECK (tanggal_selesai >= tanggal_mulai),
  CONSTRAINT ck_cuti_hari    CHECK (jumlah_hari > 0)
) ENGINE=InnoDB;

CREATE TABLE mutasi (
  id_mutasi           INT          NOT NULL AUTO_INCREMENT,
  nomor_mutasi        VARCHAR(30)  NOT NULL,
  id_karyawan         VARCHAR(20)  NOT NULL,
  tanggal_mutasi      DATE         NOT NULL,
  id_line_no_lama     INT          NULL,
  id_jabatan_lama     INT          NULL,
  id_line_no_baru     INT          NULL,
  id_jabatan_baru     INT          NULL,
  lokasi_baru         VARCHAR(100) NULL,
  alasan              TEXT         NOT NULL,
  dibuat_oleh         VARCHAR(100) NULL,
  keterangan_legacy   TEXT         NULL COMMENT 'Teks asli data lama yang tidak bisa dipetakan ke master',
  created_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id_mutasi),
  UNIQUE KEY uq_mutasi_nomor (nomor_mutasi),
  KEY ix_mutasi_karyawan (id_karyawan),
  CONSTRAINT fk_mutasi_karyawan FOREIGN KEY (id_karyawan)        REFERENCES karyawan (id_karyawan)     ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT fk_mutasi_line_no_lama FOREIGN KEY (id_line_no_lama) REFERENCES line_no (id_line_no) ON UPDATE CASCADE ON DELETE SET NULL,
  CONSTRAINT fk_mutasi_jab_lama FOREIGN KEY (id_jabatan_lama)    REFERENCES jabatan (id_jabatan)       ON UPDATE CASCADE ON DELETE SET NULL,
  CONSTRAINT fk_mutasi_line_no_baru FOREIGN KEY (id_line_no_baru) REFERENCES line_no (id_line_no)       ON UPDATE CASCADE ON DELETE SET NULL,
  CONSTRAINT fk_mutasi_jab_baru FOREIGN KEY (id_jabatan_baru)    REFERENCES jabatan (id_jabatan)       ON UPDATE CASCADE ON DELETE SET NULL
) ENGINE=InnoDB;

CREATE TABLE resign (
  id_resign           INT          NOT NULL AUTO_INCREMENT,
  nomor_pengajuan     VARCHAR(30)  NOT NULL,
  id_karyawan         VARCHAR(20)  NOT NULL,
  tanggal_pengajuan   DATE         NOT NULL,
  tanggal_resign      DATE         NOT NULL,
  alasan              TEXT         NOT NULL,
  lampiran            MEDIUMBLOB   NULL,
  nama_file_lampiran  VARCHAR(255) NULL,
  status_resign       ENUM('Menunggu','Disetujui','Ditolak') NOT NULL DEFAULT 'Menunggu',
  keterangan_approval TEXT         NULL,
  disetujui_oleh      VARCHAR(100) NULL,
  tanggal_keputusan   DATETIME     NULL,
  created_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id_resign),
  UNIQUE KEY uq_resign_nomor (nomor_pengajuan),
  KEY ix_resign_karyawan (id_karyawan),
  KEY ix_resign_status (status_resign),
  CONSTRAINT fk_resign_karyawan FOREIGN KEY (id_karyawan) REFERENCES karyawan (id_karyawan) ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT ck_resign_tanggal CHECK (tanggal_resign >= tanggal_pengajuan)
) ENGINE=InnoDB;

CREATE TABLE absensi (
  id_absensi      BIGINT       NOT NULL AUTO_INCREMENT,
  id_karyawan     VARCHAR(20)  NOT NULL,
  tanggal         DATE         NOT NULL,
  jam_masuk       TIME         NULL,
  jam_pulang      TIME         NULL,
  status_absensi  ENUM('hadir','izin','sakit','alpha','cuti','libur') NOT NULL DEFAULT 'hadir',
  terlambat_menit INT          NOT NULL DEFAULT 0,
  keterangan      VARCHAR(255) NULL,
  created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id_absensi),
  UNIQUE KEY uq_absensi_harian (id_karyawan, tanggal),
  KEY ix_absensi_tanggal (tanggal),
  CONSTRAINT fk_absensi_karyawan FOREIGN KEY (id_karyawan) REFERENCES karyawan (id_karyawan) ON UPDATE CASCADE ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE penggajian (
  id_penggajian    BIGINT        NOT NULL AUTO_INCREMENT,
  id_karyawan      VARCHAR(20)   NOT NULL,
  periode_bulan    TINYINT       NOT NULL,
  periode_tahun    SMALLINT      NOT NULL,
  tanggal_proses   DATE          NOT NULL,
  jumlah_hadir     INT           NOT NULL DEFAULT 0,
  jumlah_izin      INT           NOT NULL DEFAULT 0,
  jumlah_sakit     INT           NOT NULL DEFAULT 0,
  jumlah_alpha     INT           NOT NULL DEFAULT 0,
  gaji_pokok       DECIMAL(15,2) NOT NULL DEFAULT 0,
  total_tunjangan  DECIMAL(15,2) NOT NULL DEFAULT 0,
  total_bonus      DECIMAL(15,2) NOT NULL DEFAULT 0,
  potongan_alpha   DECIMAL(15,2) NOT NULL DEFAULT 0,
  total_potongan   DECIMAL(15,2) NOT NULL DEFAULT 0 COMMENT 'Potongan lain di luar alpha',
  gaji_bersih      DECIMAL(15,2) NOT NULL DEFAULT 0,
  status_bayar     ENUM('draft','final','dibayar') NOT NULL DEFAULT 'draft',
  tanggal_bayar    DATE          NULL,
  created_at       TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at       TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id_penggajian),
  UNIQUE KEY uq_gaji_periode (id_karyawan, periode_bulan, periode_tahun),
  CONSTRAINT fk_gaji_karyawan FOREIGN KEY (id_karyawan) REFERENCES karyawan (id_karyawan) ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT ck_gaji_bulan CHECK (periode_bulan BETWEEN 1 AND 12)
) ENGINE=InnoDB;

CREATE TABLE penomoran (
  jenis    VARCHAR(10) NOT NULL,
  tahun    SMALLINT    NOT NULL,
  terakhir INT         NOT NULL DEFAULT 0,
  PRIMARY KEY (jenis, tahun)
) ENGINE=InnoDB;

CREATE TABLE pengaturan (
  kunci VARCHAR(50)  NOT NULL,
  nilai VARCHAR(255) NOT NULL,
  PRIMARY KEY (kunci)
) ENGINE=InnoDB;

CREATE TABLE audit_log (
  id_log   BIGINT       NOT NULL AUTO_INCREMENT,
  waktu    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  username VARCHAR(50)  NULL,
  aksi     VARCHAR(30)  NOT NULL,
  entitas  VARCHAR(30)  NOT NULL,
  detail   VARCHAR(500) NULL,
  PRIMARY KEY (id_log),
  KEY ix_audit_waktu (waktu)
) ENGINE=InnoDB;

CREATE TABLE golongan (
  id_golongan int(11) NOT NULL AUTO_INCREMENT,
  nama_golongan varchar(25) NOT NULL,
  keterangan varchar(255) DEFAULT NULL,
  created_at timestamp NOT NULL DEFAULT current_timestamp(),
  PRIMARY KEY (id_golongan),
  UNIQUE KEY uq_golongan_nama (nama_golongan)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


-- Tabel departemen lama dipertahankan agar data dari dump asal tidak hilang.
CREATE TABLE departemen (
  id_departemen INT NOT NULL AUTO_INCREMENT,
  nama_departemen VARCHAR(100) NOT NULL,
  keterangan VARCHAR(255) DEFAULT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id_departemen),
  UNIQUE KEY uq_departemen_nama (nama_departemen)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


-- Relasi golongan karyawan ditambahkan setelah tabel golongan dibuat.
ALTER TABLE karyawan
  ADD KEY ix_karyawan_golongan (id_golongan),
  ADD CONSTRAINT fk_karyawan_golongan FOREIGN KEY (id_golongan)
    REFERENCES golongan (id_golongan) ON UPDATE CASCADE ON DELETE SET NULL;


-- ============================================================
-- DATA AWAL DARI simka_sgp.sql
-- ============================================================

-- Data tabel departemen
INSERT INTO `departemen` (`id_departemen`, `nama_departemen`, `keterangan`, `created_at`) VALUES
(1, 'ACCOUNTING', NULL, '2026-12-09 07:59:49'),
(2, 'CB-STAFF', NULL, '2026-12-09 08:02:04');

-- Data tabel line_no
INSERT INTO `line_no` (`id_line_no`, `nama_line_no`, `keterangan`, `created_at`) VALUES
(2, 'ACCOUNTING', NULL, '2026-12-09 08:34:59'),
(4, 'CB-STAFF', NULL, '2026-12-10 02:18:04'),
(5, 'CB-STORE', NULL, '2026-12-10 02:18:11'),
(6, 'DRIVER', NULL, '2026-12-10 02:18:16'),
(7, 'ENG AI/SMT', NULL, '2026-12-10 02:18:25'),
(8, 'ENG CB LINE', NULL, '2026-12-10 02:18:31'),
(9, 'ENG HIROSE', NULL, '2026-12-10 02:18:38'),
(10, 'FACILITY', NULL, '2026-12-10 02:18:49'),
(11, 'HRD', NULL, '2026-12-10 02:18:55'),
(12, 'LOGISTIK', NULL, '2026-12-10 02:19:03'),
(13, 'LOGISTIK CUST', NULL, '2026-12-10 02:19:50'),
(14, 'MANAGEMENT', NULL, '2026-12-10 02:19:58'),
(15, 'MT-DC-A', NULL, '2026-12-10 02:20:06'),
(16, 'MT-DC-B', NULL, '2026-12-10 02:20:14'),
(17, 'MT-ML-1A', NULL, '2026-12-10 02:20:24'),
(18, 'MT-ML-1B', NULL, '2026-12-10 02:20:35'),
(19, 'MT-ML-2A', NULL, '2026-12-10 02:20:44'),
(20, 'MT-ML-2B', NULL, '2026-12-10 02:20:50'),
(21, 'PKL ACCOUNTING', NULL, '2026-12-10 02:21:02'),
(22, 'PKL AI/SMT', NULL, '2026-12-10 02:21:11'),
(23, 'PKL CB-STORE', NULL, '2026-12-10 02:21:47'),
(24, 'PKL LOGISTIK', NULL, '2026-12-10 02:21:55'),
(25, 'PKL MT-DC-A', NULL, '2026-12-10 02:22:12'),
(26, 'PKL MT-DC-B', NULL, '2026-12-10 02:22:16'),
(27, 'PKL MT-ML-1A', NULL, '2026-12-10 02:22:43'),
(28, 'PKL MT-ML-1B', NULL, '2026-12-10 02:22:49'),
(29, 'PKL MT-ML-2A', NULL, '2026-12-10 02:22:56'),
(30, 'PKL MT-ML-2B', NULL, '2026-12-10 02:23:01'),
(31, 'PKL TF-DC', NULL, '2026-12-10 02:23:08'),
(32, 'PKL TF-FA', NULL, '2026-12-10 02:23:17'),
(33, 'PROD AI/SMT', NULL, '2026-12-10 02:23:52'),
(34, 'PURCHASING', NULL, '2026-12-10 02:23:59'),
(35, 'QA AI/SMT', NULL, '2026-12-10 02:24:06'),
(36, 'QA CB', NULL, '2026-12-10 02:24:14'),
(37, 'QA CB LINE', NULL, '2026-12-10 02:24:29'),
(38, 'QA CUST', NULL, '2026-12-10 02:24:36'),
(39, 'QA HIROSE', NULL, '2026-12-10 02:24:43'),
(40, 'SECURITY', NULL, '2026-12-10 02:24:47'),
(41, 'TF-DC', NULL, '2026-12-10 02:24:53'),
(42, 'TF-FA', NULL, '2026-12-10 02:24:59');

-- Data tabel jabatan
INSERT INTO `jabatan` (`id_jabatan`, `nama_jabatan`, `gaji_pokok`, `keterangan`, `created_at`) VALUES
(1, 'Anggota', 0.00, NULL, '2026-12-09 07:27:19'),
(2, 'ASST ENG 3', 0.00, NULL, '2026-12-09 07:28:07'),
(3, 'ASST ENG 4', 0.00, NULL, '2026-12-09 07:28:22'),
(4, 'ASST MGR 2', 0.00, NULL, '2026-12-09 07:28:32'),
(5, 'ASST OFFICER 2', 0.00, NULL, '2026-12-09 07:28:43'),
(6, 'ASST OFFICER 3', 0.00, NULL, '2026-12-09 07:28:53'),
(7, 'ASST SUPV 3', 0.00, NULL, '2026-12-09 07:29:01'),
(8, 'ASST SUPV 4', 0.00, NULL, '2026-12-09 07:29:17'),
(9, 'ASST MANAGER 4', 0.00, NULL, '2026-12-09 07:30:09'),
(10, 'ASST SPV 3', 0.00, NULL, '2026-12-09 07:30:22'),
(11, 'CLERK', 0.00, NULL, '2026-12-09 07:31:01'),
(12, 'CLERK 2', 0.00, NULL, '2026-12-09 07:31:06'),
(13, 'CLERK 3', 0.00, NULL, '2026-12-09 07:31:13'),
(16, 'CLERK 4', 0.00, NULL, '2026-12-09 07:31:24'),
(17, 'DRIVER 1', 0.00, NULL, '2026-12-09 07:31:49'),
(18, 'DRIVER 4', 0.00, NULL, '2026-12-09 07:31:55'),
(19, 'ENGINEER 2', 0.00, NULL, '2026-12-09 07:32:07'),
(20, 'ENGINEER 4', 0.00, NULL, '2026-12-09 07:32:33'),
(21, 'FINISH GOODS', 0.00, NULL, '2026-12-09 07:32:40'),
(22, 'FINISH GOODS 4', 0.00, NULL, '2026-12-09 07:32:53'),
(23, 'GA', 0.00, NULL, '2026-12-09 07:33:03'),
(24, 'INSPECTOR', 0.00, NULL, '2026-12-09 07:33:09'),
(25, 'LEADER', 0.00, NULL, '2026-12-09 07:33:14'),
(26, 'LEADER 1', 0.00, NULL, '2026-12-09 07:33:30'),
(27, 'LEADER 2', 0.00, NULL, '2026-12-09 07:33:36'),
(28, 'LEADER 3', 0.00, NULL, '2026-12-09 07:33:43'),
(29, 'LEADER 4', 0.00, NULL, '2026-12-09 07:33:48'),
(30, 'MANAGER', 0.00, NULL, '2026-12-09 07:34:20'),
(31, 'MANAGER PRODUKSI', 0.00, NULL, '2026-12-09 07:34:27'),
(32, 'OFFICER 3', 0.00, NULL, '2026-12-09 07:34:34'),
(33, 'OPERATOR', 0.00, NULL, '2026-12-09 07:34:40'),
(34, 'OPR MULTI', 0.00, NULL, '2026-12-09 07:34:45'),
(35, 'PROGRAMMER 3', 0.00, NULL, '2026-12-09 07:34:52'),
(36, 'RECEPTIONIST', 0.00, NULL, '2026-12-09 07:35:02'),
(37, 'REPAIR', 0.00, NULL, '2026-12-09 07:35:08'),
(38, 'SENIOR ENG', 0.00, NULL, '2026-12-09 07:35:13'),
(39, 'SENIOR ENGINEER', 0.00, NULL, '2026-12-09 07:35:42'),
(40, 'SENIOR OFFICER', 0.00, NULL, '2026-12-09 07:35:48'),
(41, 'SENIOR SUPERVISOR', 0.00, NULL, '2026-12-09 07:36:00'),
(42, 'STORE KEEPER', 0.00, NULL, '2026-12-09 07:36:13'),
(43, 'STORE KEEPER 3', 0.00, NULL, '2026-12-09 07:36:22'),
(44, 'STORE KEEPER 4', 0.00, NULL, '2026-12-09 07:36:30'),
(45, 'SUPERINTENDENT', 0.00, NULL, '2026-12-09 07:37:00'),
(46, 'SUPERITENDENT', 0.00, NULL, '2026-12-09 07:37:24'),
(47, 'SUPERVISOR 1', 0.00, NULL, '2026-12-09 07:37:42'),
(48, 'SUPERVISOR 3', 0.00, NULL, '2026-12-09 07:38:13'),
(49, 'SUPERVISOR 4', 0.00, NULL, '2026-12-09 07:38:19'),
(50, 'TECHNICIAN 1', 0.00, NULL, '2026-12-09 07:38:38'),
(51, 'TECHNICIAN 2', 0.00, NULL, '2026-12-09 07:38:54'),
(52, 'TECHNICIAN 3', 0.00, NULL, '2026-12-09 07:38:58'),
(53, 'TECHNICIAN 4', 0.00, NULL, '2026-12-09 07:39:02'),
(54, 'TEKNISI', 0.00, NULL, '2026-12-09 07:39:12'),
(55, 'TEKNISI 1', 0.00, NULL, '2026-12-09 07:39:16'),
(56, 'TEKNISI 3', 0.00, NULL, '2026-12-09 07:39:26'),
(57, 'TEKNISI 4', 0.00, NULL, '2026-12-09 07:39:30');

-- Data tabel golongan
INSERT INTO `golongan` (`id_golongan`, `nama_golongan`, `keterangan`, `created_at`) VALUES
(1, 'GOL.B1', NULL, '2026-12-10 04:27:44'),
(2, 'GOL.B5', NULL, '2026-12-10 04:27:53'),
(3, 'GOL.B6', NULL, '2026-12-10 04:27:58'),
(4, 'GOL.B8', NULL, '2026-12-10 04:28:03'),
(5, 'GOL.B9', NULL, '2026-12-10 04:28:08'),
(6, 'GOL.C1', NULL, '2026-12-10 04:28:13'),
(7, 'GOL.C3', NULL, '2026-12-10 04:28:19'),
(8, 'GOL.C34', NULL, '2026-12-10 04:28:27'),
(9, 'GOL.C4', NULL, '2026-12-10 04:28:33');

-- Data tabel jenis_cuti
INSERT INTO `jenis_cuti` (`id_jenis_cuti`, `nama_jenis_cuti`, `jatah_hari_per_tahun`) VALUES
(1, 'Cuti Tahunan', 12),
(2, 'Cuti Sakit', NULL),
(3, 'Cuti Penting', NULL),
(4, 'Cuti Melahirkan', 90);

-- Data tabel karyawan
INSERT INTO `karyawan` (`id_karyawan`, `nip`, `nama_karyawan`, `jenis_kelamin`, `tanggal_lahir`, `alamat`, `no_telepon`, `email`, `tanggal_masuk`, `tipe_karyawan`, `status_kerja`, `id_line_no`, `id_jabatan`, `gaji_pokok`, `foto`, `created_at`, `updated_at`, `id_golongan`) VALUES
('ADM-001', NULL, 'Administrator Sistem', 'Laki-Laki', NULL, NULL, NULL, NULL, '2026-12-09', 'Tetap', 'Aktif', NULL, NULL, 0.00, NULL, '2026-12-09 07:18:57', '2026-12-11 12:27:55', NULL),
('AIBK1621', '3201021107040002', 'ARDIKA JULIANTO', 'Laki-Laki', '2004-07-11', 'karanggan tua, gunung putri, bogor', '087796483281', 'ardikajuli213@gmail.com', '2026-12-10', 'Bulanan Kontrak', 'Aktif', 7, 35, 5150000.00, NULL, '2026-12-10 03:17:03', '2026-12-10 07:34:51', 1);

-- Data tabel users
INSERT INTO `users` (`id_user`, `id_karyawan`, `username`, `password_hash`, `level_akses`, `aktif`, `wajib_ganti_password`, `terakhir_login`, `created_at`) VALUES
(1, 'ADM-001', 'admin', '$2a$10$JXcXUIMm6j8RiY5LyCn6Zun9yI22OQY1R9RxKYodkEeNHz7HASVuy', 'Super Admin', 1, 0, '2026-12-12 10:37:14', '2026-12-10 02:44:23');

-- Data tabel penomoran
INSERT INTO `penomoran` (`jenis`, `tahun`, `terakhir`) VALUES
('MUTASI', 2026, 1);

-- Data tabel pengaturan
INSERT INTO `pengaturan` (`kunci`, `nilai`) VALUES
('jam_masuk', '08:00'),
('nama_perusahaan', 'PT SGP Elektronik Indonesia'),
('potongan_alpha_per_hari', '50000');

-- Data tabel audit_log
INSERT INTO `audit_log` (`id_log`, `waktu`, `username`, `aksi`, `entitas`, `detail`) VALUES
(1, '2026-12-09 07:19:25', 'admin', 'LOGIN', 'users', NULL),
(2, '2026-12-09 07:27:19', 'admin', 'TAMBAH', 'jabatan', 'Anggota'),
(3, '2026-12-09 07:28:07', 'admin', 'TAMBAH', 'jabatan', 'ASST ENG 3'),
(4, '2026-12-09 07:28:22', 'admin', 'TAMBAH', 'jabatan', 'ASST ENG 4'),
(5, '2026-12-09 07:28:32', 'admin', 'TAMBAH', 'jabatan', 'ASST MGR 2'),
(6, '2026-12-09 07:28:43', 'admin', 'TAMBAH', 'jabatan', 'ASST OFFICER 2'),
(7, '2026-12-09 07:28:53', 'admin', 'TAMBAH', 'jabatan', 'ASST OFFICER 3'),
(8, '2026-12-09 07:29:01', 'admin', 'TAMBAH', 'jabatan', 'ASST SUPV 3'),
(9, '2026-12-09 07:29:17', 'admin', 'TAMBAH', 'jabatan', 'ASST SUPV 4'),
(10, '2026-12-09 07:30:09', 'admin', 'TAMBAH', 'jabatan', 'ASST MANAGER 4'),
(11, '2026-12-09 07:30:22', 'admin', 'TAMBAH', 'jabatan', 'ASST SPV 3'),
(12, '2026-12-09 07:31:01', 'admin', 'TAMBAH', 'jabatan', 'CLERK'),
(13, '2026-12-09 07:31:06', 'admin', 'TAMBAH', 'jabatan', 'CLERK 2'),
(14, '2026-12-09 07:31:13', 'admin', 'TAMBAH', 'jabatan', 'CLERK 3'),
(15, '2026-12-09 07:31:24', 'admin', 'TAMBAH', 'jabatan', 'CLERK 4'),
(16, '2026-12-09 07:31:49', 'admin', 'TAMBAH', 'jabatan', 'DRIVER 1'),
(17, '2026-12-09 07:31:55', 'admin', 'TAMBAH', 'jabatan', 'DRIVER 4'),
(18, '2026-12-09 07:32:07', 'admin', 'TAMBAH', 'jabatan', 'ENGINEER 2'),
(19, '2026-12-09 07:32:33', 'admin', 'TAMBAH', 'jabatan', 'ENGINEER 4'),
(20, '2026-12-09 07:32:40', 'admin', 'TAMBAH', 'jabatan', 'FINISH GOOD'),
(21, '2026-12-09 07:32:53', 'admin', 'TAMBAH', 'jabatan', 'FINISH GOODS 4'),
(22, '2026-12-09 07:32:59', 'admin', 'UBAH', 'jabatan', 'FINISH GOODS'),
(23, '2026-12-09 07:33:03', 'admin', 'TAMBAH', 'jabatan', 'GA'),
(24, '2026-12-09 07:33:09', 'admin', 'TAMBAH', 'jabatan', 'INSPECTOR'),
(25, '2026-12-09 07:33:14', 'admin', 'TAMBAH', 'jabatan', 'LEADER'),
(26, '2026-12-09 07:33:30', 'admin', 'TAMBAH', 'jabatan', 'LEADER 1'),
(27, '2026-12-09 07:33:36', 'admin', 'TAMBAH', 'jabatan', 'LEADER 2'),
(28, '2026-12-09 07:33:43', 'admin', 'TAMBAH', 'jabatan', 'LEADER 3'),
(29, '2026-12-09 07:33:48', 'admin', 'TAMBAH', 'jabatan', 'LEADER 4'),
(30, '2026-12-09 07:34:20', 'admin', 'TAMBAH', 'jabatan', 'MANAGER'),
(31, '2026-12-09 07:34:27', 'admin', 'TAMBAH', 'jabatan', 'MANAGER PRODUKSI'),
(32, '2026-12-09 07:34:34', 'admin', 'TAMBAH', 'jabatan', 'OFFICER 3'),
(33, '2026-12-09 07:34:40', 'admin', 'TAMBAH', 'jabatan', 'OPERATOR'),
(34, '2026-12-09 07:34:45', 'admin', 'TAMBAH', 'jabatan', 'OPR MULTI'),
(35, '2026-12-09 07:34:52', 'admin', 'TAMBAH', 'jabatan', 'PROGRAMMER 3'),
(36, '2026-12-09 07:35:02', 'admin', 'TAMBAH', 'jabatan', 'RECEPTIONIST'),
(37, '2026-12-09 07:35:08', 'admin', 'TAMBAH', 'jabatan', 'REPAIR'),
(38, '2026-12-09 07:35:13', 'admin', 'TAMBAH', 'jabatan', 'SENIOR ENG'),
(39, '2026-12-09 07:35:42', 'admin', 'TAMBAH', 'jabatan', 'SENIOR ENGINEER'),
(40, '2026-12-09 07:35:49', 'admin', 'TAMBAH', 'jabatan', 'SENIOR OFFICER'),
(41, '2026-12-09 07:36:00', 'admin', 'TAMBAH', 'jabatan', 'SENIOR SUPERVISOR'),
(42, '2026-12-09 07:36:13', 'admin', 'TAMBAH', 'jabatan', 'STORE KEEPER'),
(43, '2026-12-09 07:36:22', 'admin', 'TAMBAH', 'jabatan', 'STORE KEEPER 3'),
(44, '2026-12-09 07:36:30', 'admin', 'TAMBAH', 'jabatan', 'STORE KEEPER 4'),
(45, '2026-12-09 07:37:00', 'admin', 'TAMBAH', 'jabatan', 'SUPERINTENDENT'),
(46, '2026-12-09 07:37:24', 'admin', 'TAMBAH', 'jabatan', 'SUPERITENDENT'),
(47, '2026-12-09 07:37:42', 'admin', 'TAMBAH', 'jabatan', 'SUPERVISOR 1'),
(48, '2026-12-09 07:38:13', 'admin', 'TAMBAH', 'jabatan', 'SUPERVISOR 3'),
(49, '2026-12-09 07:38:19', 'admin', 'TAMBAH', 'jabatan', 'SUPERVISOR 4'),
(50, '2026-12-09 07:38:38', 'admin', 'TAMBAH', 'jabatan', 'TECHNICIAN 1'),
(51, '2026-12-09 07:38:54', 'admin', 'TAMBAH', 'jabatan', 'TECHNICIAN 2'),
(52, '2026-12-09 07:38:58', 'admin', 'TAMBAH', 'jabatan', 'TECHNICIAN 3'),
(53, '2026-12-09 07:39:02', 'admin', 'TAMBAH', 'jabatan', 'TECHNICIAN 4'),
(54, '2026-12-09 07:39:12', 'admin', 'TAMBAH', 'jabatan', 'TEKNISI 1'),
(55, '2026-12-09 07:39:16', 'admin', 'TAMBAH', 'jabatan', 'TEKNISI 2'),
(56, '2026-12-09 07:39:26', 'admin', 'TAMBAH', 'jabatan', 'TEKNISI 3'),
(57, '2026-12-09 07:39:30', 'admin', 'TAMBAH', 'jabatan', 'TEKNISI 4'),
(58, '2026-12-09 07:39:42', 'admin', 'UBAH', 'jabatan', 'TEKNISI'),
(59, '2026-12-09 07:39:48', 'admin', 'UBAH', 'jabatan', 'TEKNISI 1'),
(60, '2026-12-09 07:45:48', 'admin', 'LOGIN', 'users', NULL),
(61, '2026-12-09 07:55:20', 'admin', 'LOGIN', 'users', NULL),
(62, '2026-12-09 07:55:43', 'admin', 'GANTI_PASSWORD', 'users', 'username=admin'),
(63, '2026-12-09 07:56:43', NULL, 'LOGIN_GAGAL', 'users', 'username=admin'),
(64, '2026-12-09 07:56:45', NULL, 'LOGIN_GAGAL', 'users', 'username=admin'),
(65, '2026-12-09 07:56:52', NULL, 'LOGIN_GAGAL', 'users', 'username=admin'),
(66, '2026-12-09 07:57:10', NULL, 'LOGIN_GAGAL', 'users', 'username=admin'),
(67, '2026-12-09 07:57:21', 'admin', 'LOGIN', 'users', NULL),
(68, '2026-12-09 07:59:27', 'admin', 'LOGIN', 'users', NULL),
(69, '2026-12-09 07:59:49', 'admin', 'TAMBAH', 'Line.No', 'ACCOUNTING'),
(70, '2026-12-09 08:01:43', 'admin', 'LOGIN', 'users', NULL),
(71, '2026-12-09 08:02:04', 'admin', 'TAMBAH', 'Line.No', 'CB-STAFF'),
(72, '2026-12-09 08:21:04', 'admin', 'LOGIN', 'users', NULL),
(73, '2026-12-09 08:25:08', 'admin', 'LOGIN', 'users', NULL),
(74, '2026-12-09 08:28:56', 'admin', 'TAMBAH', 'Line.No', 'diak'),
(75, '2026-12-09 08:34:59', 'admin', 'TAMBAH', 'Line.No', 'ACCOUNTING'),
(76, '2026-12-09 08:35:02', 'admin', 'HAPUS', 'Line.No', 'id=1'),
(77, '2026-12-09 08:40:35', 'admin', 'LOGIN', 'users', NULL),
(78, '2026-12-10 01:57:59', 'admin', 'LOGIN', 'users', NULL),
(79, '2026-12-10 02:04:12', 'admin', 'LOGIN', 'users', NULL),
(80, '2026-12-10 02:08:26', 'admin', 'LOGIN', 'users', NULL),
(81, '2026-12-10 02:08:48', 'admin', 'TAMBAH', 'Line.No', 'Engineering'),
(82, '2026-12-10 02:15:31', 'admin', 'LOGIN', 'users', NULL),
(83, '2026-12-10 02:17:56', 'admin', 'HAPUS', 'Line.No', 'id=3'),
(84, '2026-12-10 02:18:04', 'admin', 'TAMBAH', 'Line.No', 'CB-STAFF'),
(85, '2026-12-10 02:18:11', 'admin', 'TAMBAH', 'Line.No', 'CB-STORE'),
(86, '2026-12-10 02:18:16', 'admin', 'TAMBAH', 'Line.No', 'DRIVER'),
(87, '2026-12-10 02:18:25', 'admin', 'TAMBAH', 'Line.No', 'ENG AI/SMT'),
(88, '2026-12-10 02:18:31', 'admin', 'TAMBAH', 'Line.No', 'ENG CB LINE'),
(89, '2026-12-10 02:18:38', 'admin', 'TAMBAH', 'Line.No', 'ENG HIROSE'),
(90, '2026-12-10 02:18:49', 'admin', 'TAMBAH', 'Line.No', 'FACILITY'),
(91, '2026-12-10 02:18:55', 'admin', 'TAMBAH', 'Line.No', 'HRD'),
(92, '2026-12-10 02:19:03', 'admin', 'TAMBAH', 'Line.No', 'LOGISTIK'),
(93, '2026-12-10 02:19:50', 'admin', 'TAMBAH', 'Line.No', 'LOGISTIK CUST'),
(94, '2026-12-10 02:19:58', 'admin', 'TAMBAH', 'Line.No', 'MANAGEMENT'),
(95, '2026-12-10 02:20:06', 'admin', 'TAMBAH', 'Line.No', 'MT-DC-A'),
(96, '2026-12-10 02:20:14', 'admin', 'TAMBAH', 'Line.No', 'MT-DC-B'),
(97, '2026-12-10 02:20:24', 'admin', 'TAMBAH', 'Line.No', 'MT-ML-1A'),
(98, '2026-12-10 02:20:35', 'admin', 'TAMBAH', 'Line.No', 'MT-ML-1B'),
(99, '2026-12-10 02:20:44', 'admin', 'TAMBAH', 'Line.No', 'MT-ML-2A'),
(100, '2026-12-10 02:20:50', 'admin', 'TAMBAH', 'Line.No', 'MT-ML-2B'),
(101, '2026-12-10 02:21:02', 'admin', 'TAMBAH', 'Line.No', 'PKL ACCOUNTING'),
(102, '2026-12-10 02:21:11', 'admin', 'TAMBAH', 'Line.No', 'PKL AI/SMT'),
(103, '2026-12-10 02:21:47', 'admin', 'TAMBAH', 'Line.No', 'PKL CB-STORE'),
(104, '2026-12-10 02:21:56', 'admin', 'TAMBAH', 'Line.No', 'PKL LOGISTIK'),
(105, '2026-12-10 02:22:12', 'admin', 'TAMBAH', 'Line.No', 'PKL MT-DC-A'),
(106, '2026-12-10 02:22:16', 'admin', 'TAMBAH', 'Line.No', 'PKL MT-DC-A\\B'),
(107, '2026-12-10 02:22:25', 'admin', 'UBAH', 'Line.No', 'PKL MT-DC-B'),
(108, '2026-12-10 02:22:43', 'admin', 'TAMBAH', 'Line.No', 'PKL MT-ML-1A'),
(109, '2026-12-10 02:22:49', 'admin', 'TAMBAH', 'Line.No', 'PKL MT-ML-1B'),
(110, '2026-12-10 02:22:56', 'admin', 'TAMBAH', 'Line.No', 'PKL MT-ML-2A'),
(111, '2026-12-10 02:23:01', 'admin', 'TAMBAH', 'Line.No', 'PKL MT-ML-2B'),
(112, '2026-12-10 02:23:08', 'admin', 'TAMBAH', 'Line.No', 'PKL TF-DC'),
(113, '2026-12-10 02:23:17', 'admin', 'TAMBAH', 'Line.No', 'PKL TF-FA'),
(114, '2026-12-10 02:23:52', 'admin', 'TAMBAH', 'Line.No', 'PROD AI/SMT'),
(115, '2026-12-10 02:23:59', 'admin', 'TAMBAH', 'Line.No', 'PURCHASING'),
(116, '2026-12-10 02:24:06', 'admin', 'TAMBAH', 'Line.No', 'QA AI/SMT'),
(117, '2026-12-10 02:24:14', 'admin', 'TAMBAH', 'Line.No', 'QA CB'),
(118, '2026-12-10 02:24:29', 'admin', 'TAMBAH', 'Line.No', 'QA CB LINE'),
(119, '2026-12-10 02:24:36', 'admin', 'TAMBAH', 'Line.No', 'QA CUST'),
(120, '2026-12-10 02:24:43', 'admin', 'TAMBAH', 'Line.No', 'QA HIROSE'),
(121, '2026-12-10 02:24:47', 'admin', 'TAMBAH', 'Line.No', 'SECURITY'),
(122, '2026-12-10 02:24:53', 'admin', 'TAMBAH', 'Line.No', 'TF-DC'),
(123, '2026-12-10 02:24:59', 'admin', 'TAMBAH', 'Line.No', 'TF-FA'),
(124, '2026-12-10 02:54:33', 'admin', 'LOGIN', 'users', NULL),
(125, '2026-12-10 03:13:23', 'admin', 'LOGIN', 'users', NULL),
(126, '2026-12-10 03:17:03', 'admin', 'TAMBAH', 'karyawan', 'AIBK1621 - ARDIKA JULIANTO'),
(127, '2026-12-10 03:29:57', 'admin', 'LOGIN', 'users', NULL),
(128, '2026-12-10 03:30:16', 'admin', 'LOGIN', 'users', NULL),
(129, '2026-12-10 03:31:30', 'admin', 'LOGIN', 'users', NULL),
(130, '2026-12-10 03:33:37', 'admin', 'LOGIN', 'users', NULL),
(131, '2026-12-10 03:34:09', 'admin', 'LOGIN', 'users', NULL),
(132, '2026-12-10 04:01:48', 'admin', 'LOGIN', 'users', NULL),
(133, '2026-12-10 04:02:47', 'admin', 'LOGIN', 'users', NULL),
(134, '2026-12-10 04:11:10', 'admin', 'LOGIN', 'users', NULL),
(135, '2026-12-10 04:27:12', 'admin', 'LOGIN', 'users', NULL),
(136, '2026-12-10 04:27:44', 'admin', 'TAMBAH', 'Golongan', 'GOL.B1'),
(137, '2026-12-10 04:27:53', 'admin', 'TAMBAH', 'Golongan', 'GOL.B5'),
(138, '2026-12-10 04:27:58', 'admin', 'TAMBAH', 'Golongan', 'GOL.B6'),
(139, '2026-12-10 04:28:03', 'admin', 'TAMBAH', 'Golongan', 'GOL.B8'),
(140, '2026-12-10 04:28:08', 'admin', 'TAMBAH', 'Golongan', 'GOL.B9'),
(141, '2026-12-10 04:28:13', 'admin', 'TAMBAH', 'Golongan', 'GOL.C1'),
(142, '2026-12-10 04:28:19', 'admin', 'TAMBAH', 'Golongan', 'GOL.C3'),
(143, '2026-12-10 04:28:27', 'admin', 'TAMBAH', 'Golongan', 'GOL.C34'),
(144, '2026-12-10 04:28:33', 'admin', 'TAMBAH', 'Golongan', 'GOL.C4'),
(145, '2026-12-10 06:07:26', 'admin', 'LOGIN', 'users', NULL),
(146, '2026-12-10 06:11:38', 'admin', 'LOGIN', 'users', NULL),
(147, '2026-12-10 06:11:51', 'admin', 'UBAH', 'karyawan', 'AIBK1621 - ARDIKA JULIANTO'),
(148, '2026-12-10 06:12:52', 'admin', 'UBAH', 'karyawan', 'AIBK1621 - ARDIKA JULIANTO'),
(149, '2026-12-10 06:13:33', 'admin', 'TAMBAH', 'users', 'username=user, level=Karyawan'),
(150, '2026-12-10 06:13:52', 'user', 'LOGIN', 'users', NULL),
(151, '2026-12-10 06:14:19', 'user', 'GANTI_PASSWORD', 'users', 'username=user'),
(152, '2026-12-10 06:17:45', 'admin', 'LOGIN', 'users', NULL),
(153, '2026-12-10 06:28:06', 'admin', 'LOGIN', 'users', NULL),
(154, '2026-12-10 06:28:09', 'admin', 'LOGOUT', 'users', NULL),
(155, '2026-12-10 06:28:18', NULL, 'LOGIN_GAGAL', 'users', 'username=user'),
(156, '2026-12-10 06:28:22', 'user', 'LOGIN', 'users', NULL),
(157, '2026-12-10 06:28:30', 'user', 'LOGOUT', 'users', NULL),
(158, '2026-12-10 07:06:29', 'admin', 'LOGIN', 'users', NULL),
(159, '2026-12-10 07:07:03', 'admin', 'UBAH', 'karyawan', 'AIBK1621 - ARDIKA JULIANTO'),
(160, '2026-12-10 07:20:50', 'admin', 'LOGIN', 'users', NULL),
(161, '2026-12-10 07:21:28', 'admin', 'MUTASI', 'karyawan', 'MUTASI/2026/001 (AIBK1621)'),
(162, '2026-12-10 07:31:43', 'admin', 'HAPUS', 'users', 'username=user'),
(163, '2026-12-10 07:31:58', 'admin', 'TAMBAH', 'users', 'username=dika, level=Admin'),
(164, '2026-12-10 07:32:01', 'admin', 'LOGOUT', 'users', NULL),
(165, '2026-12-10 07:32:07', 'dika', 'LOGIN', 'users', NULL),
(166, '2026-12-10 07:32:18', 'dika', 'GANTI_PASSWORD', 'users', 'username=dika'),
(167, '2026-12-10 07:32:38', 'dika', 'LOGOUT', 'users', NULL),
(168, '2026-12-10 07:32:45', 'admin', 'LOGIN', 'users', NULL),
(169, '2026-12-10 07:32:53', 'admin', 'UBAH', 'users', 'username=dika, level=Super Admin, aktif=true'),
(170, '2026-12-10 07:34:51', 'admin', 'UBAH', 'karyawan', 'AIBK1621 - ARDIKA JULIANTO'),
(171, '2026-12-10 07:43:30', NULL, 'LOGIN_GAGAL', 'users', 'username=admin'),
(172, '2026-12-10 07:43:33', 'admin', 'LOGIN', 'users', NULL),
(173, '2026-12-10 07:56:37', 'admin', 'LOGOUT', 'users', NULL),
(174, '2026-12-10 07:56:51', 'admin', 'LOGIN', 'users', NULL),
(175, '2026-12-10 07:58:06', 'admin', 'UBAH', 'karyawan', 'ADM-001 - Administrator Sistem'),
(176, '2026-12-11 12:03:52', NULL, 'LOGIN_GAGAL', 'users', 'username=dika'),
(177, '2026-12-11 12:03:57', NULL, 'LOGIN_GAGAL', 'users', 'username=dika'),
(178, '2026-12-11 12:04:03', NULL, 'LOGIN_GAGAL', 'users', 'username=user'),
(179, '2026-12-11 12:04:43', NULL, 'LOGIN_GAGAL', 'users', 'username=dika'),
(180, '2026-12-11 12:04:55', NULL, 'LOGIN_GAGAL', 'users', 'username=dika'),
(181, '2026-12-11 12:05:58', NULL, 'LOGIN_GAGAL', 'users', 'username=dika'),
(182, '2026-12-11 12:06:06', NULL, 'LOGIN_GAGAL', 'users', 'username=dika'),
(183, '2026-12-11 12:08:47', NULL, 'LOGIN_GAGAL', 'users', 'username=dika'),
(184, '2026-12-11 12:08:51', NULL, 'LOGIN_GAGAL', 'users', 'username=dika'),
(185, '2026-12-11 12:08:55', NULL, 'LOGIN_GAGAL', 'users', 'username=dika'),
(186, '2026-12-11 12:08:59', NULL, 'LOGIN_GAGAL', 'users', 'username=dika'),
(187, '2026-12-11 12:17:53', NULL, 'LOGIN_GAGAL', 'users', 'username=admin'),
(188, '2026-12-11 12:22:39', NULL, 'LOGIN_GAGAL', 'users', 'username=admin'),
(189, '2026-12-11 12:24:10', NULL, 'LOGIN_GAGAL', 'users', 'username=admin'),
(190, '2026-12-11 12:24:17', NULL, 'LOGIN_GAGAL', 'users', 'username=admin'),
(191, '2026-12-11 12:24:28', NULL, 'LOGIN_GAGAL', 'users', 'username=dika'),
(192, '2026-12-11 12:28:05', 'admin', 'LOGIN', 'users', NULL),
(193, '2026-12-11 12:28:24', 'admin', 'GANTI_PASSWORD', 'users', 'username=admin'),
(194, '2026-12-11 12:38:22', 'admin', 'LOGIN', 'users', NULL),
(195, '2026-12-11 12:39:45', 'admin', 'LOGIN', 'users', NULL),
(196, '2026-12-11 13:34:22', 'admin', 'LOGIN', 'users', NULL),
(197, '2026-12-11 13:38:16', 'admin', 'LOGOUT', 'users', NULL),
(198, '2026-12-11 13:38:23', 'admin', 'LOGIN', 'users', NULL),
(199, '2026-12-11 13:38:34', 'admin', 'LOGOUT', 'users', NULL),
(200, '2026-12-12 03:23:31', 'admin', 'LOGIN', 'users', NULL),
(201, '2026-12-12 03:32:41', 'admin', 'LOGIN', 'users', NULL),
(202, '2026-12-12 03:37:14', 'admin', 'LOGIN', 'users', NULL),
(203, '2026-12-12 03:37:20', 'admin', 'HAPUS_MUTASI', 'mutasi', 'id=1');


-- Penyesuaian AUTO_INCREMENT agar ID berikutnya melanjutkan data yang sudah diimpor.
ALTER TABLE line_no AUTO_INCREMENT = 43;
ALTER TABLE jabatan AUTO_INCREMENT = 58;
ALTER TABLE golongan AUTO_INCREMENT = 10;
ALTER TABLE jenis_cuti AUTO_INCREMENT = 5;
ALTER TABLE users AUTO_INCREMENT = 2;
ALTER TABLE audit_log AUTO_INCREMENT = 204;
ALTER TABLE departemen AUTO_INCREMENT = 3;


COMMIT;
