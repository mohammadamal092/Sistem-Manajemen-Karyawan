package com.sgp.simka.service;

import com.sgp.simka.config.Db;
import com.sgp.simka.dao.AuditDao;
import com.sgp.simka.dao.MutasiDao;
import com.sgp.simka.dao.PenomoranDao;
import com.sgp.simka.util.Akses;
import com.sgp.simka.util.Session;
import com.sgp.simka.util.ValidationException;

import java.time.LocalDate;
import java.util.Objects;

public final class MutasiService {
    private MutasiService() {}

    /** Mencatat mutasi DAN langsung mengubah Line No/jabatan karyawan, dalam satu transaksi. */
    public static String buat(String idKaryawan, Integer depBaru, Integer jabBaru, String lokasi, LocalDate tanggal, String alasan) {
        Akses.wajibAdmin();
        if (idKaryawan == null) throw new ValidationException("Pilih karyawan.");
        if (tanggal == null) throw new ValidationException("Tanggal mutasi wajib diisi (dd/MM/yyyy).");
        if (alasan == null || alasan.isBlank()) throw new ValidationException("Alasan mutasi wajib diisi.");
        if (depBaru == null && jabBaru == null) throw new ValidationException("Pilih Line No dan/atau jabatan tujuan.");

        String nomor = Db.tx(c -> {
            Integer[] lama = MutasiDao.posisiSaatIni(c, idKaryawan);
            if (lama == null) throw new ValidationException("Karyawan tidak ditemukan.");
            Integer dep = depBaru != null ? depBaru : lama[0];
            Integer jab = jabBaru != null ? jabBaru : lama[1];
            if (Objects.equals(dep, lama[0]) && Objects.equals(jab, lama[1]))
                throw new ValidationException("Line No dan jabatan tujuan sama dengan posisi saat ini.");
            String no = PenomoranDao.next(c, "MUTASI");
            MutasiDao.insert(c, no, idKaryawan, tanggal, lama[0], lama[1], dep, jab, Fmtx.blankToNull(lokasi), alasan.trim(), Session.user().nama());
            MutasiDao.terapkanKeKaryawan(c, idKaryawan, dep, jab);
            return no;
        });
        AuditDao.log("MUTASI", "karyawan", nomor + " (" + idKaryawan + ")");
        return nomor;
    }

    private static final class Fmtx {
        static String blankToNull(String s) { return s == null || s.isBlank() ? null : s.trim(); }
    }
}
