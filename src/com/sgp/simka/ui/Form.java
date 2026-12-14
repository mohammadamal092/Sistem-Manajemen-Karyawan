package com.sgp.simka.ui;

import javax.swing.*;
import java.awt.*;

/** Susunan form: label di atas isian, 1 atau 2 kolom. */
public final class Form extends JPanel {
    private final int cols;
    private int idx;

    public Form(int cols) {
        super(new GridBagLayout());
        this.cols = cols;
        setOpaque(false);
    }

    public Form add(String label, JComponent c) { return place(label, c, 1); }

    public Form addWide(String label, JComponent c) {
        if (idx % cols != 0) idx += cols - idx % cols;
        return place(label, c, cols);
    }

    public Form info(String label, String value) { return place(label, valueLabel(value), 1); }

    public Form infoWide(String label, String value) {
        JTextArea t = new JTextArea(value == null || value.isBlank() ? "-" : value);
        t.setEditable(false); t.setLineWrap(true); t.setWrapStyleWord(true); t.setOpaque(false);
        t.setFont(Theme.font(Font.PLAIN, 13)); t.setForeground(Theme.TEXT); t.setBorder(null);
        return addWide(label, t);
    }

    private static JLabel valueLabel(String v) {
        return Theme.label(v == null || v.isBlank() ? "-" : v, Font.PLAIN, 13.5f, Theme.TEXT);
    }

    private Form place(String label, JComponent c, int span) {
        int row = idx / cols, col = idx % cols;
        JPanel block = new JPanel(new BorderLayout(0, 5));
        block.setOpaque(false);
        block.add(Theme.label(label, Font.BOLD, 11.5f, Theme.MUTED), BorderLayout.NORTH);
        block.add(c, BorderLayout.CENTER);
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = col; g.gridy = row; g.gridwidth = span;
        g.weightx = 1; g.fill = GridBagConstraints.HORIZONTAL; g.anchor = GridBagConstraints.NORTH;
        g.insets = new Insets(0, 0, 14, col + span < cols ? 18 : 0);
        add(block, g);
        idx += span;
        return this;
    }
}
