package com.sgp.simka.ui;

import com.sgp.simka.dao.CutiDao;
import com.sgp.simka.dao.KaryawanDao;
import com.sgp.simka.dao.StatDao;
import com.sgp.simka.model.Karyawan;
import com.sgp.simka.util.Fmt;
import com.sgp.simka.util.Session;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.Period;
import java.util.List;

public final class DashboardPage extends JPanel implements Page {
    private final Navigator nav;

    public DashboardPage(Navigator nav) {
        super(new BorderLayout());
        this.nav = nav;
        setBackground(Theme.BG);
    }

    @Override public void onShow() {
        removeAll();
        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false);
        content.setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));

        JPanel head = new JPanel(new BorderLayout(0, 2));
        head.setOpaque(false);
        head.setAlignmentX(LEFT_ALIGNMENT);
        head.add(Theme.label("Halo, " + Session.user().nama().split(" ")[0], Font.BOLD, 24, Theme.TEXT), BorderLayout.NORTH);
        head.add(Theme.label(LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy", Fmt.ID)), Font.PLAIN, 13, Theme.MUTED), BorderLayout.CENTER);
        head.setMaximumSize(new Dimension(Integer.MAX_VALUE, head.getPreferredSize().height));
        content.add(head);
        content.add(Box.createVerticalStrut(18));
        try {
            if (Session.isAdmin()) admin(content); else karyawan(content);
        } catch (RuntimeException e) {
            String m = Msg.userMessage(e);
            content.add(Theme.label(m != null ? m : e.toString(), Font.PLAIN, 13, Theme.BAD));
        }
        add(Theme.scroll(content), BorderLayout.CENTER);
        ((JScrollPane) getComponent(0)).getViewport().setBackground(Theme.BG);
        revalidate();
        repaint();
    }

    private void admin(JPanel c) {
        JPanel stats = new JPanel(new GridLayout(1, 4, 16, 0));
        stats.setOpaque(false);
        stats.setAlignmentX(LEFT_ALIGNMENT);
        stats.setMaximumSize(new Dimension(Integer.MAX_VALUE, 110));
        stats.add(stat("Karyawan Aktif", StatDao.karyawanAktif(), "+" + StatDao.karyawanBaru30Hari() + " dalam 30 hari", Theme.ACCENT, "karyawan"));
        stats.add(stat("Cuti Menunggu", StatDao.cutiMenunggu(), "perlu persetujuan", Theme.WARN, "cuti"));
        stats.add(stat("Resign Menunggu", StatDao.resignMenunggu(), "perlu persetujuan", Theme.BAD, "resign"));
        stats.add(stat("Sedang Cuti Hari Ini", StatDao.sedangCutiHariIni(), "cuti disetujui", new Color(0x7C3AED), "cuti"));
        c.add(stats);
        c.add(Box.createVerticalStrut(16));

        JPanel row = new JPanel(new GridLayout(1, 2, 16, 0));
        row.setOpaque(false);
        row.setAlignmentX(LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 420));

        Card chart = new Card(new BorderLayout(0, 12));
        chart.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        chart.add(Theme.label("Karyawan Aktif per Line No", Font.BOLD, 15, Theme.TEXT), BorderLayout.NORTH);
        chart.add(new BarChart(StatDao.perDepartemen()), BorderLayout.CENTER);
        row.add(chart);

        Card wait = new Card(new BorderLayout(0, 8));
        wait.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        wait.add(Theme.label("Menunggu Persetujuan", Font.BOLD, 15, Theme.TEXT), BorderLayout.NORTH);
        JPanel list = new JPanel();
        list.setOpaque(false);
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        List<Object[]> w = StatDao.menunggu();
        if (w.isEmpty()) list.add(Theme.label("Tidak ada pengajuan yang menunggu.", Font.PLAIN, 13, Theme.MUTED));
        for (Object[] r : w) {
            JPanel it = new JPanel(new BorderLayout(10, 0));
            it.setOpaque(false);
            it.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
            it.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER));
            JLabel tag = Theme.label(String.valueOf(r[0]), Font.BOLD, 11, "Cuti".equals(r[0]) ? Theme.WARN : Theme.BAD);
            tag.setPreferredSize(new Dimension(48, 20));
            JPanel mid = new JPanel(new GridLayout(2, 1));
            mid.setOpaque(false);
            mid.add(Theme.label(String.valueOf(r[2]), Font.BOLD, 13, Theme.TEXT));
            mid.add(Theme.label(r[1] + " · " + Cells.text(r[3]), Font.PLAIN, 11.5f, Theme.MUTED));
            it.add(tag, BorderLayout.WEST);
            it.add(mid, BorderLayout.CENTER);
            it.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            String target = "Cuti".equals(r[0]) ? "cuti" : "resign";
            it.addMouseListener(new MouseAdapter() { @Override public void mouseClicked(MouseEvent e) { nav.go(target); } });
            list.add(it);
        }
        wait.add(list, BorderLayout.CENTER);
        row.add(wait);
        c.add(row);
        c.add(Box.createVerticalStrut(16));

        Card tipe = new Card(new BorderLayout(0, 10));
        tipe.setAlignmentX(LEFT_ALIGNMENT);
        tipe.setMaximumSize(new Dimension(Integer.MAX_VALUE, 110));
        tipe.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
        tipe.add(Theme.label("Status Kepegawaian", Font.BOLD, 15, Theme.TEXT), BorderLayout.NORTH);
        JPanel chips = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        chips.setOpaque(false);
        for (Object[] r : StatDao.perTipe()) {
            JLabel l = Theme.label(r[0] + "  " + r[1], Font.BOLD, 12, Theme.ACCENT_DARK);
            l.setOpaque(true); l.setBackground(Theme.ACCENT_SOFT);
            l.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
            chips.add(l);
        }
        tipe.add(chips, BorderLayout.CENTER);
        c.add(tipe);
    }

    private void karyawan(JPanel c) {
        Karyawan k = KaryawanDao.find(Session.idKaryawan());
        Card profil = new Card(new BorderLayout(22, 0));
        profil.setAlignmentX(LEFT_ALIGNMENT);
        profil.setMaximumSize(new Dimension(Integer.MAX_VALUE, 250));
        profil.setBorder(BorderFactory.createEmptyBorder(20, 22, 20, 22));
        PhotoView pv = new PhotoView(120, 150, 18);
        pv.setData(k.foto(), k.nama());
        profil.add(pv, BorderLayout.WEST);
        Form f = new Form(3);
        f.addWide("Nama", Theme.label(k.nama(), Font.BOLD, 18, Theme.TEXT));
        f.info("Jabatan", k.namaJabatan()).info("Line No", k.namaDepartemen()).info("ID Karyawan", k.id());
        Period p = Period.between(k.tanggalMasuk(), LocalDate.now());
        f.info("Status Pegawai", k.tipe()).info("Bergabung", Fmt.tanggal(k.tanggalMasuk()))
                .info("Masa Kerja", p.getYears() + " tahun " + p.getMonths() + " bulan");
        f.info("Email", k.email()).info("Telepon", k.telepon());
        profil.add(f, BorderLayout.CENTER);
        c.add(profil);
        c.add(Box.createVerticalStrut(16));

        c.add(Theme.label("Saldo Cuti " + LocalDate.now().getYear(), Font.BOLD, 15, Theme.TEXT));
        c.add(Box.createVerticalStrut(10));
        JPanel saldo = new JPanel(new GridLayout(1, 0, 16, 0));
        saldo.setOpaque(false);
        saldo.setAlignmentX(LEFT_ALIGNMENT);
        saldo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 100));
        for (Object[] r : CutiDao.saldo(k.id(), LocalDate.now().getYear())) {
            Number jatah = (Number) r[1];
            long pakai = ((Number) r[2]).longValue();
            saldo.add(stat(String.valueOf(r[0]), jatah == null ? pakai : Math.max(0, jatah.longValue() - pakai),
                    jatah == null ? "hari terpakai (tanpa batas)" : "sisa dari " + jatah + " hari", Theme.ACCENT, "cuti"));
        }
        c.add(saldo);
        c.add(Box.createVerticalStrut(16));
        JPanel quick = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        quick.setOpaque(false);
        quick.setAlignmentX(LEFT_ALIGNMENT);
        Btn b1 = Btn.primary("Ajukan Cuti"); b1.addActionListener(e -> nav.go("cuti"));
        Btn b2 = Btn.secondary("Slip Gaji Saya"); b2.addActionListener(e -> nav.go("gaji"));
        quick.add(b1); quick.add(Box.createHorizontalStrut(10)); quick.add(b2);
        c.add(quick);
    }

    private Card stat(String label, long value, String hint, Color color, String target) {
        Card card = new Card(new BorderLayout(0, 2));
        card.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 16));
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        card.add(Theme.label(label.toUpperCase(), Font.BOLD, 10.5f, Theme.MUTED), BorderLayout.NORTH);
        card.add(Theme.label(String.valueOf(value), Font.BOLD, 30, color), BorderLayout.CENTER);
        card.add(Theme.label(hint, Font.PLAIN, 11.5f, Theme.MUTED), BorderLayout.SOUTH);
        card.addMouseListener(new MouseAdapter() { @Override public void mouseClicked(MouseEvent e) { nav.go(target); } });
        return card;
    }

    /** Diagram batang horizontal sederhana. */
    private static final class BarChart extends JComponent {
        private final List<Object[]> data;
        BarChart(List<Object[]> data) {
            this.data = data;
            setPreferredSize(new Dimension(300, Math.max(60, data.size() * 36)));
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            long max = data.stream().mapToLong(r -> ((Number) r[1]).longValue()).max().orElse(1);
            int labelW = 150, y = 4;
            g2.setFont(Theme.font(Font.PLAIN, 12.5f));
            FontMetrics fm = g2.getFontMetrics();
            if (data.isEmpty()) { g2.setColor(Theme.MUTED); g2.drawString("Belum ada data.", 0, 20); }
            for (Object[] r : data) {
                long v = ((Number) r[1]).longValue();
                g2.setColor(Theme.TEXT);
                String name = String.valueOf(r[0]);
                while (fm.stringWidth(name) > labelW - 10 && name.length() > 3) name = name.substring(0, name.length() - 2);
                g2.drawString(name.equals(r[0]) ? name : name + "…", 0, y + 17);
                int trackW = getWidth() - labelW - 36;
                g2.setColor(new Color(0xF1F5F9));
                g2.fillRoundRect(labelW, y + 4, trackW, 16, 16, 16);
                g2.setColor(Theme.ACCENT);
                g2.fillRoundRect(labelW, y + 4, (int) Math.max(16, trackW * v / (double) max), 16, 16, 16);
                g2.setColor(Theme.MUTED);
                g2.drawString(String.valueOf(v), labelW + trackW + 10, y + 17);
                y += 36;
            }
            g2.dispose();
        }
    }
}
