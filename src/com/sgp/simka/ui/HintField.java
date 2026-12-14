package com.sgp.simka.ui;

import javax.swing.*;
import java.awt.*;

/** Kolom teks dengan petunjuk (placeholder) abu-abu saat kosong. */
public class HintField extends JTextField {
    private final String hint;

    public HintField(String hint, int cols) {
        super(cols);
        this.hint = hint;
        Theme.styleField(this);
    }

    @Override protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (getText().isEmpty() && !isFocusOwner()) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setColor(new Color(0x94A3B8));
            g2.setFont(getFont());
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(hint, getInsets().left, (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
            g2.dispose();
        }
    }
}
