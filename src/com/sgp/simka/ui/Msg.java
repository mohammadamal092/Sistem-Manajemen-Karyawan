package com.sgp.simka.ui;

import com.sgp.simka.config.DataAccessException;
import com.sgp.simka.util.ValidationException;

import javax.swing.*;
import java.awt.Component;

/** Dialog pesan standar + penanganan error terpusat. */
public final class Msg {
    private Msg() {}

    public static void info(Component p, String m) { JOptionPane.showMessageDialog(p, m, "Informasi", JOptionPane.INFORMATION_MESSAGE); }
    public static void warn(Component p, String m) { JOptionPane.showMessageDialog(p, m, "Perhatian", JOptionPane.WARNING_MESSAGE); }
    public static void error(Component p, String m) { JOptionPane.showMessageDialog(p, m, "Kesalahan", JOptionPane.ERROR_MESSAGE); }

    public static boolean confirm(Component p, String m) {
        return JOptionPane.showConfirmDialog(p, m, "Konfirmasi", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
    }

    /** Pesan siap-tampil untuk exception; null berarti error tak terduga. */
    public static String userMessage(Throwable e) {
        if (e instanceof ValidationException || e instanceof DataAccessException) return e.getMessage();
        return null;
    }

    /** Menjalankan aksi UI; error ditampilkan ke pengguna, tidak pernah membuat aplikasi mati. */
    public static boolean guard(Component parent, Runnable action) {
        try {
            action.run();
            return true;
        } catch (RuntimeException e) {
            String m = userMessage(e);
            if (m != null) warn(parent, m);
            else { e.printStackTrace(); error(parent, "Terjadi kesalahan tak terduga:\n" + e); }
            return false;
        }
    }
}
