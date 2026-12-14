package com.sgp.simka.ui;

import com.sgp.simka.dao.AuditDao;

import java.util.List;

public final class AuditPage extends CrudPage {
    public AuditPage() {
        super("Log Aktivitas", "500 aktivitas terbaru: siapa melakukan apa dan kapan.", "Waktu", "Pengguna", "Aksi", "Entitas", "Detail");
        addExport();
    }

    @Override protected List<Object[]> load() { return AuditDao.recent(500); }
}
