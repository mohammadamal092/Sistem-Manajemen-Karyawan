package com.sgp.simka.util;

import com.sgp.simka.model.Level;
import com.sgp.simka.model.User;

/** Pengguna yang sedang login. */
public final class Session {
    private static User user;
    private Session() {}

    public static void start(User u) { user = u; }
    public static void end() { user = null; }
    public static User user() { return user; }
    public static String username() { return user == null ? null : user.username(); }
    public static String idKaryawan() { return user == null ? null : user.idKaryawan(); }
    public static boolean isAdmin() { return user != null && user.level().isAdmin(); }
    public static boolean isSuperAdmin() { return user != null && user.level() == Level.SUPER_ADMIN; }
}
