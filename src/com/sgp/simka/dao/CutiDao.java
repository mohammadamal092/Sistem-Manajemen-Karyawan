package com.sgp.simka.dao;

import com.sgp.simka.config.Db;
import com.sgp.simka.model.Cuti;
import com.sgp.simka.model.Opsi;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public final class CutiDao {
    private CutiDao() {}

    private static final String SELECT = "SELECT c.id_cuti, c.nomor_cuti, c.id_karyawan, k.nama_karyawan, c.id_jenis_cuti, "
            + "jc.nama_jenis_cuti, c.tanggal_pengajuan, c.tanggal_mulai, c.tanggal_selesai, c.jumlah_hari, c.alasan, "
            + "c.status_cuti, c.keterangan_approval, c.disetujui_oleh, c.tanggal_keputusan FROM cuti c "
            + "JOIN karyawan k ON k.id_karyawan=c.id_karyawan JOIN jenis_cuti jc ON jc.id_jenis_cuti=c.id_jenis_cuti ";

    private static Cuti map(ResultSet rs) throws SQLException {
        return new Cuti(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getInt(5), rs.getString(6),
                rs.getObject(7, LocalDate.class), rs.getObject(8, LocalDate.class), rs.getObject(9, LocalDate.class),
                rs.getInt(10), rs.getString(11), rs.getString(12), rs.getString(13), rs.getString(14),
                rs.getObject(15, LocalDateTime.class));
    }

    /** idKaryawan null = semua; status null = semua. */
    public static List<Object[]> list(String idKaryawan, String status) {
        StringBuilder w = new StringBuilder("WHERE 1=1 ");
        List<Object> p = new ArrayList<>();
        if (idKaryawan != null) { w.append("AND c.id_karyawan=? "); p.add(idKaryawan); }
        if (status != null) { w.append("AND c.status_cuti=? "); p.add(status); }
        return Db.rows("SELECT c.id_cuti, c.nomor_cuti, k.nama_karyawan, jc.nama_jenis_cuti, c.tanggal_mulai, c.tanggal_selesai, "
                + "c.jumlah_hari, c.status_cuti, c.tanggal_pengajuan FROM cuti c JOIN karyawan k ON k.id_karyawan=c.id_karyawan "
                + "JOIN jenis_cuti jc ON jc.id_jenis_cuti=c.id_jenis_cuti " + w + "ORDER BY c.id_cuti DESC", p.toArray());
    }

    public static Cuti find(int id) { return Db.one(SELECT + "WHERE c.id_cuti=?", CutiDao::map, id); }

    public static Cuti find(Connection c, int id) throws SQLException {
        return Db.one(c, SELECT + "WHERE c.id_cuti=? FOR UPDATE", CutiDao::map, id);
    }

    public static List<Opsi> jenisOpsi() {
        return Db.query("SELECT id_jenis_cuti, nama_jenis_cuti FROM jenis_cuti ORDER BY id_jenis_cuti",
                rs -> new Opsi(rs.getInt(1), rs.getString(2)));
    }

    /** {nama, jatah (Integer, boleh null)} */
    public static Object[] jenis(Connection c, int id) throws SQLException {
        return Db.one(c, "SELECT nama_jenis_cuti, jatah_hari_per_tahun FROM jenis_cuti WHERE id_jenis_cuti=?", rs -> {
            int j = rs.getInt(2);
            Integer jatah = rs.wasNull() ? null : j;   // wasNull() harus tepat setelah getInt
            return new Object[]{rs.getString(1), jatah};
        }, id);
    }

    public static int hariTerpakai(Connection c, String idKaryawan, int idJenis, int tahun) throws SQLException {
        Integer v = Db.one(c, "SELECT COALESCE(SUM(jumlah_hari),0) FROM cuti WHERE id_karyawan=? AND id_jenis_cuti=? "
                + "AND YEAR(tanggal_mulai)=? AND status_cuti IN ('Menunggu','Disetujui')", rs -> rs.getInt(1), idKaryawan, idJenis, tahun);
        return v == null ? 0 : v;
    }

    public static boolean bentrok(Connection c, String idKaryawan, LocalDate mulai, LocalDate selesai) throws SQLException {
        Long n = Db.one(c, "SELECT COUNT(*) FROM cuti WHERE id_karyawan=? AND status_cuti IN ('Menunggu','Disetujui') "
                + "AND tanggal_mulai<=? AND tanggal_selesai>=?", rs -> rs.getLong(1), idKaryawan, selesai, mulai);
        return n != null && n > 0;
    }

    public static void insert(Connection c, String nomor, String idKaryawan, int idJenis, LocalDate mulai, LocalDate selesai,
                              int hari, String alasan) throws SQLException {
        Db.update(c, "INSERT INTO cuti (nomor_cuti, id_karyawan, id_jenis_cuti, tanggal_pengajuan, tanggal_mulai, "
                + "tanggal_selesai, jumlah_hari, alasan) VALUES (?,?,?,CURDATE(),?,?,?,?)",
                nomor, idKaryawan, idJenis, mulai, selesai, hari, alasan);
    }

    public static void putuskan(Connection c, int id, String status, String ket, String oleh) throws SQLException {
        Db.update(c, "UPDATE cuti SET status_cuti=?, keterangan_approval=?, disetujui_oleh=?, tanggal_keputusan=NOW() WHERE id_cuti=?",
                status, ket, oleh, id);
    }

    public static void delete(int id) { Db.update("DELETE FROM cuti WHERE id_cuti=?", id); }

    /** Ringkasan saldo: {jenis, jatah|null, terpakai} untuk seorang karyawan pada tahun berjalan. */
    public static List<Object[]> saldo(String idKaryawan, int tahun) {
        return Db.rows("SELECT jc.nama_jenis_cuti, jc.jatah_hari_per_tahun, COALESCE(SUM(c.jumlah_hari),0) FROM jenis_cuti jc "
                + "LEFT JOIN cuti c ON c.id_jenis_cuti=jc.id_jenis_cuti AND c.id_karyawan=? AND YEAR(c.tanggal_mulai)=? "
                + "AND c.status_cuti IN ('Menunggu','Disetujui') GROUP BY jc.id_jenis_cuti, jc.nama_jenis_cuti, jc.jatah_hari_per_tahun "
                + "ORDER BY jc.id_jenis_cuti", idKaryawan, tahun);
    }
}
