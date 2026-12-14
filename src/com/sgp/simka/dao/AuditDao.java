package com.sgp.simka.dao;

import com.sgp.simka.config.Db;
import com.sgp.simka.util.Session;

import java.util.List;

public final class AuditDao {
    private AuditDao() {}

    /** Mencatat aktivitas. Kegagalan pencatatan tidak boleh menggagalkan proses utama. */
    public static void log(String aksi, String entitas, String detail) {
        try {
            Db.update("INSERT INTO audit_log (username, aksi, entitas, detail) VALUES (?,?,?,?)",
                    Session.username(), aksi, entitas, detail == null ? null : detail.substring(0, Math.min(500, detail.length())));
        } catch (RuntimeException e) {
            System.err.println("Audit gagal: " + e.getMessage());
        }
    }

    public static List<Object[]> recent(int limit) {
        return Db.rows("SELECT id_log, waktu, COALESCE(username,'-'), aksi, entitas, COALESCE(detail,'') "
                + "FROM audit_log ORDER BY id_log DESC LIMIT ?", limit);
    }
}
