package com.sgp.simka.dao;

import com.sgp.simka.config.Db;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public final class MutasiDao {
    private MutasiDao() {}

    public static List<Object[]> list() {
        return Db.rows("SELECT m.id_mutasi, m.nomor_mutasi, k.nama_karyawan, m.tanggal_mutasi, "
                + "CONCAT(COALESCE(dl.nama_line_no,'-'),' / ',COALESCE(jl.nama_jabatan,'-')), "
                + "CONCAT(COALESCE(db.nama_line_no,'-'),' / ',COALESCE(jb.nama_jabatan,'-')), "
                + "COALESCE(m.lokasi_baru,'-'), m.alasan FROM mutasi m "
                + "JOIN karyawan k ON k.id_karyawan=m.id_karyawan "
                + "LEFT JOIN line_no dl ON dl.id_line_no=m.id_line_no_lama LEFT JOIN jabatan jl ON jl.id_jabatan=m.id_jabatan_lama "
                + "LEFT JOIN line_no db ON db.id_line_no=m.id_line_no_baru LEFT JOIN jabatan jb ON jb.id_jabatan=m.id_jabatan_baru "
                + "ORDER BY m.tanggal_mutasi DESC, m.id_mutasi DESC");
    }

    /** {idLineNo, idJabatan} saat ini; baris dikunci selama transaksi. */
    public static Integer[] posisiSaatIni(Connection c, String idKaryawan) throws SQLException {
        return Db.one(c, "SELECT id_line_no, id_jabatan FROM karyawan WHERE id_karyawan=? FOR UPDATE", rs -> {
            Integer d = rs.getInt(1); if (rs.wasNull()) d = null;
            Integer j = rs.getInt(2); if (rs.wasNull()) j = null;
            return new Integer[]{d, j};
        }, idKaryawan);
    }

    public static void insert(Connection c, String nomor, String idKaryawan, LocalDate tanggal, Integer lineLama, Integer jabLama,
                              Integer lineBaru, Integer jabBaru, String lokasi, String alasan, String oleh) throws SQLException {
        Db.update(c, "INSERT INTO mutasi (nomor_mutasi, id_karyawan, tanggal_mutasi, id_line_no_lama, id_jabatan_lama, "
                + "id_line_no_baru, id_jabatan_baru, lokasi_baru, alasan, dibuat_oleh) VALUES (?,?,?,?,?,?,?,?,?,?)",
                nomor, idKaryawan, tanggal, lineLama, jabLama, lineBaru, jabBaru, lokasi, alasan, oleh);
    }

    public static void terapkanKeKaryawan(Connection c, String idKaryawan, Integer lineNo, Integer jab) throws SQLException {
        Db.update(c, "UPDATE karyawan SET id_line_no=?, id_jabatan=? WHERE id_karyawan=?", lineNo, jab, idKaryawan);
    }
}
