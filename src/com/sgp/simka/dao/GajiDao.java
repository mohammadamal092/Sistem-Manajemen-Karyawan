package com.sgp.simka.dao;

import com.sgp.simka.config.Db;
import com.sgp.simka.model.Gaji;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public final class GajiDao {
    private GajiDao() {}

    private static final String SELECT = "SELECT g.id_penggajian, g.id_karyawan, k.nama_karyawan, COALESCE(j.nama_jabatan,'-'), "
            + "COALESCE(d.nama_line_no,'-'), g.periode_bulan, g.periode_tahun, g.tanggal_proses, g.tanggal_bayar, g.jumlah_hadir, "
            + "g.jumlah_izin, g.jumlah_sakit, g.jumlah_alpha, g.gaji_pokok, g.total_tunjangan, g.total_bonus, g.potongan_alpha, "
            + "g.total_potongan, g.gaji_bersih, g.status_bayar FROM penggajian g JOIN karyawan k ON k.id_karyawan=g.id_karyawan "
            + "LEFT JOIN jabatan j ON j.id_jabatan=k.id_jabatan LEFT JOIN line_no d ON d.id_line_no=k.id_line_no ";

    private static Gaji map(ResultSet rs) throws SQLException {
        Gaji g = new Gaji();
        g.id = rs.getLong(1); g.idKaryawan = rs.getString(2); g.namaKaryawan = rs.getString(3);
        g.jabatan = rs.getString(4); g.departemen = rs.getString(5); g.bulan = rs.getInt(6); g.tahun = rs.getInt(7);
        g.tanggalProses = rs.getObject(8, LocalDate.class); g.tanggalBayar = rs.getObject(9, LocalDate.class);
        g.hadir = rs.getInt(10); g.izin = rs.getInt(11); g.sakit = rs.getInt(12); g.alpha = rs.getInt(13);
        g.gajiPokok = rs.getBigDecimal(14); g.tunjangan = rs.getBigDecimal(15); g.bonus = rs.getBigDecimal(16);
        g.potonganAlpha = rs.getBigDecimal(17); g.potonganLain = rs.getBigDecimal(18); g.gajiBersih = rs.getBigDecimal(19);
        g.status = rs.getString(20);
        return g;
    }

    /** idKaryawan null = semua; bulan/tahun 0 = semua; hanyaTerbit = sembunyikan draft. */
    public static List<Object[]> list(String idKaryawan, int bulan, int tahun, boolean hanyaTerbit) {
        StringBuilder w = new StringBuilder("WHERE 1=1 ");
        List<Object> p = new ArrayList<>();
        if (idKaryawan != null) { w.append("AND g.id_karyawan=? "); p.add(idKaryawan); }
        if (bulan > 0) { w.append("AND g.periode_bulan=? "); p.add(bulan); }
        if (tahun > 0) { w.append("AND g.periode_tahun=? "); p.add(tahun); }
        if (hanyaTerbit) w.append("AND g.status_bayar IN ('final','dibayar') ");
        return Db.rows("SELECT g.id_penggajian, k.nama_karyawan, CONCAT(ELT(g.periode_bulan,'Jan','Feb','Mar','Apr','Mei','Jun','Jul','Agu','Sep','Okt','Nov','Des'),' ',g.periode_tahun), "
                + "g.gaji_pokok, g.total_tunjangan+g.total_bonus, g.potongan_alpha+g.total_potongan, g.gaji_bersih, g.status_bayar "
                + "FROM penggajian g JOIN karyawan k ON k.id_karyawan=g.id_karyawan " + w
                + "ORDER BY g.periode_tahun DESC, g.periode_bulan DESC, k.nama_karyawan", p.toArray());
    }

    public static Gaji find(long id) { return Db.one(SELECT + "WHERE g.id_penggajian=?", GajiDao::map, id); }

    public static Gaji find(String idKaryawan, int bulan, int tahun) {
        return Db.one(SELECT + "WHERE g.id_karyawan=? AND g.periode_bulan=? AND g.periode_tahun=?", GajiDao::map, idKaryawan, bulan, tahun);
    }

    /** {hadir, izin, sakit, alpha} dari tabel absensi pada periode. */
    public static int[] rekapAbsensi(String idKaryawan, int bulan, int tahun) {
        int[] r = new int[4];
        Db.query("SELECT status_absensi, COUNT(*) FROM absensi WHERE id_karyawan=? AND MONTH(tanggal)=? AND YEAR(tanggal)=? "
                + "GROUP BY status_absensi", rs -> {
            switch (rs.getString(1)) {
                case "hadir" -> r[0] = rs.getInt(2);
                case "izin" -> r[1] = rs.getInt(2);
                case "sakit" -> r[2] = rs.getInt(2);
                case "alpha" -> r[3] = rs.getInt(2);
                default -> { }
            }
            return null;
        }, idKaryawan, bulan, tahun);
        return r;
    }

    public static long insert(Gaji g) {
        return Db.insert("INSERT INTO penggajian (id_karyawan, periode_bulan, periode_tahun, tanggal_proses, jumlah_hadir, jumlah_izin, "
                        + "jumlah_sakit, jumlah_alpha, gaji_pokok, total_tunjangan, total_bonus, potongan_alpha, total_potongan, gaji_bersih) "
                        + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                g.idKaryawan, g.bulan, g.tahun, g.tanggalProses, g.hadir, g.izin, g.sakit, g.alpha, g.gajiPokok, g.tunjangan,
                g.bonus, g.potonganAlpha, g.potonganLain, g.gajiBersih);
    }

    public static int updateDraft(Gaji g) {
        return Db.update("UPDATE penggajian SET tanggal_proses=?, jumlah_hadir=?, jumlah_izin=?, jumlah_sakit=?, jumlah_alpha=?, gaji_pokok=?, "
                        + "total_tunjangan=?, total_bonus=?, potongan_alpha=?, total_potongan=?, gaji_bersih=? "
                        + "WHERE id_penggajian=? AND status_bayar='draft'",
                g.tanggalProses, g.hadir, g.izin, g.sakit, g.alpha, g.gajiPokok, g.tunjangan, g.bonus, g.potonganAlpha,
                g.potonganLain, g.gajiBersih, g.id);
    }

    public static int setStatus(long id, String dari, String ke, LocalDate tanggalBayar) {
        return Db.update("UPDATE penggajian SET status_bayar=?, tanggal_bayar=? WHERE id_penggajian=? AND status_bayar=?",
                ke, tanggalBayar, id, dari);
    }

    public static int deleteDraft(long id) {
        return Db.update("DELETE FROM penggajian WHERE id_penggajian=? AND status_bayar='draft'", id);
    }

    public static List<String> karyawanTanpaGaji(int bulan, int tahun) {
        return Db.query("SELECT k.id_karyawan FROM karyawan k WHERE k.status_kerja='Aktif' AND NOT EXISTS "
                + "(SELECT 1 FROM penggajian g WHERE g.id_karyawan=k.id_karyawan AND g.periode_bulan=? AND g.periode_tahun=?) "
                + "ORDER BY k.id_karyawan", rs -> rs.getString(1), bulan, tahun);
    }
}
