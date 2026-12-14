package com.sgp.simka.ui;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;

/** Foto karyawan bersudut membulat; bila kosong tampil inisial nama. */
public final class PhotoView extends JComponent {
    private BufferedImage img;
    private String initials = "?";
    private final int arc;

    public PhotoView(int w, int h, int arc) {
        this.arc = arc;
        setPreferredSize(new Dimension(w, h));
        setMinimumSize(new Dimension(w, h));
    }

    public void setData(byte[] foto, String nama) {
        img = null;
        if (foto != null) {
            try { img = ImageIO.read(new ByteArrayInputStream(foto)); } catch (IOException ignored) { }
        }
        String[] p = nama == null ? new String[0] : nama.trim().split("\\s+");
        initials = p.length == 0 || p[0].isEmpty() ? "?" : (p[0].substring(0, 1) + (p.length > 1 ? p[1].substring(0, 1) : "")).toUpperCase();
        repaint();
    }

    @Override protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int w = getWidth(), h = getHeight();
        g2.setClip(new RoundRectangle2D.Float(0, 0, w, h, arc, arc));
        if (img != null) {
            double s = Math.max((double) w / img.getWidth(), (double) h / img.getHeight());
            int iw = (int) (img.getWidth() * s), ih = (int) (img.getHeight() * s);
            g2.drawImage(img, (w - iw) / 2, (h - ih) / 3, iw, ih, null);
        } else {
            g2.setPaint(new GradientPaint(0, 0, new Color(0x3B82F6), w, h, new Color(0x1D4ED8)));
            g2.fillRect(0, 0, w, h);
            g2.setColor(Color.WHITE);
            g2.setFont(Theme.font(Font.BOLD, Math.min(w, h) / 3f));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(initials, (w - fm.stringWidth(initials)) / 2, (h + fm.getAscent() - fm.getDescent()) / 2);
        }
        g2.dispose();
    }
}
