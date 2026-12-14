package com.sgp.simka.service;

import com.sgp.simka.config.Db;
import com.sgp.simka.dao.AuditDao;
import com.sgp.simka.dao.KaryawanDao;
import com.sgp.simka.dao.PenomoranDao;
import com.sgp.simka.dao.ResignDao;
import com.sgp.simka.model.Resign;
import com.sgp.simka.util.Akses;
import com.sgp.simka.util.Session;
import com.sgp.simka.util.ValidationException;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.Set;

public final class ResignService {
    private static final long MAKS_LAMPIRAN = 5L * 1024 * 1024;
    private static final Set<String> EKSTENSI = Set.of("pdf", "jpg", "jpeg", "png", "doc", "docx");

    private ResignService() {}

    public static String ajukan(String idKaryawan, LocalDate tanggalResign, String alasan, File lampiran) {
        Akses.wajibDiriSendiriAtauAdmin(idKaryawan);
        if (tanggalResign == null) throw new ValidationException("Tanggal resign wajib diisi (dd/MM/yyyy).");
        if (tanggalResign.isBefore(LocalDate.now())) throw new ValidationException("Tanggal resign tidak boleh sebelum hari ini.");
        if (alasan == null || alasan.isBlank()) throw new ValidationException("Alasan resign wajib diisi.");
        var k = KaryawanDao.find(idKaryawan);
        if (k == null || !"Aktif".equals(k.statusKerja())) throw new ValidationException("Karyawan tidak aktif.");

        byte[] data = null;
        String nama = null;
        if (lampiran != null) {
            String ext = lampiran.getName().contains(".") ? lampiran.getName().substring(lampiran.getName().lastIndexOf('.') + 1).toLowerCase() : "";
            if (!EKSTENSI.contains(ext)) throw new ValidationException("Lampiran harus berupa PDF, JPG, PNG, DOC, atau DOCX.");
            if (lampiran.length() > MAKS_LAMPIRAN) throw new ValidationException("Ukuran lampiran maksimal 5 MB.");
            try { data = Files.readAllBytes(lampiran.toPath()); }
            catch (IOException e) { throw new ValidationException("Gagal membaca lampiran: " + e.getMessage()); }
            nama = lampiran.getName();
        }
        byte[] d = data; String n = nama;
        String nomor = Db.tx(c -> {
            if (ResignDao.adaMenunggu(c, idKaryawan)) throw new ValidationException("Masih ada pengajuan resign yang menunggu keputusan.");
            String no = PenomoranDao.next(c, "RESIGN");
            ResignDao.insert(c, no, idKaryawan, tanggalResign, alasan.trim(), d, n);
            return no;
        });
        AuditDao.log("AJUKAN", "resign", nomor + " (" + idKaryawan + ")");
        return nomor;
    }

    public static void putuskan(int id, boolean setuju, String keterangan) {
        Akses.wajibAdmin();
        if (!setuju && (keterangan == null || keterangan.isBlank()))
            throw new ValidationException("Keterangan wajib diisi jika pengajuan ditolak.");
        String nomor = Db.tx(c -> {
            Resign r = ResignDao.find(c, id);
            if (r == null) throw new ValidationException("Data resign tidak ditemukan.");
            if (!"Menunggu".equals(r.status())) throw new ValidationException("Pengajuan ini sudah diputuskan (" + r.status() + ").");
            if (r.idKaryawan().equals(Session.idKaryawan()))
                throw new ValidationException("Anda tidak dapat memutuskan pengajuan resign Anda sendiri.");
            ResignDao.putuskan(c, id, setuju ? "Disetujui" : "Ditolak", keterangan == null ? null : keterangan.trim(), Session.user().nama());
            return r.nomor();
        });
        if (setuju) ResignDao.terapkanJatuhTempo();
        AuditDao.log(setuju ? "SETUJUI" : "TOLAK", "resign", nomor);
    }

    public static void hapus(int id) {
        Resign r = ResignDao.find(id);
        if (r == null) return;
        if (Session.isAdmin()) {
            if ("Disetujui".equals(r.status())) throw new ValidationException("Resign yang sudah disetujui tidak dapat dihapus.");
        } else if (!r.idKaryawan().equals(Session.idKaryawan()) || !"Menunggu".equals(r.status())) {
            throw new ValidationException("Anda hanya dapat membatalkan pengajuan milik sendiri yang masih menunggu.");
        }
        ResignDao.delete(id);
        AuditDao.log(Session.isAdmin() ? "HAPUS" : "BATALKAN", "resign", r.nomor());
    }
}
