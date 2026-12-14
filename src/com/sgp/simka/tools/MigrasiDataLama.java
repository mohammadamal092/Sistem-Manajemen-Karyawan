package com.sgp.simka.tools;

import com.sgp.simka.config.AppConfig;
import com.sgp.simka.config.Db;
import com.sgp.simka.dao.ResignDao;
import org.mindrot.jbcrypt.BCrypt;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * Memindahkan data dari database lama ("admin") ke skema baru ("simka_sgp").
 * Pemakaian:  java -cp "out;lib/*" com.sgp.simka.tools.MigrasiDataLama [nama_db_lama]
 * Database baru harus sudah dibuat dari schema.sql dan masih kosong (tanpa karyawan/user).
 * Semua perubahan/perbaikan data dicatat di migrasi_laporan.txt.
 */
public final class MigrasiDataLama {
    private static final StringBuilder LAP = new StringBuilder();
    private static final Set<String> TIPE = Set.of("Tetap", "Bulanan Kontrak", "Harian Kontrak", "Harian Lepas", "Magang", "Prakerin", "Masa Tenggang");

    private static void catat(String s) { LAP.append(s).append('\n'); System.out.println(s); }

    public static void main(String[] args) throws Exception {
        String dbLama = args.length > 0 ? args[0] : "admin";
        String urlLama = AppConfig.dbUrl().replaceFirst("/[^/?]+\\?", "/" + dbLama + "?");
        catat("Migrasi dari '" + dbLama + "' ke database baru - " + LocalDate.now());

        try (Connection lama = DriverManager.getConnection(urlLama, AppConfig.dbUser(), AppConfig.dbPassword())) {
            Db.tx(baru -> { migrasi(lama, baru); return null; });
        }
        int n = ResignDao.terapkanJatuhTempo();
        catat("Status 'Resign' diterapkan pada " + n + " karyawan (resign disetujui & tanggalnya sudah lewat).");
        catat("\nSELESAI. Semua akun lama kini wajib mengganti password saat login pertama (password lama di-hash).");
        try { Files.writeString(Path.of("migrasi_laporan.txt"), LAP.toString()); } catch (IOException ignored) { }
    }

    private static void migrasi(Connection lama, Connection baru) throws SQLException {
        if (Db.count("SELECT COUNT(*) FROM karyawan") > 0 || Db.count("SELECT COUNT(*) FROM users") > 0)
            throw new IllegalStateException("Database baru tidak kosong. Migrasi dibatalkan.");

        // ---- Line No & jabatan (ID dipertahankan)
        Set<Integer> dep = new HashSet<>(), jab = new HashSet<>();
        Map<String, Integer> depNama = new HashMap<>(), jabNama = new HashMap<>();
        try (Statement s = lama.createStatement(); ResultSet r = s.executeQuery("SELECT id_bagian, nama_bagian, keterangan FROM bagian")) {
            while (r.next()) {
                Db.update(baru, "INSERT INTO line_no (id_line_no, nama_line_no, keterangan) VALUES (?,?,?)",
                        r.getInt(1), r.getString(2).trim(), r.getString(3));
                dep.add(r.getInt(1)); depNama.put(r.getString(2).trim().toLowerCase(), r.getInt(1));
            }
        }
        try (Statement s = lama.createStatement(); ResultSet r = s.executeQuery("SELECT id_jabatan, nama_jabatan, keterangan, gaji_pokok FROM jabatan")) {
            while (r.next()) {
                BigDecimal g = r.getBigDecimal(4);
                Db.update(baru, "INSERT INTO jabatan (id_jabatan, nama_jabatan, gaji_pokok, keterangan) VALUES (?,?,?,?)",
                        r.getInt(1), r.getString(2).trim(), g == null ? BigDecimal.ZERO : g, r.getString(3));
                jab.add(r.getInt(1)); jabNama.put(r.getString(2).trim().toLowerCase(), r.getInt(1));
            }
        }
        catat("Line No: " + dep.size() + ", Jabatan: " + jab.size());

        // ---- karyawan
        Set<String> karyawan = new HashSet<>(), nipPakai = new HashSet<>();
        try (Statement s = lama.createStatement(); ResultSet r = s.executeQuery(
                "SELECT id_karyawan, nip, nama_karyawan, jenis_kelamin, tanggal_lahir, alamat, no_telepon, email, tanggal_masuk, "
                        + "status_karyawan, id_bagian, id_jabatan, gaji_pokok, foto FROM karyawan")) {
            while (r.next()) {
                String id = r.getString(1).trim();
                Integer d = (Integer) r.getObject(11), j = (Integer) r.getObject(12);
                if (d != null && !dep.contains(d)) { catat("  [PERBAIKAN] " + id + ": Line No id " + d + " tidak ada -> dikosongkan"); d = null; }
                if (j != null && !jab.contains(j)) { catat("  [PERBAIKAN] " + id + ": jabatan id " + j + " tidak ada -> dikosongkan"); j = null; }
                String nip = r.getString(2) == null || r.getString(2).isBlank() ? null : r.getString(2).trim();
                if (nip != null && !nipPakai.add(nip)) { catat("  [PERBAIKAN] " + id + ": NIP '" + nip + "' ganda -> dikosongkan"); nip = null; }
                String tipe = r.getString(10);
                if (!TIPE.contains(tipe)) { catat("  [PERBAIKAN] " + id + ": status '" + tipe + "' tidak dikenal -> 'Bulanan Kontrak'"); tipe = "Bulanan Kontrak"; }
                String jk = "Perempuan".equalsIgnoreCase(r.getString(4)) ? "Perempuan" : "Laki-Laki";
                BigDecimal gaji = r.getBigDecimal(13);
                Db.update(baru, "INSERT INTO karyawan (id_karyawan, nip, nama_karyawan, jenis_kelamin, tanggal_lahir, alamat, no_telepon, email, "
                                + "tanggal_masuk, tipe_karyawan, id_line_no, id_jabatan, gaji_pokok, foto) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                        id, nip, r.getString(3).trim(), jk, r.getObject(5, LocalDate.class), r.getString(6), r.getString(7),
                        r.getString(8), r.getObject(9, LocalDate.class), tipe, d, j, gaji == null ? BigDecimal.ZERO : gaji, r.getBytes(14));
                karyawan.add(id);
            }
        }
        catat("Karyawan: " + karyawan.size());

        // ---- users (password di-hash)
        int nu = 0;
        try (Statement s = lama.createStatement(); ResultSet r = s.executeQuery("SELECT id_karyawan, Username, Password, Level_Akses FROM users")) {
            while (r.next()) {
                String idk = r.getString(1).trim();
                if (!karyawan.contains(idk)) { catat("  [DILEWATI] akun '" + r.getString(2) + "': karyawan " + idk + " tidak ada"); continue; }
                String lvl = r.getString(4) == null ? "Karyawan" : r.getString(4);
                if (!List.of("Super Admin", "Admin", "Karyawan").contains(lvl)) lvl = "Karyawan";
                try {
                    Db.update(baru, "INSERT INTO users (id_karyawan, username, password_hash, level_akses, wajib_ganti_password) VALUES (?,?,?,?,1)",
                            idk, r.getString(2).trim(), BCrypt.hashpw(r.getString(3), BCrypt.gensalt(10)), lvl);
                    nu++;
                } catch (SQLIntegrityConstraintViolationException e) {
                    catat("  [DILEWATI] akun '" + r.getString(2) + "' duplikat (username atau karyawan sudah punya akun)");
                }
            }
        }
        catat("Akun user: " + nu);

        // ---- jenis cuti & cuti
        Map<String, Integer> jenisId = new HashMap<>();
        Db.query(baru, "SELECT id_jenis_cuti, nama_jenis_cuti FROM jenis_cuti", rs -> jenisId.put(rs.getString(2).toLowerCase(), rs.getInt(1)));
        Map<String, Integer> maxNo = new HashMap<>();
        int nc = 0;
        try (Statement s = lama.createStatement(); ResultSet r = s.executeQuery(
                "SELECT nomor_cuti, id_karyawan, jenis_cuti, tanggal_pengajuan, tanggal_mulai, tanggal_selesai, jumlah_hari, alasan, "
                        + "status_cuti, keterangan_approval FROM cuti ORDER BY id_cuti")) {
            while (r.next()) {
                String idk = r.getString(2).trim();
                LocalDate mulai = r.getObject(5, LocalDate.class), selesai = r.getObject(6, LocalDate.class);
                if (!karyawan.contains(idk) || mulai == null || selesai == null || selesai.isBefore(mulai)) {
                    catat("  [DILEWATI] cuti " + r.getString(1) + ": karyawan/tanggal tidak valid"); continue;
                }
                String jn = r.getString(3) == null ? "Cuti Penting" : r.getString(3).trim();
                Integer jid = jenisId.get(jn.toLowerCase());
                if (jid == null) {
                    jid = (int) Db.insert(baru, "INSERT INTO jenis_cuti (nama_jenis_cuti) VALUES (?)", jn);
                    jenisId.put(jn.toLowerCase(), jid);
                    catat("  [DITAMBAH] jenis cuti baru: " + jn);
                }
                int hari = (int) ChronoUnit.DAYS.between(mulai, selesai) + 1;
                if (hari != r.getInt(7)) catat("  [PERBAIKAN] cuti " + r.getString(1) + ": jumlah hari " + r.getInt(7) + " -> " + hari);
                String st = List.of("Menunggu", "Disetujui", "Ditolak").contains(r.getString(9)) ? r.getString(9) : "Menunggu";
                LocalDate peng = r.getObject(4, LocalDate.class);
                Db.update(baru, "INSERT INTO cuti (nomor_cuti, id_karyawan, id_jenis_cuti, tanggal_pengajuan, tanggal_mulai, tanggal_selesai, "
                        + "jumlah_hari, alasan, status_cuti, keterangan_approval) VALUES (?,?,?,?,?,?,?,?,?,?)",
                        r.getString(1), idk, jid, peng == null ? mulai : peng, mulai, selesai, hari, r.getString(8) == null ? "-" : r.getString(8),
                        st, r.getString(10));
                catatNomor(maxNo, r.getString(1)); nc++;
            }
        }
        catat("Cuti: " + nc);

        // ---- mutasi (tabel lama 'mutasi'; history_mutasi/histori_mutasi hanya salinan)
        int nm = 0;
        try (Statement s = lama.createStatement(); ResultSet r = s.executeQuery(
                "SELECT nomor_mutasi, id_karyawan, jabatan_lama, departemen_tujuan, jabatan_baru, lokasi_baru, alasan, tanggal_mutasi FROM mutasi ORDER BY id_mutasi")) {
            while (r.next()) {
                String idk = r.getString(2).trim();
                if (!karyawan.contains(idk) || r.getObject(8, LocalDate.class) == null) { catat("  [DILEWATI] mutasi " + r.getString(1)); continue; }
                Integer jl = jabNama.get(str(r.getString(3)).toLowerCase());
                Integer db = depNama.get(str(r.getString(4)).toLowerCase());
                Integer jb = jabNama.get(str(r.getString(5)).toLowerCase());
                String legacy = null;
                if ((jl == null && !str(r.getString(3)).isEmpty()) || (db == null && !str(r.getString(4)).isEmpty())
                        || (jb == null && !str(r.getString(5)).isEmpty()))
                    legacy = "Data lama - jabatan lama: " + str(r.getString(3)) + "; Line No tujuan: " + str(r.getString(4))
                            + "; jabatan baru: " + str(r.getString(5));
                Db.update(baru, "INSERT INTO mutasi (nomor_mutasi, id_karyawan, tanggal_mutasi, id_jabatan_lama, id_line_no_baru, id_jabatan_baru, "
                        + "lokasi_baru, alasan, keterangan_legacy) VALUES (?,?,?,?,?,?,?,?,?)", r.getString(1), idk,
                        r.getObject(8, LocalDate.class), jl, db, jb, r.getString(6), r.getString(7) == null ? "-" : r.getString(7), legacy);
                catatNomor(maxNo, r.getString(1)); nm++;
            }
        }
        catat("Mutasi: " + nm + " (teks yang tak cocok dengan master disimpan di kolom keterangan_legacy)");

        // ---- resign
        int nr = 0;
        try (Statement s = lama.createStatement(); ResultSet r = s.executeQuery(
                "SELECT nomor_pengajuan, id_karyawan, tanggal_pengajuan, tanggal_resign, alasan, lampiran, nama_file_lampiran, status_resign, "
                        + "keterangan_approval, approved_by FROM resign ORDER BY id_resign")) {
            while (r.next()) {
                String idk = r.getString(2).trim();
                LocalDate p = r.getObject(3, LocalDate.class), t = r.getObject(4, LocalDate.class);
                if (!karyawan.contains(idk) || p == null || t == null) { catat("  [DILEWATI] resign " + r.getString(1)); continue; }
                if (t.isBefore(p)) { catat("  [PERBAIKAN] resign " + r.getString(1) + ": tanggal resign < tanggal pengajuan -> disamakan"); t = p; }
                String st = List.of("Menunggu", "Disetujui", "Ditolak").contains(r.getString(8)) ? r.getString(8) : "Menunggu";
                Db.update(baru, "INSERT INTO resign (nomor_pengajuan, id_karyawan, tanggal_pengajuan, tanggal_resign, alasan, lampiran, nama_file_lampiran, "
                        + "status_resign, keterangan_approval, disetujui_oleh) VALUES (?,?,?,?,?,?,?,?,?,?)", r.getString(1), idk, p, t,
                        r.getString(5) == null ? "-" : r.getString(5), r.getBytes(6), r.getString(7), st, r.getString(9), r.getString(10));
                catatNomor(maxNo, r.getString(1)); nr++;
            }
        }
        catat("Resign: " + nr);

        // ---- penggajian: hitung ulang gaji_bersih, perbaiki periode, buang duplikat
        Map<String, Object[]> gaji = new LinkedHashMap<>();
        BigDecimal perAlpha = new BigDecimal("50000");
        try (Statement s = lama.createStatement(); ResultSet r = s.executeQuery(
                "SELECT id_penggajian, id_karyawan, periode_bulan, periode_tahun, tanggal_proses, jumlah_hadir, jumlah_izin, jumlah_sakit, jumlah_alpha, "
                        + "gaji_pokok, total_tunjangan, total_bonus, total_potongan, gaji_bersih, status_bayar, tanggal_bayar FROM penggajian ORDER BY id_penggajian")) {
            while (r.next()) {
                String idk = r.getString(2).trim();
                LocalDate proses = r.getObject(5, LocalDate.class);
                if (!karyawan.contains(idk) || proses == null) { catat("  [DILEWATI] gaji id " + r.getInt(1)); continue; }
                int bln = r.getInt(3), thn = r.getInt(4);
                if (bln < 1 || bln > 12) { bln = proses.getMonthValue(); catat("  [PERBAIKAN] gaji id " + r.getInt(1) + ": periode bulan 0 -> " + bln + " (dari tanggal proses)"); }
                if (thn < 2000) thn = proses.getYear();
                BigDecimal pokok = nz(r.getBigDecimal(10)), tunj = nz(r.getBigDecimal(11)), bonus = nz(r.getBigDecimal(12)), pot = nz(r.getBigDecimal(13));
                int alpha = r.getInt(9);
                BigDecimal potAlpha = perAlpha.multiply(BigDecimal.valueOf(alpha));
                BigDecimal bersih = pokok.add(tunj).add(bonus).subtract(pot).subtract(potAlpha);
                if (bersih.compareTo(nz(r.getBigDecimal(14))) != 0)
                    catat("  [PERBAIKAN] gaji id " + r.getInt(1) + " (" + idk + " " + bln + "/" + thn + "): gaji bersih " + nz(r.getBigDecimal(14)).toPlainString() + " -> " + bersih.toPlainString());
                if (bersih.signum() < 0) { catat("  [PERBAIKAN] gaji id " + r.getInt(1) + ": gaji bersih negatif -> 0"); bersih = BigDecimal.ZERO; }
                String stb = String.valueOf(r.getString(15)).toLowerCase();
                String status = List.of("draft", "final", "dibayar").contains(stb) ? stb : "draft";
                String key = idk + "|" + bln + "|" + thn;
                if (gaji.containsKey(key)) catat("  [DUPLIKAT] gaji " + idk + " periode " + bln + "/" + thn + ": data lama id " + gaji.get(key)[0] + " diganti data terbaru id " + r.getInt(1));
                gaji.put(key, new Object[]{r.getInt(1), idk, bln, thn, proses, r.getInt(6), r.getInt(7), r.getInt(8), alpha, pokok, tunj, bonus, potAlpha, pot, bersih, status, r.getObject(16, LocalDate.class)});
            }
        }
        for (Object[] g : gaji.values()) {
            Object[] p = Arrays.copyOfRange(g, 1, g.length);
            Db.update(baru, "INSERT INTO penggajian (id_karyawan, periode_bulan, periode_tahun, tanggal_proses, jumlah_hadir, jumlah_izin, jumlah_sakit, "
                    + "jumlah_alpha, gaji_pokok, total_tunjangan, total_bonus, potongan_alpha, total_potongan, gaji_bersih, status_bayar, tanggal_bayar) "
                    + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)", p);
        }
        catat("Penggajian: " + gaji.size());

        // ---- penomoran: lanjutkan dari nomor tertinggi yang sudah ada
        for (var e : maxNo.entrySet()) {
            String[] k = e.getKey().split("\\|");
            Db.update(baru, "INSERT INTO penomoran (jenis, tahun, terakhir) VALUES (?,?,?) ON DUPLICATE KEY UPDATE terakhir=GREATEST(terakhir, VALUES(terakhir))",
                    k[0], Integer.parseInt(k[1]), e.getValue());
        }
    }

    private static String str(String s) { return s == null ? "" : s.trim(); }
    private static BigDecimal nz(BigDecimal b) { return b == null ? BigDecimal.ZERO : b; }

    private static void catatNomor(Map<String, Integer> max, String nomor) {
        String[] p = nomor == null ? new String[0] : nomor.split("/");
        if (p.length != 3) return;
        try { max.merge(p[0] + "|" + Integer.parseInt(p[1]), Integer.parseInt(p[2]), Math::max); } catch (NumberFormatException ignored) { }
    }
}
