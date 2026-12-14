package com.sgp.simka.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/** Tombol rata (flat) dengan sudut membulat. */
public class Btn extends JButton {
    public enum Kind { PRIMARY, SECONDARY, DANGER, GHOST, DARK }

    private final Kind kind;
    private boolean hover;

    public Btn(String text, Kind kind) {
        super(text);
        this.kind = kind;
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setFont(Theme.font(Font.BOLD, 12.5f));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setBorder(BorderFactory.createEmptyBorder(9, 16, 9, 16));
        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
            @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
        });
    }

    public static Btn primary(String t) { return new Btn(t, Kind.PRIMARY); }
    public static Btn secondary(String t) { return new Btn(t, Kind.SECONDARY); }
    public static Btn danger(String t) { return new Btn(t, Kind.DANGER); }
    public static Btn ghost(String t) { return new Btn(t, Kind.GHOST); }
    public static Btn dark(String t) { return new Btn(t, Kind.DARK); }

    @Override protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        boolean on = isEnabled();
        Color bg, fg, line = null;
        switch (kind) {
            case PRIMARY -> { bg = hover ? Theme.ACCENT_DARK : Theme.ACCENT; fg = Color.WHITE; }
            case DANGER -> { bg = hover ? new Color(0xB91C1C) : Theme.BAD; fg = Color.WHITE; }
            case SECONDARY -> { bg = hover ? new Color(0xF1F5F9) : Color.WHITE; fg = Theme.TEXT; line = new Color(0xCBD5E1); }
            case DARK -> { bg = hover ? new Color(0x334155) : new Color(0x2B3A52); fg = new Color(0xE2E8F0); }
            default -> { bg = hover ? new Color(0xE2E8F0) : new Color(0, 0, 0, 0); fg = new Color(0x334155); }
        }
        if (!on) { bg = kind == Kind.PRIMARY || kind == Kind.DANGER ? new Color(0xCBD5E1) : new Color(0xF8FAFC); fg = new Color(0x94A3B8); }
        g2.setColor(bg);
        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
        if (line != null) { g2.setColor(line); g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10); }
        g2.dispose();
        setForeground(fg);
        super.paintComponent(g);
    }
}
