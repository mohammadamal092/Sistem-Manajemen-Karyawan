package com.sgp.simka.model;

/** Item pilihan untuk combo box: nilai (id) + teks yang ditampilkan. */
public record Opsi(Object id, String label) {
    @Override public String toString() { return label; }
    public int intId() { return ((Number) id).intValue(); }
    public String strId() { return String.valueOf(id); }
}
