package com.sgp.simka.service;

import com.sgp.simka.dao.AbsensiDao;
import com.sgp.simka.dao.AuditDao;
import com.sgp.simka.dao.PengaturanDao;
import com.sgp.simka.util.Akses;
import com.sgp.simka.util.ValidationException;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;

public final class AbsensiService {
    private AbsensiService() {}

    public static void simpan(String idKaryawan, LocalDate tanggal, LocalTime masuk, LocalTime pulang, String status, String ket) {
        Akses.wajibAdmin();
        if (idKaryawan == null || tanggal == null) throw new ValidationException("Karyawan dan tanggal wajib diisi.");
        if (tanggal.isAfter(LocalDate.now())) throw new ValidationException("Tanggal absensi tidak boleh di masa depan.");
        boolean hadir = "hadir".equals(status);
        if (hadir && masuk == null) throw new ValidationException("Jam masuk wajib diisi untuk status hadir.");
        if (masuk != null && pulang != null && pulang.isBefore(masuk)) throw new ValidationException("Jam pulang tidak boleh lebih awal dari jam masuk.");
        int telat = 0;
        if (hadir && masuk != null) {
            LocalTime batas = LocalTime.parse(PengaturanDao.get("jam_masuk", "08:00"));
            if (masuk.isAfter(batas)) telat = (int) Duration.between(batas, masuk).toMinutes();
        }
        AbsensiDao.simpan(idKaryawan, tanggal, hadir ? masuk : null, hadir ? pulang : null, status, telat,
                ket == null || ket.isBlank() ? null : ket.trim());
        AuditDao.log("ABSENSI", "absensi", idKaryawan + " " + tanggal + " " + status);
    }
}
