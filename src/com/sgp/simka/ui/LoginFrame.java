package com.sgp.simka.ui;

import com.sgp.simka.dao.ResignDao;
import com.sgp.simka.model.User;
import com.sgp.simka.service.AuthService;
import com.sgp.simka.util.Session;

import javax.swing.*;
import java.awt.*;

public final class LoginFrame extends JFrame {
    private final JTextField username = Theme.field(20);
    private final JPasswordField password = Theme.password(20);
    private final JLabel error = Theme.label(" ", Font.PLAIN, 12.5f, Theme.BAD);

    public LoginFrame() {
        super("Masuk - SIMKA SGP");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(920, 560);
        setResizable(false);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new GridLayout(1, 2));
        root.add(brandPanel());
        root.add(formPanel());
        setContentPane(root);
    }

    private JComponent brandPanel() {
        JPanel p = new JPanel(null) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new GradientPaint(0, 0, Theme.NAVY, getWidth(), getHeight(), new Color(0x1E3A8A)));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(new Color(255, 255, 255, 14));
                g2.fillOval(-120, getHeight() - 260, 380, 380);
                g2.fillOval(getWidth() - 200, -100, 320, 320);
                g2.setColor(new Color(0x3B82F6));
                g2.fillRoundRect(48, 70, 44, 6, 6, 6);
                g2.dispose();
            }
        };

        JLabel logo = new JLabel();
        java.net.URL logoUrl = getClass().getResource("/com/sgp/simka/assets/logo-sgp.png");
        if (logoUrl != null) {
            ImageIcon original = new ImageIcon(logoUrl);
            Image scaled = original.getImage().getScaledInstance(88, 85, Image.SCALE_SMOOTH);
            logo.setIcon(new ImageIcon(scaled));
        }
        logo.setBounds(48, 100, 88, 85);

        JLabel t = Theme.label("SIMKA SGP", Font.BOLD, 38, Color.WHITE);
        t.setBounds(150, 112, 380, 50);

        JLabel s = new JLabel("<html>Sistem Informasi Manajemen<br>Data Karyawan</html>");
        s.setFont(Theme.font(Font.PLAIN, 17));
        s.setForeground(new Color(0xBFDBFE));
        s.setBounds(150, 166, 380, 54);

        JLabel d = new JLabel("<html>Data karyawan, cuti, mutasi, resign<br>dan penggajian dalam satu aplikasi.</html>");
        d.setFont(Theme.font(Font.PLAIN, 13));
        d.setForeground(new Color(0x94A3B8));
        d.setBounds(48, 270, 430, 48);

        JLabel f = Theme.label("PT SGP Elektronik Indonesia", Font.BOLD, 13, new Color(0x94A3B8));
        f.setBounds(48, 470, 380, 20);

        p.add(logo);
        p.add(t);
        p.add(s);
        p.add(d);
        p.add(f);
        return p;
    }

    private JComponent formPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(Color.WHITE);
        JPanel box = new JPanel();
        box.setOpaque(false);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.setPreferredSize(new Dimension(340, 330));

        box.add(left(Theme.label("Selamat datang", Font.BOLD, 26, Theme.TEXT)));
        box.add(left(Theme.label("Masuk untuk melanjutkan", Font.PLAIN, 13.5f, Theme.MUTED)));
        box.add(Box.createVerticalStrut(26));
        box.add(left(Theme.label("USERNAME", Font.BOLD, 11, Theme.MUTED)));
        box.add(Box.createVerticalStrut(5));
        box.add(left(username));
        box.add(Box.createVerticalStrut(14));
        box.add(left(Theme.label("PASSWORD", Font.BOLD, 11, Theme.MUTED)));
        box.add(Box.createVerticalStrut(5));
        box.add(left(password));
        JCheckBox show = new JCheckBox("Tampilkan password");
        show.setOpaque(false); show.setFont(Theme.font(Font.PLAIN, 12)); show.setForeground(Theme.MUTED);
        char echo = password.getEchoChar();
        show.addActionListener(e -> password.setEchoChar(show.isSelected() ? (char) 0 : echo));
        box.add(Box.createVerticalStrut(6));
        box.add(left(show));
        box.add(Box.createVerticalStrut(6));
        box.add(left(error));
        box.add(Box.createVerticalStrut(8));
        Btn masuk = Btn.primary("Masuk");
        masuk.setFont(Theme.font(Font.BOLD, 14));
        masuk.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        masuk.addActionListener(e -> login());
        box.add(left(masuk));
        getRootPane().setDefaultButton(masuk);
        p.add(box);
        return p;
    }

    private static JComponent left(JComponent c) {
        c.setAlignmentX(LEFT_ALIGNMENT);
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, c.getPreferredSize().height));
        return c;
    }

    private void login() {
        try {
            User u = AuthService.login(username.getText(), new String(password.getPassword()));
            ResignDao.terapkanJatuhTempo();
            dispose();
            new MainFrame().setVisible(true);
        } catch (RuntimeException e) {
            String m = Msg.userMessage(e);
            if (m == null) { e.printStackTrace(); m = "Terjadi kesalahan: " + e; }
            error.setText("<html>" + m + "</html>");
            password.setText("");
            password.requestFocusInWindow();
            Session.end();
        }
    }
}
