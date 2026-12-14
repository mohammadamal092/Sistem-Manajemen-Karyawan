package com.sgp.simka.util;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;

public final class Fmt {
    public static final Locale ID = Locale.forLanguageTag("id-ID");
    public static final DateTimeFormatter TGL = DateTimeFormatter.ofPattern("dd MMM yyyy", ID);
    public static final DateTimeFormatter TGL_JAM = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm", ID);
    public static final DateTimeFormatter INPUT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    public static final String[] BULAN = {"Januari", "Februari", "Maret", "April", "Mei", "Juni", "Juli",
            "Agustus", "September", "Oktober", "November", "Desember"};

    private Fmt() {}

    public static String rupiah(Object v) {
        if (v == null) return "-";
        BigDecimal b = v instanceof BigDecimal x ? x : new BigDecimal(v.toString());
        NumberFormat nf = NumberFormat.getNumberInstance(ID);
        nf.setMaximumFractionDigits(0);
        return "Rp " + nf.format(b);
    }

    public static String tanggal(LocalDate d) { return d == null ? "-" : d.format(TGL); }
    public static String tanggalJam(LocalDateTime d) { return d == null ? "-" : d.format(TGL_JAM); }
    public static String bulan(int m) { return BULAN[m - 1]; }

    public static LocalDate parseInput(String s) {
        try { return LocalDate.parse(s.trim(), INPUT); }
        catch (DateTimeParseException e) { return null; }
    }

    public static BigDecimal angka(String s) {
        if (s == null || s.isBlank()) return BigDecimal.ZERO;
        String clean = s.replaceAll("[^0-9,\\-]", "").replace(',', '.');
        if (clean.isEmpty() || clean.equals("-")) return BigDecimal.ZERO;
        return new BigDecimal(clean);
    }

    public static String nullIfBlank(String s) { return s == null || s.isBlank() ? null : s.trim(); }
}
