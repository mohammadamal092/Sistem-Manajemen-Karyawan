package com.sgp.simka.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record Resign(int id, String nomor, String idKaryawan, String namaKaryawan, LocalDate pengajuan,
                     LocalDate tanggalResign, String alasan, String namaFile, String status,
                     String keterangan, String oleh, LocalDateTime keputusan) {}
