package com.sgp.simka.dao;

import com.sgp.simka.config.Db;
import com.sgp.simka.model.Opsi;

import java.math.BigDecimal;
import java.util.List;

public final class JabatanDao {
    private JabatanDao() {}

    public static List<Object[]> list() {
        return Db.rows("SELECT j.id_jabatan, j.nama_jabatan, j.gaji_pokok, COALESCE(j.keterangan,''), COUNT(k.id_karyawan) "
                + "FROM jabatan j LEFT JOIN karyawan k ON k.id_jabatan=j.id_jabatan AND k.status_kerja='Aktif' "
                + "GROUP BY j.id_jabatan, j.nama_jabatan, j.gaji_pokok, j.keterangan ORDER BY j.nama_jabatan");
    }

    public static List<Opsi> opsi() {
        return Db.query("SELECT id_jabatan, nama_jabatan FROM jabatan ORDER BY nama_jabatan",
                rs -> new Opsi(rs.getInt(1), rs.getString(2)));
    }

    public static Object[] find(int id) {
        return Db.one("SELECT nama_jabatan, gaji_pokok, COALESCE(keterangan,'') FROM jabatan WHERE id_jabatan=?",
                rs -> new Object[]{rs.getString(1), rs.getBigDecimal(2), rs.getString(3)}, id);
    }

    public static BigDecimal gajiPokok(int id) {
        BigDecimal g = Db.one("SELECT gaji_pokok FROM jabatan WHERE id_jabatan=?", rs -> rs.getBigDecimal(1), id);
        return g == null ? BigDecimal.ZERO : g;
    }

    public static void insert(String nama, BigDecimal gaji, String ket) {
        Db.insert("INSERT INTO jabatan (nama_jabatan, gaji_pokok, keterangan) VALUES (?,?,?)", nama, gaji, ket);
    }

    public static void update(int id, String nama, BigDecimal gaji, String ket) {
        Db.update("UPDATE jabatan SET nama_jabatan=?, gaji_pokok=?, keterangan=? WHERE id_jabatan=?", nama, gaji, ket, id);
    }

    public static void delete(int id) { Db.update("DELETE FROM jabatan WHERE id_jabatan=?", id); }
}
