package com.sgp.simka.dao;

import com.sgp.simka.config.Db;
import com.sgp.simka.model.Opsi;

import java.util.List;

/** Akses master Line No (kolom id_line_no pada skema database). */
public final class DepartemenDao {
    private DepartemenDao() {}

    public static List<Object[]> list() {
        return Db.rows("SELECT d.id_line_no, d.nama_line_no, COALESCE(d.keterangan,''), COUNT(k.id_karyawan) "
                + "FROM line_no d LEFT JOIN karyawan k ON k.id_line_no=d.id_line_no AND k.status_kerja='Aktif' "
                + "GROUP BY d.id_line_no, d.nama_line_no, d.keterangan ORDER BY d.nama_line_no");
    }

    public static List<Opsi> opsi() {
        return Db.query("SELECT id_line_no, nama_line_no FROM line_no ORDER BY nama_line_no",
                rs -> new Opsi(rs.getInt(1), rs.getString(2)));
    }

    public static Object[] find(int id) {
        return Db.one("SELECT nama_line_no, COALESCE(keterangan,'') FROM line_no WHERE id_line_no=?",
                rs -> new Object[]{rs.getString(1), rs.getString(2)}, id);
    }

    public static void insert(String nama, String ket) {
        Db.insert("INSERT INTO line_no (nama_line_no, keterangan) VALUES (?,?)", nama, ket);
    }

    public static void update(int id, String nama, String ket) {
        Db.update("UPDATE line_no SET nama_line_no=?, keterangan=? WHERE id_line_no=?", nama, ket, id);
    }

    public static void delete(int id) { Db.update("DELETE FROM line_no WHERE id_line_no=?", id); }
}
