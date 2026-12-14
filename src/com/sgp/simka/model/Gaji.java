package com.sgp.simka.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Satu slip/penggajian untuk satu karyawan pada satu periode. */
public class Gaji {
    public Long id;
    public String idKaryawan, namaKaryawan, jabatan, departemen;
    public int bulan, tahun;
    public LocalDate tanggalProses = LocalDate.now(), tanggalBayar;
    public int hadir, izin, sakit, alpha;
    public BigDecimal gajiPokok = BigDecimal.ZERO, tunjangan = BigDecimal.ZERO, bonus = BigDecimal.ZERO,
            potonganAlpha = BigDecimal.ZERO, potonganLain = BigDecimal.ZERO, gajiBersih = BigDecimal.ZERO;
    public String status = "draft";

    /** Rumus: pokok + tunjangan + bonus - potongan alpha - potongan lain. */
    public void hitungUlang() {
        gajiBersih = gajiPokok.add(tunjangan).add(bonus).subtract(potonganAlpha).subtract(potonganLain);
    }
}
