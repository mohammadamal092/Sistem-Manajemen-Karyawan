package com.sgp.simka.ui;

import com.sgp.simka.model.User;
import com.sgp.simka.service.AuthService;
import com.sgp.simka.util.Session;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

public final class MainFrame extends JFrame implements Navigator {
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final Map<String, JComponent> pages = new LinkedHashMap<>();
    private final Map<String, Supplier<JComponent>> factories = new LinkedHashMap<>();
    private final Map<String, NavButton> navButtons = new LinkedHashMap<>();
    private String current;

    public MainFrame() {
        super("SIMKA SGP - PT SGP Elektronik Indonesia");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1180, 700));
        setSize(1360, 800);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.add(sidebar(), BorderLayout.WEST);
        content.setBackground(Theme.BG);
        root.add(content, BorderLayout.CENTER);
        setContentPane(root);
        go("dashboard");
    }

    private JComponent sidebar() {
        JPanel side = new JPanel(new BorderLayout());
        side.setBackground(Theme.NAVY);
        side.setPreferredSize(new Dimension(248, 10));

        JPanel brand = new JPanel(new BorderLayout(11, 0));
        brand.setOpaque(false);
        brand.setBorder(BorderFactory.createEmptyBorder(22, 18, 18, 14));

        JLabel logo = new JLabel();
        java.net.URL logoUrl = getClass().getResource("/com/sgp/simka/assets/logo-sgp.png");
        if (logoUrl != null) {
            ImageIcon original = new ImageIcon(logoUrl);
            Image scaled = original.getImage().getScaledInstance(48, 47, Image.SCALE_SMOOTH);
            logo.setIcon(new ImageIcon(scaled));
        }
        JPanel brandText = new JPanel(new GridLayout(2, 1, 0, 3));
        brandText.setOpaque(false);
        brandText.add(Theme.label("SIMKA SGP", Font.BOLD, 21, Color.WHITE));
        brandText.add(Theme.label("PT SGP Elektronik Indonesia", Font.PLAIN, 10.5f, new Color(0x94A3B8)));
        brand.add(logo, BorderLayout.WEST);
        brand.add(brandText, BorderLayout.CENTER);
        side.add(brand, BorderLayout.NORTH);

        JPanel nav = new JPanel();
        nav.setOpaque(false);
        nav.setLayout(new BoxLayout(nav, BoxLayout.Y_AXIS));
        nav.setBorder(BorderFactory.createEmptyBorder(4, 12, 4, 12));

        boolean admin = Session.isAdmin();
        item(nav, "dashboard", "Dashboard", () -> new DashboardPage(this));
        if (admin) {
            section(nav, "DATA MASTER");
            item(nav, "karyawan", "Karyawan", KaryawanPage::new);
            item(nav, "line_no", "Line No", DepartemenPage::new);
            item(nav, "jabatan", "Jabatan", JabatanPage::new);
            section(nav, "KEPEGAWAIAN");
            item(nav, "absensi", "Absensi", AbsensiPage::new);
            item(nav, "cuti", "Cuti", () -> new CutiPage(false));
            item(nav, "mutasi", "Mutasi", MutasiPage::new);
            item(nav, "resign", "Resign", () -> new ResignPage(false));
            item(nav, "gaji", "Penggajian", () -> new GajiPage(false));
            if (Session.isSuperAdmin()) {
                section(nav, "SISTEM");
                item(nav, "user", "Akun Pengguna", UserPage::new);
                item(nav, "audit", "Log Aktivitas", AuditPage::new);
            }
        } else {
            section(nav, "LAYANAN SAYA");
            item(nav, "cuti", "Cuti Saya", () -> new CutiPage(true));
            item(nav, "resign", "Pengajuan Resign", () -> new ResignPage(true));
            item(nav, "gaji", "Slip Gaji", () -> new GajiPage(true));
        }
        JScrollPane sp = new JScrollPane(nav);
        sp.setUI(new javax.swing.plaf.basic.BasicScrollPaneUI());
        sp.setBorder(null);
        sp.setViewportBorder(null);
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.getVerticalScrollBar().setUnitIncrement(14);
        side.add(sp, BorderLayout.CENTER);
        side.add(userBox(), BorderLayout.SOUTH);
        return side;
    }

    private void section(JPanel nav, String text) {
        JLabel l = Theme.label(text, Font.BOLD, 10.5f, new Color(0x64748B));
        l.setBorder(BorderFactory.createEmptyBorder(16, 12, 6, 0));
        l.setAlignmentX(LEFT_ALIGNMENT);
        nav.add(l);
    }

    private void item(JPanel nav, String id, String label, Supplier<JComponent> factory) {
        factories.put(id, factory);
        NavButton b = new NavButton(label);
        b.addActionListener(e -> go(id));
        navButtons.put(id, b);
        b.setAlignmentX(LEFT_ALIGNMENT);
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        nav.add(b);
        nav.add(Box.createVerticalStrut(2));
    }

    private JComponent userBox() {
        User u = Session.user();
        JPanel box = new JPanel(new BorderLayout(0, 10));
        box.setBackground(Theme.NAVY_2);
        box.setBorder(BorderFactory.createEmptyBorder(14, 18, 16, 18));
        PhotoView av = new PhotoView(38, 38, 38);
        av.setData(null, u.nama());
        JPanel info = new JPanel(new GridLayout(2, 1));
        info.setOpaque(false);
        info.add(Theme.label(u.nama(), Font.BOLD, 13, Color.WHITE));
        info.add(Theme.label(u.level().label(), Font.PLAIN, 11.5f, new Color(0x94A3B8)));
        JPanel top = new JPanel(new BorderLayout(10, 0));
        top.setOpaque(false);
        top.add(av, BorderLayout.WEST);
        top.add(info, BorderLayout.CENTER);
        JPanel btns = new JPanel(new GridLayout(1, 2, 8, 0));
        btns.setOpaque(false);
        Btn pw = Btn.dark("Password"), out = Btn.dark("Keluar");
        pw.addActionListener(e -> new ChangePasswordDialog(this, false).open());
        out.addActionListener(e -> logout());
        for (Btn b : new Btn[]{pw, out}) { b.setBorder(BorderFactory.createEmptyBorder(7, 8, 7, 8)); btns.add(b); }
        box.add(top, BorderLayout.NORTH);
        box.add(btns, BorderLayout.SOUTH);
        return box;
    }

    private void logout() {
        if (!Msg.confirm(this, "Keluar dari aplikasi?")) return;
        AuthService.logout();
        dispose();
        new LoginFrame().setVisible(true);
    }

    @Override public void go(String id) {
        if (!factories.containsKey(id)) return;
        JComponent page = pages.computeIfAbsent(id, k -> {
            JComponent p = factories.get(k).get();
            content.add(p, k);
            return p;
        });
        current = id;
        cards.show(content, id);
        navButtons.forEach((k, b) -> b.setSelected(k.equals(id)));
        if (page instanceof Page p) p.onShow();
    }

    /** Tombol menu samping dengan penanda aktif. */
    private static final class NavButton extends JButton {
        private boolean hover, active;

        NavButton(String text) {
            super(text);
            setContentAreaFilled(false); setBorderPainted(false); setFocusPainted(false); setOpaque(false);
            setHorizontalAlignment(LEFT);
            setFont(Theme.font(Font.PLAIN, 13.5f));
            setBorder(BorderFactory.createEmptyBorder(0, 16, 0, 10));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
            });
        }

        @Override public void setSelected(boolean b) { active = b; repaint(); }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (active || hover) {
                g2.setColor(active ? Theme.NAVY_2 : new Color(0x16, 0x21, 0x3A));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            }
            if (active) { g2.setColor(Theme.ACCENT); g2.fillRoundRect(0, 8, 4, getHeight() - 16, 4, 4); }
            g2.dispose();
            setForeground(active ? Color.WHITE : Theme.NAVY_TEXT);
            setFont(Theme.font(active ? Font.BOLD : Font.PLAIN, 13.5f));
            super.paintComponent(g);
        }
    }
}
