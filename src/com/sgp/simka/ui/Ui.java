package com.sgp.simka.ui;

import com.sgp.simka.model.Opsi;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.JTextComponent;
import java.util.ArrayList;
import java.util.List;

/** Helper kecil untuk komponen Swing. */
public final class Ui {
    private Ui() {}

    /** Menambahkan item pertama (mis. "- Pilih -") yang bernilai null. */
    public static List<Opsi> denganKosong(List<Opsi> asli, String labelKosong) {
        List<Opsi> r = new ArrayList<>();
        r.add(new Opsi(null, labelKosong));
        r.addAll(asli);
        return r;
    }

    public static Opsi dipilih(JComboBox<Opsi> c) { return (Opsi) c.getSelectedItem(); }

    public static Integer idInt(JComboBox<Opsi> c) {
        Opsi o = dipilih(c);
        return o == null || o.id() == null ? null : o.intId();
    }

    public static String idStr(JComboBox<Opsi> c) {
        Opsi o = dipilih(c);
        return o == null || o.id() == null ? null : o.strId();
    }

    public static void pilih(JComboBox<Opsi> c, Object id) {
        for (int i = 0; i < c.getItemCount(); i++) {
            Object v = c.getItemAt(i).id();
            if (id == null ? v == null : id.equals(v)) { c.setSelectedIndex(i); return; }
        }
    }

    public static void onChange(JTextComponent t, Runnable r) {
        t.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { r.run(); }
            public void removeUpdate(DocumentEvent e) { r.run(); }
            public void changedUpdate(DocumentEvent e) { r.run(); }
        });
    }
}
