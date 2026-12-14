package com.sgp.simka.model;

/** Level akses pengguna. */
public enum Level {
    SUPER_ADMIN("Super Admin"), ADMIN("Admin"), KARYAWAN("Karyawan");

    private final String label;
    Level(String label) { this.label = label; }
    public String label() { return label; }
    public boolean isAdmin() { return this != KARYAWAN; }
    @Override public String toString() { return label; }

    public static Level fromLabel(String s) {
        for (Level l : values()) if (l.label.equalsIgnoreCase(s)) return l;
        return KARYAWAN;
    }
}
