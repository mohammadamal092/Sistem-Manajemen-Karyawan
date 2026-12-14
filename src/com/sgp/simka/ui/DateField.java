package com.sgp.simka.ui;

import com.sgp.simka.util.Fmt;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;

/** Isian tanggal dd/MM/yyyy dengan popup kalender. */
public final class DateField extends JPanel {
    private final HintField text = new HintField("dd/mm/yyyy", 10);
    private final JPopupMenu popup = new JPopupMenu();

    public DateField() { this(null); }

    public DateField(LocalDate initial) {
        super(new BorderLayout(6, 0));
        setOpaque(false);
        add(text, BorderLayout.CENTER);
        JButton b = new JButton(new CalIcon());
        b.setContentAreaFilled(false); b.setFocusPainted(false); b.setBorder(BorderFactory.createEmptyBorder(0, 4, 0, 4));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setToolTipText("Pilih tanggal");
        b.addActionListener(e -> showPopup());
        add(b, BorderLayout.EAST);
        setDate(initial);
        popup.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
    }

    /** Tanggal valid, atau null bila kosong/format salah. */
    public LocalDate getDate() { return Fmt.parseInput(text.getText()); }
    public boolean isBlank() { return text.getText().isBlank(); }
    /** Dipanggil setiap tanggal berubah menjadi valid (ketik maupun pilih dari kalender). */
    public void onChange(Runnable r) { Ui.onChange(text, () -> { if (getDate() != null) r.run(); }); }
    public void setDate(LocalDate d) { text.setText(d == null ? "" : d.format(Fmt.INPUT)); }
    @Override public void setEnabled(boolean e) { super.setEnabled(e); text.setEnabled(e); }

    private void showPopup() {
        LocalDate cur = getDate() != null ? getDate() : LocalDate.now();
        popup.removeAll();
        popup.add(new Calendar(YearMonth.from(cur)));
        popup.show(this, 0, getHeight());
    }

    private final class Calendar extends JPanel {
        private YearMonth ym;
        private final JLabel title = Theme.label("", Font.BOLD, 13, Theme.TEXT);
        private final JPanel grid = new JPanel(new GridLayout(0, 7, 2, 2));

        Calendar(YearMonth ym) {
            super(new BorderLayout(0, 6));
            this.ym = ym;
            setBackground(Color.WHITE);
            setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
            JPanel head = new JPanel(new BorderLayout());
            head.setOpaque(false);
            JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0)); left.setOpaque(false);
            left.add(nav("«", -12)); left.add(nav("‹", -1));
            JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0)); right.setOpaque(false);
            right.add(nav("›", 1)); right.add(nav("»", 12));
            title.setHorizontalAlignment(SwingConstants.CENTER);
            head.add(left, BorderLayout.WEST); head.add(title, BorderLayout.CENTER); head.add(right, BorderLayout.EAST);
            grid.setOpaque(false);
            add(head, BorderLayout.NORTH);
            add(grid, BorderLayout.CENTER);
            JButton today = Btn.ghost("Hari ini");
            today.addActionListener(e -> { setDate(LocalDate.now()); popup.setVisible(false); });
            add(today, BorderLayout.SOUTH);
            fill();
        }

        private JButton nav(String s, int months) {
            JButton b = Btn.ghost(s);
            b.setBorder(BorderFactory.createEmptyBorder(3, 8, 3, 8));
            b.addActionListener(e -> { ym = ym.plusMonths(months); fill(); });
            return b;
        }

        private void fill() {
            title.setText(Fmt.bulan(ym.getMonthValue()) + " " + ym.getYear());
            grid.removeAll();
            for (String d : new String[]{"Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min"}) {
                JLabel l = Theme.label(d, Font.BOLD, 10.5f, Theme.MUTED);
                l.setHorizontalAlignment(SwingConstants.CENTER);
                grid.add(l);
            }
            int offset = ym.atDay(1).getDayOfWeek().getValue() - DayOfWeek.MONDAY.getValue();
            for (int i = 0; i < offset; i++) grid.add(new JLabel());
            LocalDate sel = getDate(), now = LocalDate.now();
            for (int d = 1; d <= ym.lengthOfMonth(); d++) {
                LocalDate date = ym.atDay(d);
                JLabel l = new JLabel(String.valueOf(d), SwingConstants.CENTER);
                l.setFont(Theme.font(Font.PLAIN, 12));
                l.setOpaque(true);
                l.setPreferredSize(new Dimension(34, 28));
                boolean isSel = date.equals(sel);
                l.setBackground(isSel ? Theme.ACCENT : Color.WHITE);
                l.setForeground(isSel ? Color.WHITE : date.equals(now) ? Theme.ACCENT : date.getDayOfWeek() == DayOfWeek.SUNDAY ? Theme.BAD : Theme.TEXT);
                if (date.equals(now) && !isSel) l.setBorder(BorderFactory.createLineBorder(Theme.ACCENT_SOFT));
                l.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                l.addMouseListener(new MouseAdapter() {
                    @Override public void mouseClicked(MouseEvent e) { setDate(date); popup.setVisible(false); }
                    @Override public void mouseEntered(MouseEvent e) { if (!isSel) l.setBackground(Theme.ACCENT_SOFT); }
                    @Override public void mouseExited(MouseEvent e) { if (!isSel) l.setBackground(Color.WHITE); }
                });
                grid.add(l);
            }
            grid.revalidate(); grid.repaint();
            popup.pack();
        }
    }

    private static final class CalIcon implements Icon {
        public int getIconWidth() { return 20; }
        public int getIconHeight() { return 20; }
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Theme.MUTED);
            g2.drawRoundRect(x + 2, y + 4, 15, 13, 3, 3);
            g2.fillRect(x + 2, y + 4, 16, 4);
            g2.fillRect(x + 6, y + 1, 2, 5);
            g2.fillRect(x + 12, y + 1, 2, 5);
            for (int i = 0; i < 3; i++) g2.fillRect(x + 5 + i * 4, y + 11, 2, 2);
            g2.dispose();
        }
    }
}
