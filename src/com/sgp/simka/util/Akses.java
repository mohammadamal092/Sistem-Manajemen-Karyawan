package com.sgp.simka.util;

/** Pemeriksaan hak akses di sisi service (lapis kedua selain menu yang disembunyikan). */
public final class Akses {
    private Akses() {}

    public static void wajibAdmin() {
        if (!Session.isAdmin()) throw new ValidationException("Anda tidak memiliki hak akses untuk tindakan ini.");
    }

    public static void wajibSuperAdmin() {
        if (!Session.isSuperAdmin()) throw new ValidationException("Hanya Super Admin yang dapat melakukan tindakan ini.");
    }

    /** Karyawan biasa hanya boleh bertindak atas dirinya sendiri. */
    public static void wajibDiriSendiriAtauAdmin(String idKaryawan) {
        if (!Session.isAdmin() && !idKaryawan.equals(Session.idKaryawan()))
            throw new ValidationException("Anda hanya dapat mengelola data milik Anda sendiri.");
    }
}
