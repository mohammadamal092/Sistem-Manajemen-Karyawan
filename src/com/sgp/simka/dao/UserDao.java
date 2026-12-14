package com.sgp.simka.dao;

import com.sgp.simka.config.Db;
import com.sgp.simka.model.Level;
import com.sgp.simka.model.User;

import java.util.List;

public final class UserDao {
    private UserDao() {}

    /** User + hash password + status kerja karyawan (hanya dipakai AuthService). */
    public record Akun(User user, String hash, String statusKerja) {}

    public static Akun findByUsername(String username) {
        return Db.one("SELECT u.id_user, u.id_karyawan, k.nama_karyawan, u.username, u.level_akses, u.aktif, "
                        + "u.wajib_ganti_password, u.password_hash, k.status_kerja FROM users u "
                        + "JOIN karyawan k ON k.id_karyawan=u.id_karyawan WHERE u.username=?",
                rs -> new Akun(new User(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4),
                        Level.fromLabel(rs.getString(5)), rs.getBoolean(6), rs.getBoolean(7)),
                        rs.getString(8), rs.getString(9)), username);
    }

    public static String hashOf(int idUser) {
        return Db.one("SELECT password_hash FROM users WHERE id_user=?", rs -> rs.getString(1), idUser);
    }

    public static List<Object[]> list() {
        return Db.rows("SELECT u.id_user, u.username, k.nama_karyawan, u.id_karyawan, u.level_akses, "
                + "IF(u.aktif=1,'Aktif','Nonaktif'), u.terakhir_login FROM users u "
                + "JOIN karyawan k ON k.id_karyawan=u.id_karyawan ORDER BY u.username");
    }

    public static User find(int id) {
        return Db.one("SELECT u.id_user, u.id_karyawan, k.nama_karyawan, u.username, u.level_akses, u.aktif, "
                        + "u.wajib_ganti_password FROM users u JOIN karyawan k ON k.id_karyawan=u.id_karyawan WHERE u.id_user=?",
                rs -> new User(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4),
                        Level.fromLabel(rs.getString(5)), rs.getBoolean(6), rs.getBoolean(7)), id);
    }

    public static void insert(String idKaryawan, String username, String hash, Level level) {
        Db.insert("INSERT INTO users (id_karyawan, username, password_hash, level_akses, wajib_ganti_password) VALUES (?,?,?,?,1)",
                idKaryawan, username, hash, level.label());
    }

    public static void update(int id, Level level, boolean aktif) {
        Db.update("UPDATE users SET level_akses=?, aktif=? WHERE id_user=?", level.label(), aktif ? 1 : 0, id);
    }

    public static void setPassword(int id, String hash, boolean wajibGanti) {
        Db.update("UPDATE users SET password_hash=?, wajib_ganti_password=? WHERE id_user=?", hash, wajibGanti ? 1 : 0, id);
    }

    public static void touchLogin(int id) { Db.update("UPDATE users SET terakhir_login=NOW() WHERE id_user=?", id); }

    public static void delete(int id) { Db.update("DELETE FROM users WHERE id_user=?", id); }

    public static long jumlahSuperAdminAktif() {
        return Db.count("SELECT COUNT(*) FROM users WHERE level_akses='Super Admin' AND aktif=1");
    }
}
