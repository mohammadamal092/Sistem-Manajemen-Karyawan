package com.sgp.simka.config;

import java.sql.*;
import java.time.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Helper JDBC tipis: semua query memakai PreparedStatement + try-with-resources.
 * Tidak ada SQL yang dirangkai dari input pengguna.
 */
public final class Db {
    @FunctionalInterface public interface RowMapper<T> { T map(ResultSet rs) throws SQLException; }
    @FunctionalInterface public interface Work<T> { T run(Connection c) throws SQLException; }

    private Db() {}

    public static Connection open() throws SQLException {
        return DriverManager.getConnection(AppConfig.dbUrl(), AppConfig.dbUser(), AppConfig.dbPassword());
    }

    public static void ping() {
        try (Connection c = open()) { /* ok */ } catch (SQLException e) { throw DataAccessException.from(e); }
    }

    // ------------------------------------------------------------------ query
    public static <T> List<T> query(String sql, RowMapper<T> m, Object... p) {
        try (Connection c = open()) { return query(c, sql, m, p); }
        catch (SQLException e) { throw DataAccessException.from(e); }
    }

    public static <T> List<T> query(Connection c, String sql, RowMapper<T> m, Object... p) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, p);
            try (ResultSet rs = ps.executeQuery()) {
                List<T> out = new ArrayList<>();
                while (rs.next()) out.add(m.map(rs));
                return out;
            }
        }
    }

    public static <T> T one(String sql, RowMapper<T> m, Object... p) {
        List<T> r = query(sql, m, p);
        return r.isEmpty() ? null : r.get(0);
    }

    public static <T> T one(Connection c, String sql, RowMapper<T> m, Object... p) throws SQLException {
        List<T> r = query(c, sql, m, p);
        return r.isEmpty() ? null : r.get(0);
    }

    /** Hasil query sebagai baris Object[] (DATE -> LocalDate, DATETIME -> LocalDateTime, dst). */
    public static List<Object[]> rows(String sql, Object... p) {
        return query(sql, rs -> {
            int n = rs.getMetaData().getColumnCount();
            Object[] row = new Object[n];
            for (int i = 0; i < n; i++) row[i] = convert(rs.getObject(i + 1));
            return row;
        }, p);
    }

    public static long count(String sql, Object... p) {
        Long v = one(sql, rs -> rs.getLong(1), p);
        return v == null ? 0 : v;
    }

    // ----------------------------------------------------------------- update
    public static int update(String sql, Object... p) {
        try (Connection c = open()) { return update(c, sql, p); }
        catch (SQLException e) { throw DataAccessException.from(e); }
    }

    public static int update(Connection c, String sql, Object... p) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, p);
            return ps.executeUpdate();
        }
    }

    public static long insert(Connection c, String sql, Object... p) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, p);
            ps.executeUpdate();
            try (ResultSet k = ps.getGeneratedKeys()) { return k.next() ? k.getLong(1) : 0; }
        }
    }

    public static long insert(String sql, Object... p) {
        try (Connection c = open()) { return insert(c, sql, p); }
        catch (SQLException e) { throw DataAccessException.from(e); }
    }

    /** Menjalankan beberapa operasi dalam satu transaksi (commit / rollback otomatis). */
    public static <T> T tx(Work<T> work) {
        try (Connection c = open()) {
            c.setAutoCommit(false);
            try {
                T r = work.run(c);
                c.commit();
                return r;
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw DataAccessException.from(e);
        }
    }

    // ---------------------------------------------------------------- helpers
    private static void bind(PreparedStatement ps, Object[] p) throws SQLException {
        for (int i = 0; i < p.length; i++) {
            Object v = p[i];
            if (v instanceof LocalDate d) ps.setDate(i + 1, Date.valueOf(d));
            else if (v instanceof LocalDateTime t) ps.setTimestamp(i + 1, Timestamp.valueOf(t));
            else if (v instanceof LocalTime t) ps.setTime(i + 1, Time.valueOf(t));
            else if (v instanceof Enum<?> e) ps.setString(i + 1, e.name());
            else ps.setObject(i + 1, v);
        }
    }

    private static Object convert(Object o) {
        if (o instanceof Date d) return d.toLocalDate();
        if (o instanceof Timestamp t) return t.toLocalDateTime();
        if (o instanceof Time t) return t.toLocalTime();
        return o;
    }
}
