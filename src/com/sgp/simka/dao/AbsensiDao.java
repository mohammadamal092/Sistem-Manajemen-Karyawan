package com.sgp.simka.dao;

import com.sgp.simka.config.Db;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public final class AbsensiDao {
    private AbsensiDao() {}

    /** Semua karyawan aktif pada tanggal tertentu, termasuk yang belum diinput. */
    public static List<Object[]> harian(LocalDate tanggal) {
        return Db.rows("SELECT k.id_karyawan, k.id_karyawan, k.nama_karyawan, a.jam_masuk, a.jam_pulang, "
                + "COALESCE(a.status_absensi,'belum diinput'), COALESCE(a.terlambat_menit,0), COALESCE(a.keterangan,'') "
                + "FROM karyawan k LEFT JOIN absensi a ON a.id_karyawan=k.id_karyawan AND a.tanggal=? "
                + "WHERE k.status_kerja='Aktif' ORDER BY k.nama_karyawan", tanggal);
    }

    public static Object[] find(String idKaryawan, LocalDate tanggal) {
        return Db.one("SELECT jam_masuk, jam_pulang, status_absensi, keterangan FROM absensi WHERE id_karyawan=? AND tanggal=?",
                rs -> new Object[]{rs.getObject(1, LocalTime.class), rs.getObject(2, LocalTime.class), rs.getString(3), rs.getString(4)},
                idKaryawan, tanggal);
    }

    public static void simpan(String idKaryawan, LocalDate tanggal, LocalTime masuk, LocalTime pulang, String status,
                              int terlambatMenit, String keterangan) {
        Db.update("INSERT INTO absensi (id_karyawan, tanggal, jam_masuk, jam_pulang, status_absensi, terlambat_menit, keterangan) "
                + "VALUES (?,?,?,?,?,?,?) ON DUPLICATE KEY UPDATE jam_masuk=VALUES(jam_masuk), jam_pulang=VALUES(jam_pulang), "
                + "status_absensi=VALUES(status_absensi), terlambat_menit=VALUES(terlambat_menit), keterangan=VALUES(keterangan)",
                idKaryawan, tanggal, masuk, pulang, status, terlambatMenit, keterangan);
    }

    public static void hapus(String idKaryawan, LocalDate tanggal) {
        Db.update("DELETE FROM absensi WHERE id_karyawan=? AND tanggal=?", idKaryawan, tanggal);
    }
}
