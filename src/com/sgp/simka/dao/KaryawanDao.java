package com.sgp.simka.dao;

import com.sgp.simka.config.Db;
import com.sgp.simka.model.Karyawan;
import com.sgp.simka.model.Opsi;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public final class KaryawanDao {
    private KaryawanDao() {}

    private static final String SELECT = "SELECT k.id_karyawan, k.nip, k.nama_karyawan, k.jenis_kelamin, k.tanggal_lahir, "
            + "k.alamat, k.no_telepon, k.email, k.tanggal_masuk, k.tipe_karyawan, k.status_kerja, k.id_line_no AS id_departemen, "
            + "k.id_jabatan, k.gaji_pokok, %s d.nama_line_no AS nama_departemen, j.nama_jabatan FROM karyawan k "
            + "LEFT JOIN line_no d ON d.id_line_no=k.id_line_no "
            + "LEFT JOIN jabatan j ON j.id_jabatan=k.id_jabatan ";

    private static Integer nullableInt(ResultSet rs, String col) throws SQLException {
        int v = rs.getInt(col);
        return rs.wasNull() ? null : v;
    }

    private static Karyawan map(ResultSet rs, boolean foto) throws SQLException {
        return new Karyawan(rs.getString("id_karyawan"), rs.getString("nip"), rs.getString("nama_karyawan"),
                rs.getString("jenis_kelamin"), rs.getObject("tanggal_lahir", LocalDate.class), rs.getString("alamat"),
                rs.getString("no_telepon"), rs.getString("email"), rs.getObject("tanggal_masuk", LocalDate.class),
                rs.getString("tipe_karyawan"), rs.getString("status_kerja"), nullableInt(rs, "id_departemen"),
                nullableInt(rs, "id_jabatan"), rs.getBigDecimal("gaji_pokok"), foto ? rs.getBytes("foto") : null,
                rs.getString("nama_departemen"), rs.getString("nama_jabatan"));
    }

    /** Daftar untuk tabel. statusKerja: null = semua. Foto tidak ikut dimuat. */
    public static List<Object[]> list(String statusKerja) {
        String where = statusKerja == null ? "" : "WHERE k.status_kerja=? ";
        String sql = "SELECT k.id_karyawan, k.id_karyawan, COALESCE(k.nip,'-'), k.nama_karyawan, COALESCE(d.nama_line_no,'-'), "
                + "COALESCE(j.nama_jabatan,'-'), k.tipe_karyawan, k.status_kerja, k.tanggal_masuk FROM karyawan k "
                + "LEFT JOIN line_no d ON d.id_line_no=k.id_line_no LEFT JOIN jabatan j ON j.id_jabatan=k.id_jabatan "
                + where + "ORDER BY k.nama_karyawan";
        return statusKerja == null ? Db.rows(sql) : Db.rows(sql, statusKerja);
    }

    public static Karyawan find(String id) {
        return Db.one(SELECT.formatted("k.foto,") + "WHERE k.id_karyawan=?", rs -> map(rs, true), id);
    }

    public static boolean exists(String id) {
        return Db.count("SELECT COUNT(*) FROM karyawan WHERE id_karyawan=?", id) > 0;
    }

    public static boolean nipDipakai(String nip, String kecualiId) {
        return Db.count("SELECT COUNT(*) FROM karyawan WHERE nip=? AND id_karyawan<>?", nip, kecualiId == null ? "" : kecualiId) > 0;
    }

    public static void insert(Karyawan k) {
        Db.update("INSERT INTO karyawan (id_karyawan, nip, nama_karyawan, jenis_kelamin, tanggal_lahir, alamat, no_telepon, "
                        + "email, tanggal_masuk, tipe_karyawan, status_kerja, id_line_no, id_jabatan, gaji_pokok, foto) "
                        + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                k.id(), k.nip(), k.nama(), k.jenisKelamin(), k.tanggalLahir(), k.alamat(), k.telepon(), k.email(),
                k.tanggalMasuk(), k.tipe(), k.statusKerja(), k.idDepartemen(), k.idJabatan(), k.gajiPokok(), k.foto());
    }

    /** Jika k.foto() null, foto lama dipertahankan. */
    public static void update(Karyawan k) {
        String set = "nip=?, nama_karyawan=?, jenis_kelamin=?, tanggal_lahir=?, alamat=?, no_telepon=?, email=?, "
                + "tanggal_masuk=?, tipe_karyawan=?, status_kerja=?, id_line_no=?, id_jabatan=?, gaji_pokok=?";
        Object[] base = {k.nip(), k.nama(), k.jenisKelamin(), k.tanggalLahir(), k.alamat(), k.telepon(), k.email(),
                k.tanggalMasuk(), k.tipe(), k.statusKerja(), k.idDepartemen(), k.idJabatan(), k.gajiPokok()};
        if (k.foto() == null) {
            Object[] p = java.util.Arrays.copyOf(base, base.length + 1);
            p[base.length] = k.id();
            Db.update("UPDATE karyawan SET " + set + " WHERE id_karyawan=?", p);
        } else {
            Object[] p = java.util.Arrays.copyOf(base, base.length + 2);
            p[base.length] = k.foto();
            p[base.length + 1] = k.id();
            Db.update("UPDATE karyawan SET " + set + ", foto=? WHERE id_karyawan=?", p);
        }
    }

    public static void hapusFoto(String id) { Db.update("UPDATE karyawan SET foto=NULL WHERE id_karyawan=?", id); }

    public static void delete(String id) { Db.update("DELETE FROM karyawan WHERE id_karyawan=?", id); }

    public static List<Opsi> opsiAktif() {
        return Db.query("SELECT id_karyawan, CONCAT(id_karyawan,' - ',nama_karyawan) FROM karyawan "
                + "WHERE status_kerja='Aktif' ORDER BY nama_karyawan", rs -> new Opsi(rs.getString(1), rs.getString(2)));
    }

    public static List<Opsi> opsiTanpaAkun() {
        return Db.query("SELECT k.id_karyawan, CONCAT(k.id_karyawan,' - ',k.nama_karyawan) FROM karyawan k "
                + "WHERE k.status_kerja='Aktif' AND NOT EXISTS (SELECT 1 FROM users u WHERE u.id_karyawan=k.id_karyawan) "
                + "ORDER BY k.nama_karyawan", rs -> new Opsi(rs.getString(1), rs.getString(2)));
    }

    public static List<String> idAktif() {
        return Db.query("SELECT id_karyawan FROM karyawan WHERE status_kerja='Aktif' ORDER BY id_karyawan", rs -> rs.getString(1));
    }
}
