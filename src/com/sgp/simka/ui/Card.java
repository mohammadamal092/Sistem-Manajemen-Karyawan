package com.sgp.simka.ui;

import javax.swing.*;
import java.awt.*;

/** Panel putih bersudut membulat dengan garis tipis. */
public class Card extends JPanel {
    public Card() { this(new BorderLayout()); }

    public Card(LayoutManager lm) {
        super(lm);
        setOpaque(false);
    }

    @Override protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(Theme.CARD);
        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
        g2.setColor(Theme.BORDER);
        g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
        g2.dispose();
        super.paintComponent(g);
    }
}
