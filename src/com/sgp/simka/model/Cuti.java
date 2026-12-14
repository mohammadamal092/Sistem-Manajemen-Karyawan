package com.sgp.simka.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record Cuti(int id, String nomor, String idKaryawan, String namaKaryawan, int idJenis, String jenis,
                   LocalDate pengajuan, LocalDate mulai, LocalDate selesai, int hari, String alasan,
                   String status, String keterangan, String oleh, LocalDateTime keputusan) {}
