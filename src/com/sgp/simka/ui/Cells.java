package com.sgp.simka.ui;

import com.sgp.simka.util.Fmt;

import javax.swing.*;
import javax.swing.table.TableCellRenderer;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

/** Format sel tabel (dipakai tampilan dan ekspor) + renderer dengan lencana status berwarna. */
public final class Cells {
    private Cells() {}

    private static final Color GREEN = new Color(0x15803D), RED = new Color(0xB91C1C), AMBER = new Color(0xB45309),
            BLUE = new Color(0x1D4ED8), GRAY = new Color(0x475569), PURPLE = new Color(0x6D28D9);
    private static final Map<String, Color> STATUS = Map.ofEntries(
            Map.entry("Menunggu", AMBER), Map.entry("Disetujui", GREEN), Map.entry("Ditolak", RED),
            Map.entry("Aktif", GREEN), Map.entry("Resign", RED), Map.entry("Nonaktif", GRAY),
            Map.entry("draft", GRAY), Map.entry("final", BLUE), Map.entry("dibayar", GREEN),
            Map.entry("hadir", GREEN), Map.entry("izin", BLUE), Map.entry("sakit", AMBER), Map.entry("alpha", RED),
            Map.entry("cuti", PURPLE), Map.entry("libur", GRAY), Map.entry("belum diinput", GRAY),
            Map.entry("Super Admin", PURPLE), Map.entry("Admin", BLUE), Map.entry("Karyawan", GRAY));

    public static Color statusColor(String s) { return STATUS.get(s); }

    public static String text(Object v) {
        if (v == null) return "-";
        if (v instanceof LocalDate d) return Fmt.tanggal(d);
        if (v instanceof LocalDateTime d) return Fmt.tanggalJam(d);
        if (v instanceof LocalTime t) return t.format(DateTimeFormatter.ofPattern("HH:mm"));
        if (v instanceof BigDecimal b) return Fmt.rupiah(b);
        return v.toString();
    }

    /** Lencana status: kotak membulat dengan warna lembut. */
    private static final class Chip extends JLabel {
        Color color = GRAY;
        Color rowBg = Color.WHITE;

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setColor(rowBg);
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.setColor(Theme.BORDER);
            g2.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1);
            g2.setFont(Theme.font(Font.BOLD, 11.5f));
            FontMetrics fm = g2.getFontMetrics();
            String t = getText();
            int w = fm.stringWidth(t) + 20, h = fm.getHeight() + 6, x = 8, y = (getHeight() - h) / 2;
            g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 30));
            g2.fillRoundRect(x, y, w, h, h, h);
            g2.setColor(color);
            g2.drawString(t, x + 10, y + (h + fm.getAscent() - fm.getDescent()) / 2);
            g2.dispose();
        }
    }

    public static TableCellRenderer renderer() {
        JLabel plain = new JLabel();
        Chip chip = new Chip();
        return (table, v, sel, focus, row, col) -> {
            Color bg = sel ? table.getSelectionBackground() : Color.WHITE;
            String s = text(v);
            Color sc = v instanceof String ? STATUS.get(s) : null;
            if (sc != null) {
                chip.setText(s); chip.color = sc; chip.rowBg = bg;
                return chip;
            }
            plain.setText(s);
            plain.setOpaque(true);
            plain.setBackground(bg);
            plain.setForeground(v == null ? Theme.MUTED : Theme.TEXT);
            plain.setFont(Theme.font(Font.PLAIN, 13));
            plain.setHorizontalAlignment(v instanceof BigDecimal ? SwingConstants.RIGHT
                    : v instanceof Integer || v instanceof Long ? SwingConstants.CENTER : SwingConstants.LEFT);
            plain.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                    BorderFactory.createEmptyBorder(0, 12, 0, 12)));
            plain.setToolTipText(s.length() > 28 ? s : null);
            return plain;
        };
    }
}
