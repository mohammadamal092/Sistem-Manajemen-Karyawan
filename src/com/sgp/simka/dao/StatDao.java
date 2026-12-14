package com.sgp.simka.dao;

import com.sgp.simka.config.Db;

import java.util.List;

/** Angka ringkasan untuk dashboard. */
public final class StatDao {
    private StatDao() {}

    public static long karyawanAktif() { return Db.count("SELECT COUNT(*) FROM karyawan WHERE status_kerja='Aktif'"); }
    public static long karyawanBaru30Hari() {
        return Db.count("SELECT COUNT(*) FROM karyawan WHERE status_kerja='Aktif' AND tanggal_masuk>=DATE_SUB(CURDATE(), INTERVAL 30 DAY)");
    }
    public static long cutiMenunggu() { return Db.count("SELECT COUNT(*) FROM cuti WHERE status_cuti='Menunggu'"); }
    public static long resignMenunggu() { return Db.count("SELECT COUNT(*) FROM resign WHERE status_resign='Menunggu'"); }
    public static long sedangCutiHariIni() {
        return Db.count("SELECT COUNT(DISTINCT id_karyawan) FROM cuti WHERE status_cuti='Disetujui' AND CURDATE() BETWEEN tanggal_mulai AND tanggal_selesai");
    }
    public static long gajiDraft() { return Db.count("SELECT COUNT(*) FROM penggajian WHERE status_bayar='draft'"); }

    public static List<Object[]> perDepartemen() {
        return Db.rows("SELECT COALESCE(d.nama_line_no,'Tanpa Line No'), COUNT(*) FROM karyawan k "
                + "LEFT JOIN line_no d ON d.id_line_no=k.id_line_no WHERE k.status_kerja='Aktif' "
                + "GROUP BY d.nama_line_no ORDER BY COUNT(*) DESC, 1");
    }

    public static List<Object[]> perTipe() {
        return Db.rows("SELECT tipe_karyawan, COUNT(*) FROM karyawan WHERE status_kerja='Aktif' GROUP BY tipe_karyawan ORDER BY COUNT(*) DESC");
    }

    /** Pengajuan yang menunggu keputusan (cuti + resign) untuk daftar di dashboard admin. */
    public static List<Object[]> menunggu() {
        return Db.rows("SELECT * FROM (SELECT 'Cuti' jenis, c.nomor_cuti nomor, k.nama_karyawan nama, c.tanggal_pengajuan tgl FROM cuti c "
                + "JOIN karyawan k ON k.id_karyawan=c.id_karyawan WHERE c.status_cuti='Menunggu' "
                + "UNION ALL SELECT 'Resign', r.nomor_pengajuan, k.nama_karyawan, r.tanggal_pengajuan FROM resign r "
                + "JOIN karyawan k ON k.id_karyawan=r.id_karyawan WHERE r.status_resign='Menunggu') x ORDER BY tgl DESC LIMIT 8");
    }
}
