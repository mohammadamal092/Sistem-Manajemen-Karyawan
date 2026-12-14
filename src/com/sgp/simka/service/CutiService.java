package com.sgp.simka.service;

import com.sgp.simka.dao.AuditDao;
import com.sgp.simka.dao.CutiDao;
import com.sgp.simka.dao.KaryawanDao;
import com.sgp.simka.dao.PenomoranDao;
import com.sgp.simka.config.Db;
import com.sgp.simka.model.Cuti;
import com.sgp.simka.util.Akses;
import com.sgp.simka.util.Session;
import com.sgp.simka.util.ValidationException;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public final class CutiService {
    private CutiService() {}

    public static int hitungHari(LocalDate mulai, LocalDate selesai) {
        return (int) ChronoUnit.DAYS.between(mulai, selesai) + 1;
    }

    public static String ajukan(String idKaryawan, int idJenis, LocalDate mulai, LocalDate selesai, String alasan) {
        Akses.wajibDiriSendiriAtauAdmin(idKaryawan);
        if (mulai == null || selesai == null) throw new ValidationException("Tanggal mulai dan selesai wajib diisi (dd/MM/yyyy).");
        if (selesai.isBefore(mulai)) throw new ValidationException("Tanggal selesai tidak boleh lebih awal dari tanggal mulai.");
        int hari = hitungHari(mulai, selesai);
        if (hari > 90) throw new ValidationException("Lama cuti maksimal 90 hari per pengajuan.");
        if (alasan == null || alasan.isBlank()) throw new ValidationException("Alasan cuti wajib diisi.");
        var k = KaryawanDao.find(idKaryawan);
        if (k == null || !"Aktif".equals(k.statusKerja())) throw new ValidationException("Karyawan tidak aktif.");

        String nomor = Db.tx(c -> {
            Object[] jenis = CutiDao.jenis(c, idJenis);
            if (jenis == null) throw new ValidationException("Jenis cuti tidak valid.");
            if (CutiDao.bentrok(c, idKaryawan, mulai, selesai))
                throw new ValidationException("Tanggal tersebut bentrok dengan pengajuan cuti lain yang masih berlaku.");
            Integer jatah = (Integer) jenis[1];
            if (jatah != null) {
                int terpakai = CutiDao.hariTerpakai(c, idKaryawan, idJenis, mulai.getYear());
                if (terpakai + hari > jatah)
                    throw new ValidationException("Jatah " + jenis[0] + " tahun " + mulai.getYear() + " tidak mencukupi.\n"
                            + "Jatah " + jatah + " hari, terpakai/menunggu " + terpakai + " hari, diajukan " + hari + " hari.");
            }
            String no = PenomoranDao.next(c, "CUTI");
            CutiDao.insert(c, no, idKaryawan, idJenis, mulai, selesai, hari, alasan.trim());
            return no;
        });
        AuditDao.log("AJUKAN", "cuti", nomor + " (" + idKaryawan + ", " + hari + " hari)");
        return nomor;
    }

    public static void putuskan(int idCuti, boolean setuju, String keterangan) {
        Akses.wajibAdmin();
        if (!setuju && (keterangan == null || keterangan.isBlank()))
            throw new ValidationException("Keterangan wajib diisi jika pengajuan ditolak.");
        String nomor = Db.tx(c -> {
            Cuti cuti = CutiDao.find(c, idCuti);
            if (cuti == null) throw new ValidationException("Data cuti tidak ditemukan.");
            if (!"Menunggu".equals(cuti.status())) throw new ValidationException("Pengajuan ini sudah diputuskan (" + cuti.status() + ").");
            if (cuti.idKaryawan().equals(Session.idKaryawan()))
                throw new ValidationException("Anda tidak dapat menyetujui/menolak pengajuan Anda sendiri.");
            CutiDao.putuskan(c, idCuti, setuju ? "Disetujui" : "Ditolak", keterangan == null ? null : keterangan.trim(), Session.user().nama());
            return cuti.nomor();
        });
        AuditDao.log(setuju ? "SETUJUI" : "TOLAK", "cuti", nomor);
    }

    public static void hapus(int idCuti) {
        Cuti c = CutiDao.find(idCuti);
        if (c == null) return;
        boolean milikSendiri = c.idKaryawan().equals(Session.idKaryawan());
        if (Session.isAdmin()) {
            if ("Disetujui".equals(c.status())) throw new ValidationException("Cuti yang sudah disetujui tidak dapat dihapus.");
        } else if (!milikSendiri || !"Menunggu".equals(c.status())) {
            throw new ValidationException("Anda hanya dapat membatalkan pengajuan milik sendiri yang masih menunggu.");
        }
        CutiDao.delete(idCuti);
        AuditDao.log(Session.isAdmin() ? "HAPUS" : "BATALKAN", "cuti", c.nomor());
    }
}
