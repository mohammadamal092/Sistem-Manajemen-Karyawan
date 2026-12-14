package com.sgp.simka.service;

import com.sgp.simka.dao.AuditDao;
import com.sgp.simka.dao.GajiDao;
import com.sgp.simka.dao.KaryawanDao;
import com.sgp.simka.dao.PengaturanDao;
import com.sgp.simka.model.Gaji;
import com.sgp.simka.model.Karyawan;
import com.sgp.simka.util.Akses;
import com.sgp.simka.util.ValidationException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;

public final class GajiService {
    private GajiService() {}

    /** Menyiapkan slip: jika periode sudah ada dikembalikan apa adanya, jika belum dihitung dari data karyawan + absensi. */
    public static Gaji siapkan(String idKaryawan, int bulan, int tahun) {
        Akses.wajibAdmin();
        Gaji ada = GajiDao.find(idKaryawan, bulan, tahun);
        if (ada != null) return ada;
        Karyawan k = KaryawanDao.find(idKaryawan);
        if (k == null) throw new ValidationException("Karyawan tidak ditemukan.");
        Gaji g = new Gaji();
        g.idKaryawan = k.id(); g.namaKaryawan = k.nama(); g.bulan = bulan; g.tahun = tahun;
        g.jabatan = k.namaJabatan(); g.departemen = k.namaDepartemen();
        g.gajiPokok = k.gajiPokok();
        int[] r = GajiDao.rekapAbsensi(idKaryawan, bulan, tahun);
        g.hadir = r[0]; g.izin = r[1]; g.sakit = r[2]; g.alpha = r[3];
        hitungPotonganAlpha(g);
        g.hitungUlang();
        return g;
    }

    public static void hitungPotonganAlpha(Gaji g) {
        g.potonganAlpha = PengaturanDao.getAngka("potongan_alpha_per_hari", "50000").multiply(BigDecimal.valueOf(g.alpha));
    }

    public static void simpan(Gaji g) {
        Akses.wajibAdmin();
        if (g.bulan < 1 || g.bulan > 12) throw new ValidationException("Bulan periode tidak valid.");
        if (YearMonth.of(g.tahun, g.bulan).isAfter(YearMonth.now())) throw new ValidationException("Periode gaji tidak boleh di masa depan.");
        for (BigDecimal v : new BigDecimal[]{g.gajiPokok, g.tunjangan, g.bonus, g.potonganLain, g.potonganAlpha})
            if (v == null || v.signum() < 0) throw new ValidationException("Nominal tidak boleh negatif.");
        if (g.hadir < 0 || g.izin < 0 || g.sakit < 0 || g.alpha < 0) throw new ValidationException("Jumlah hari tidak boleh negatif.");
        g.hitungUlang();
        if (g.gajiBersih.signum() < 0) throw new ValidationException("Gaji bersih bernilai negatif. Periksa potongan.");

        if (g.id == null) {
            if (GajiDao.find(g.idKaryawan, g.bulan, g.tahun) != null)
                throw new ValidationException("Gaji karyawan ini untuk periode " + g.bulan + "/" + g.tahun + " sudah ada.");
            g.id = GajiDao.insert(g);
            AuditDao.log("PROSES", "penggajian", g.idKaryawan + " " + g.bulan + "/" + g.tahun + " bersih=" + g.gajiBersih);
        } else {
            if (GajiDao.updateDraft(g) == 0) throw new ValidationException("Hanya gaji berstatus draft yang dapat diubah.");
            AuditDao.log("UBAH", "penggajian", g.idKaryawan + " " + g.bulan + "/" + g.tahun);
        }
    }

    /** Membuat draft untuk semua karyawan aktif yang belum punya gaji pada periode itu. */
    public static int prosesSemua(int bulan, int tahun) {
        Akses.wajibAdmin();
        int n = 0;
        for (String id : GajiDao.karyawanTanpaGaji(bulan, tahun)) {
            Gaji g = siapkan(id, bulan, tahun);
            g.tanggalProses = LocalDate.now();
            simpan(g);
            n++;
        }
        AuditDao.log("PROSES_MASSAL", "penggajian", bulan + "/" + tahun + " (" + n + " karyawan)");
        return n;
    }

    public static void finalkan(long id) {
        Akses.wajibAdmin();
        if (GajiDao.setStatus(id, "draft", "final", null) == 0) throw new ValidationException("Hanya gaji berstatus draft yang dapat difinalkan.");
        AuditDao.log("FINAL", "penggajian", "id=" + id);
    }

    public static void bayar(long id, LocalDate tanggal) {
        Akses.wajibAdmin();
        if (GajiDao.setStatus(id, "final", "dibayar", tanggal == null ? LocalDate.now() : tanggal) == 0)
            throw new ValidationException("Hanya gaji berstatus final yang dapat ditandai dibayar.");
        AuditDao.log("DIBAYAR", "penggajian", "id=" + id);
    }

    public static void hapus(long id) {
        Akses.wajibAdmin();
        if (GajiDao.deleteDraft(id) == 0) throw new ValidationException("Hanya gaji berstatus draft yang dapat dihapus.");
        AuditDao.log("HAPUS", "penggajian", "id=" + id);
    }
}
