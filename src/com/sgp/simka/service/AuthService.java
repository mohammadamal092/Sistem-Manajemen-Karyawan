package com.sgp.simka.service;

import com.sgp.simka.dao.AuditDao;
import com.sgp.simka.dao.UserDao;
import com.sgp.simka.model.User;
import com.sgp.simka.util.Session;
import com.sgp.simka.util.ValidationException;
import org.mindrot.jbcrypt.BCrypt;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class AuthService {
    private static final int MAKS_GAGAL = 5;
    private static final Duration KUNCI = Duration.ofMinutes(5);
    private static final String HASH_PALSU = BCrypt.hashpw("tidak-dipakai", BCrypt.gensalt(10));

    private record Percobaan(int gagal, Instant kunciSampai) {}
    private static final Map<String, Percobaan> PERCOBAAN = new ConcurrentHashMap<>();

    private AuthService() {}

    public static String hash(String password) { return BCrypt.hashpw(password, BCrypt.gensalt(10)); }

    /** @return pesan kesalahan kebijakan password, atau null jika memenuhi syarat. */
    public static String cekKebijakan(String password) {
        if (password == null || password.length() < 8) return "Password minimal 8 karakter.";
        if (!password.matches(".*[A-Za-z].*") || !password.matches(".*\\d.*"))
            return "Password harus mengandung huruf dan angka.";
        return null;
    }

    public static User login(String username, String password) {
        String key = username == null ? "" : username.trim().toLowerCase();
        if (key.isEmpty() || password == null || password.isEmpty())
            throw new ValidationException("Username dan password wajib diisi.");

        Percobaan p = PERCOBAAN.get(key);
        if (p != null && p.kunciSampai() != null && Instant.now().isBefore(p.kunciSampai())) {
            long menit = Math.max(1, Duration.between(Instant.now(), p.kunciSampai()).toMinutes() + 1);
            throw new ValidationException("Terlalu banyak percobaan gagal. Coba lagi dalam " + menit + " menit.");
        }

        UserDao.Akun akun = UserDao.findByUsername(username.trim());
        boolean cocok = BCrypt.checkpw(password, akun == null ? HASH_PALSU : akun.hash());
        if (akun == null || !cocok) {
            int n = (p == null ? 0 : p.gagal()) + 1;
            PERCOBAAN.put(key, new Percobaan(n, n >= MAKS_GAGAL ? Instant.now().plus(KUNCI) : null));
            AuditDao.log("LOGIN_GAGAL", "users", "username=" + username.trim());
            throw new ValidationException("Username atau password salah.");
        }
        if (!akun.user().aktif()) throw new ValidationException("Akun ini dinonaktifkan. Hubungi administrator.");
        if (!"Aktif".equals(akun.statusKerja())) throw new ValidationException("Karyawan ini sudah tidak aktif bekerja.");

        PERCOBAAN.remove(key);
        UserDao.touchLogin(akun.user().id());
        Session.start(akun.user());
        AuditDao.log("LOGIN", "users", null);
        return akun.user();
    }

    public static void logout() {
        AuditDao.log("LOGOUT", "users", null);
        Session.end();
    }

    public static void gantiPassword(User u, String lama, String baru) {
        if (!BCrypt.checkpw(lama == null ? "" : lama, UserDao.hashOf(u.id())))
            throw new ValidationException("Password lama salah.");
        String err = cekKebijakan(baru);
        if (err != null) throw new ValidationException(err);
        if (baru.equals(lama)) throw new ValidationException("Password baru harus berbeda dari password lama.");
        UserDao.setPassword(u.id(), hash(baru), false);
        AuditDao.log("GANTI_PASSWORD", "users", "username=" + u.username());
    }
}
