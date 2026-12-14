package com.sgp.simka.dao;

import com.sgp.simka.config.Db;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Year;

/** Nomor dokumen berurutan per jenis per tahun, aman dari tabrakan (row lock dalam transaksi). */
public final class PenomoranDao {
    private PenomoranDao() {}

    public static String next(Connection c, String jenis) throws SQLException {
        int tahun = Year.now().getValue();
        Integer last = Db.one(c, "SELECT terakhir FROM penomoran WHERE jenis=? AND tahun=? FOR UPDATE",
                rs -> rs.getInt(1), jenis, tahun);
        int no;
        if (last == null) {
            no = 1;
            Db.update(c, "INSERT INTO penomoran (jenis, tahun, terakhir) VALUES (?,?,1)", jenis, tahun);
        } else {
            no = last + 1;
            Db.update(c, "UPDATE penomoran SET terakhir=? WHERE jenis=? AND tahun=?", no, jenis, tahun);
        }
        return "%s/%d/%03d".formatted(jenis, tahun, no);
    }
}
