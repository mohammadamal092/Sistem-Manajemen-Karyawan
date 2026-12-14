package com.sgp.simka.ui;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.plaf.FontUIResource;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.util.Enumeration;
import java.util.List;

/**
 * Tema visual aplikasi. Memakai FlatLaf bila jarnya ada di folder lib/ (otomatis, lewat reflection),
 * jika tidak memakai Nimbus yang sudah disesuaikan.
 */
public final class Theme {
    public static final Color NAVY = new Color(0x0F172A), NAVY_2 = new Color(0x1E293B), NAVY_TEXT = new Color(0xCBD5E1);
    public static final Color ACCENT = new Color(0x2563EB), ACCENT_DARK = new Color(0x1D4ED8), ACCENT_SOFT = new Color(0xDBEAFE);
    public static final Color BG = new Color(0xF1F5F9), CARD = Color.WHITE, BORDER = new Color(0xE2E8F0);
    public static final Color TEXT = new Color(0x0F172A), MUTED = new Color(0x64748B);
    public static final Color OK = new Color(0x16A34A), WARN = new Color(0xD97706), BAD = new Color(0xDC2626);

    private static String family = "SansSerif";

    private Theme() {}

    public static Font font(int style, float size) { return new Font(family, style, 1).deriveFont(style, size); }

    public static void install() {
        for (String f : List.of("Segoe UI", "Inter", "Roboto", "Noto Sans", "Open Sans", "DejaVu Sans")) {
            if (java.util.Arrays.asList(GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()).contains(f)) {
                family = f;
                break;
            }
        }
        boolean flat = false;
        try {
            Class<?> c = Class.forName("com.formdev.flatlaf.FlatLightLaf");
            c.getMethod("setup").invoke(null);
            UIManager.put("Button.arc", 12);
            UIManager.put("Component.arc", 10);
            UIManager.put("TextComponent.arc", 10);
            UIManager.put("ScrollBar.thumbArc", 999);
            UIManager.put("ScrollBar.width", 12);
            UIManager.put("Component.focusColor", ACCENT);
            UIManager.put("Component.focusedBorderColor", ACCENT);
            UIManager.put("Component.borderColor", BORDER);
            flat = true;
        } catch (Throwable ignored) { /* FlatLaf tidak ada -> Nimbus */ }

        if (!flat) {
            UIManager.put("nimbusBase", new Color(0x475569));
            UIManager.put("nimbusBlueGrey", new Color(0x94A3B8));
            UIManager.put("control", new Color(0xF8FAFC));
            UIManager.put("nimbusLightBackground", Color.WHITE);
            UIManager.put("text", TEXT);
            UIManager.put("nimbusSelectionBackground", ACCENT);
            UIManager.put("nimbusFocus", ACCENT);
            UIManager.put("nimbusOrange", ACCENT);
            try {
                for (UIManager.LookAndFeelInfo i : UIManager.getInstalledLookAndFeels())
                    if ("Nimbus".equals(i.getName())) { UIManager.setLookAndFeel(i.getClassName()); break; }
            } catch (Exception ignored) { }
        }
        Enumeration<Object> keys = UIManager.getDefaults().keys();
        while (keys.hasMoreElements()) {
            Object k = keys.nextElement();
            if (k.toString().endsWith(".font")) UIManager.put(k, new FontUIResource(font(Font.PLAIN, 13)));
        }
        UIManager.put("defaultFont", new FontUIResource(font(Font.PLAIN, 13)));
        UIManager.put("OptionPane.messageFont", new FontUIResource(font(Font.PLAIN, 13)));
        UIManager.put("OptionPane.buttonFont", new FontUIResource(font(Font.BOLD, 12)));
        UIManager.put("ToolTip.font", new FontUIResource(font(Font.PLAIN, 12)));
    }

    // ----------------------------------------------------------------- factories
    public static JLabel label(String text, int style, float size, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(font(style, size));
        l.setForeground(color);
        return l;
    }

    public static Border fieldBorder() {
        return BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(0xCBD5E1)),
                BorderFactory.createEmptyBorder(7, 10, 7, 10));
    }

    public static JTextField field(int cols) {
        JTextField f = new JTextField(cols);
        styleField(f);
        return f;
    }

    public static void styleField(javax.swing.text.JTextComponent f) {
        f.setFont(font(Font.PLAIN, 13));
        f.setBorder(fieldBorder());
        f.setBackground(Color.WHITE);
        f.setForeground(TEXT);
        f.setCaretColor(ACCENT);
    }

    public static JPasswordField password(int cols) {
        JPasswordField f = new JPasswordField(cols);
        styleField(f);
        return f;
    }

    public static JTextArea area(int rows, int cols) {
        JTextArea a = new JTextArea(rows, cols);
        styleField(a);
        a.setLineWrap(true);
        a.setWrapStyleWord(true);
        return a;
    }

    public static <T> JComboBox<T> combo(java.util.Collection<T> items) {
        JComboBox<T> c = new JComboBox<>(new DefaultComboBoxModel<>(new java.util.Vector<>(items)));
        c.setFont(font(Font.PLAIN, 13));
        if (!UIManager.getLookAndFeel().getName().startsWith("FlatLaf")) {
            c.setUI(new FlatComboUI());
            c.setBorder(BorderFactory.createLineBorder(new Color(0xCBD5E1)));
            c.setBackground(Color.WHITE);
            c.setRenderer(new DefaultListCellRenderer() {
                @Override public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean sel, boolean foc) {
                    JLabel r = (JLabel) super.getListCellRendererComponent(l, v, i, sel, foc);
                    r.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
                    r.setBackground(sel ? ACCENT_SOFT : Color.WHITE);
                    r.setForeground(TEXT);
                    return r;
                }
            });
        }
        c.setPreferredSize(new Dimension(Math.max(120, c.getPreferredSize().width), 36));
        return c;
    }

    public static JScrollPane scroll(JComponent c) {
        JScrollPane sp = new JScrollPane(c);
        if (!UIManager.getLookAndFeel().getName().startsWith("FlatLaf")) sp.setUI(new javax.swing.plaf.basic.BasicScrollPaneUI());
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.getViewport().setBackground(Color.WHITE);
        sp.getVerticalScrollBar().setUnitIncrement(18);
        return sp;
    }

    public static void styleTable(JTable t) {
        t.setRowHeight(40);
        t.setShowGrid(false);
        t.setIntercellSpacing(new Dimension(0, 0));
        t.setFillsViewportHeight(true);
        t.setBackground(Color.WHITE);
        t.setSelectionBackground(ACCENT_SOFT);
        t.setSelectionForeground(TEXT);
        t.setFont(font(Font.PLAIN, 13));
        t.setAutoCreateRowSorter(false);
        t.setAutoResizeMode(JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS);
        JTableHeader h = t.getTableHeader();
        h.setReorderingAllowed(false);
        h.setPreferredSize(new Dimension(10, 40));
        h.setDefaultRenderer((tbl, v, sel, foc, r, c) -> {
            JLabel l = new JLabel(v == null ? "" : v.toString().toUpperCase());
            l.setOpaque(true);
            l.setBackground(new Color(0xF8FAFC));
            l.setForeground(MUTED);
            l.setFont(font(Font.BOLD, 11));
            l.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER),
                    BorderFactory.createEmptyBorder(0, 12, 0, 12)));
            return l;
        });
    }
}
