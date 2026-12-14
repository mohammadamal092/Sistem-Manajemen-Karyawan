package com.sgp.simka.model;

public record User(int id, String idKaryawan, String nama, String username, Level level,
                   boolean aktif, boolean wajibGantiPassword) {}
