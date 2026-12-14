package com.sgp.simka.dao;

import com.sgp.simka.config.Db;

import java.math.BigDecimal;

public final class PengaturanDao {
    private PengaturanDao() {}

    public static String get(String kunci, String def) {
        String v = Db.one("SELECT nilai FROM pengaturan WHERE kunci=?", rs -> rs.getString(1), kunci);
        return v == null ? def : v;
    }

    public static BigDecimal getAngka(String kunci, String def) { return new BigDecimal(get(kunci, def)); }

    public static void set(String kunci, String nilai) {
        Db.update("INSERT INTO pengaturan (kunci, nilai) VALUES (?,?) ON DUPLICATE KEY UPDATE nilai=VALUES(nilai)", kunci, nilai);
    }
}
