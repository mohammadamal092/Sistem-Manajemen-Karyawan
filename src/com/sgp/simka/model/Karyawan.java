package com.sgp.simka.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public record Karyawan(String id, String nip, String nama, String jenisKelamin, LocalDate tanggalLahir,
                       String alamat, String telepon, String email, LocalDate tanggalMasuk,
                       String tipe, String statusKerja, Integer idDepartemen, Integer idJabatan,
                       BigDecimal gajiPokok, byte[] foto, String namaDepartemen, String namaJabatan) {}
