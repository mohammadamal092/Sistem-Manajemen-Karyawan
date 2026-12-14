package com.sgp.simka.service;

import com.sgp.simka.dao.AuditDao;
import com.sgp.simka.dao.UserDao;
import com.sgp.simka.model.Level;
import com.sgp.simka.model.User;
import com.sgp.simka.util.Akses;
import com.sgp.simka.util.Session;
import com.sgp.simka.util.ValidationException;

public final class UserService {
    private UserService() {}

    public static void buat(String idKaryawan, String username, String password, Level level) {
        Akses.wajibSuperAdmin();
        if (idKaryawan == null) throw new ValidationException("Pilih karyawan.");
        if (username == null || !username.trim().matches("[A-Za-z0-9._-]{3,30}"))
            throw new ValidationException("Username 3-30 karakter: huruf, angka, titik, strip, atau garis bawah.");
        String err = AuthService.cekKebijakan(password);
        if (err != null) throw new ValidationException(err);
        if (UserDao.findByUsername(username.trim()) != null) throw new ValidationException("Username sudah dipakai.");
        UserDao.insert(idKaryawan, username.trim(), AuthService.hash(password), level);
        AuditDao.log("TAMBAH", "users", "username=" + username.trim() + ", level=" + level.label());
    }

    public static void ubah(int id, Level level, boolean aktif) {
        Akses.wajibSuperAdmin();
        User u = UserDao.find(id);
        if (u == null) throw new ValidationException("Akun tidak ditemukan.");
        boolean kehilanganSuper = u.level() == Level.SUPER_ADMIN && u.aktif() && (level != Level.SUPER_ADMIN || !aktif);
        if (kehilanganSuper && UserDao.jumlahSuperAdminAktif() <= 1)
            throw new ValidationException("Tidak dapat menurunkan/menonaktifkan Super Admin terakhir.");
        UserDao.update(id, level, aktif);
        AuditDao.log("UBAH", "users", "username=" + u.username() + ", level=" + level.label() + ", aktif=" + aktif);
    }

    public static void resetPassword(int id, String passwordBaru) {
        Akses.wajibSuperAdmin();
        String err = AuthService.cekKebijakan(passwordBaru);
        if (err != null) throw new ValidationException(err);
        UserDao.setPassword(id, AuthService.hash(passwordBaru), true);
        AuditDao.log("RESET_PASSWORD", "users", "id_user=" + id);
    }

    public static void hapus(int id) {
        Akses.wajibSuperAdmin();
        User u = UserDao.find(id);
        if (u == null) return;
        if (u.id() == Session.user().id()) throw new ValidationException("Anda tidak dapat menghapus akun Anda sendiri.");
        if (u.level() == Level.SUPER_ADMIN && u.aktif() && UserDao.jumlahSuperAdminAktif() <= 1)
            throw new ValidationException("Tidak dapat menghapus Super Admin terakhir.");
        UserDao.delete(id);
        AuditDao.log("HAPUS", "users", "username=" + u.username());
    }
}
