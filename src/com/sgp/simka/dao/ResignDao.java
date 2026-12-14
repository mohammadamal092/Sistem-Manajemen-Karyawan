package com.sgp.simka.dao;

import com.sgp.simka.config.Db;
import com.sgp.simka.model.Resign;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public final class ResignDao {
    private ResignDao() {}

    private static final String SELECT = "SELECT r.id_resign, r.nomor_pengajuan, r.id_karyawan, k.nama_karyawan, r.tanggal_pengajuan, "
            + "r.tanggal_resign, r.alasan, r.nama_file_lampiran, r.status_resign, r.keterangan_approval, r.disetujui_oleh, "
            + "r.tanggal_keputusan FROM resign r JOIN karyawan k ON k.id_karyawan=r.id_karyawan ";

    private static Resign map(ResultSet rs) throws SQLException {
        return new Resign(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getObject(5, LocalDate.class),
                rs.getObject(6, LocalDate.class), rs.getString(7), rs.getString(8), rs.getString(9), rs.getString(10),
                rs.getString(11), rs.getObject(12, LocalDateTime.class));
    }

    public static List<Object[]> list(String idKaryawan, String status) {
        StringBuilder w = new StringBuilder("WHERE 1=1 ");
        List<Object> p = new ArrayList<>();
        if (idKaryawan != null) { w.append("AND r.id_karyawan=? "); p.add(idKaryawan); }
        if (status != null) { w.append("AND r.status_resign=? "); p.add(status); }
        return Db.rows("SELECT r.id_resign, r.nomor_pengajuan, k.nama_karyawan, r.tanggal_pengajuan, r.tanggal_resign, "
                + "r.status_resign, IF(r.nama_file_lampiran IS NULL,'-','Ada'), COALESCE(r.disetujui_oleh,'-') "
                + "FROM resign r JOIN karyawan k ON k.id_karyawan=r.id_karyawan " + w + "ORDER BY r.id_resign DESC", p.toArray());
    }

    public static Resign find(int id) { return Db.one(SELECT + "WHERE r.id_resign=?", ResignDao::map, id); }

    public static Resign find(Connection c, int id) throws SQLException {
        return Db.one(c, SELECT + "WHERE r.id_resign=? FOR UPDATE", ResignDao::map, id);
    }

    public static byte[] lampiran(int id) {
        return Db.one("SELECT lampiran FROM resign WHERE id_resign=?", rs -> rs.getBytes(1), id);
    }

    public static boolean adaMenunggu(Connection c, String idKaryawan) throws SQLException {
        Long n = Db.one(c, "SELECT COUNT(*) FROM resign WHERE id_karyawan=? AND status_resign='Menunggu'", rs -> rs.getLong(1), idKaryawan);
        return n != null && n > 0;
    }

    public static void insert(Connection c, String nomor, String idKaryawan, LocalDate tglResign, String alasan,
                              byte[] lampiran, String namaFile) throws SQLException {
        Db.update(c, "INSERT INTO resign (nomor_pengajuan, id_karyawan, tanggal_pengajuan, tanggal_resign, alasan, lampiran, "
                + "nama_file_lampiran) VALUES (?,?,CURDATE(),?,?,?,?)", nomor, idKaryawan, tglResign, alasan, lampiran, namaFile);
    }

    public static void putuskan(Connection c, int id, String status, String ket, String oleh) throws SQLException {
        Db.update(c, "UPDATE resign SET status_resign=?, keterangan_approval=?, disetujui_oleh=?, tanggal_keputusan=NOW() WHERE id_resign=?",
                status, ket, oleh, id);
    }

    /** Karyawan dengan resign disetujui yang tanggalnya sudah tiba -> status kerja 'Resign'. */
    public static int terapkanJatuhTempo() {
        return Db.update("UPDATE karyawan k JOIN resign r ON r.id_karyawan=k.id_karyawan "
                + "SET k.status_kerja='Resign' WHERE r.status_resign='Disetujui' AND r.tanggal_resign<=CURDATE() "
                + "AND k.status_kerja='Aktif'");
    }

    public static void delete(int id) { Db.update("DELETE FROM resign WHERE id_resign=?", id); }
}
