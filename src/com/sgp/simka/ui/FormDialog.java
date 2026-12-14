package com.sgp.simka.ui;

import com.sgp.simka.config.DataAccessException;
import com.sgp.simka.util.ValidationException;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.List;

/**
 * Kerangka dialog form modal: judul, isi (Form), pesan error inline, tombol Batal/Simpan.
 * Subclass mengisi build() dan save(); save() cukup melempar ValidationException bila input salah.
 */
public abstract class FormDialog extends JDialog {
    protected final Form form;
    private final JLabel error = Theme.label(" ", Font.PLAIN, 12.5f, Theme.BAD);
    private final String subtitle, saveLabel;
    private boolean saved;
    private boolean closable = true;

    protected FormDialog(Component owner, String title, String subtitle, String saveLabel, int cols) {
        super(owner == null ? null : SwingUtilities.getWindowAncestor(owner), title, ModalityType.APPLICATION_MODAL);
        this.subtitle = subtitle;
        this.saveLabel = saveLabel;
        this.form = new Form(cols);
    }

    protected abstract void build(Form f);

    /** Dipanggil saat tombol simpan ditekan. */
    protected void save() { }

    /** Komponen tambahan di sisi kiri (mis. foto). */
    protected JComponent leftPanel() { return null; }

    /** Tombol tambahan di bar bawah (mis. Setujui/Tolak). */
    protected List<JButton> extraButtons() { return List.of(); }

    protected void lockClose() { closable = false; }

    /** Jalankan aksi lalu tutup dialog bila sukses; error ditampilkan inline. */
    protected void act(Runnable r) {
        try {
            r.run();
            saved = true;
            dispose();
        } catch (RuntimeException e) {
            String m = Msg.userMessage(e);
            if (m == null) { e.printStackTrace(); m = "Terjadi kesalahan tak terduga: " + e; }
            showError(m);
        }
    }

    protected void showError(String m) {
        error.setText("<html><body style='width:420px'>" + m.replace("\n", "<br>").replace("<", "&lt;").replace("&lt;br>", "<br>") + "</body></html>");
        pack();
    }

    public boolean open() {
        build(form);
        JPanel root = new JPanel(new BorderLayout(0, 0));
        root.setBackground(Color.WHITE);

        JPanel head = new JPanel(new BorderLayout(0, 3));
        head.setOpaque(false);
        head.setBorder(BorderFactory.createEmptyBorder(22, 26, 12, 26));
        head.add(Theme.label(getTitle(), Font.BOLD, 18, Theme.TEXT), BorderLayout.NORTH);
        if (subtitle != null) head.add(Theme.label(subtitle, Font.PLAIN, 12.5f, Theme.MUTED), BorderLayout.CENTER);
        root.add(head, BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(22, 0));
        body.setOpaque(false);
        body.setBorder(BorderFactory.createEmptyBorder(6, 26, 4, 26));
        JComponent left = leftPanel();
        if (left != null) body.add(left, BorderLayout.WEST);
        body.add(form, BorderLayout.CENTER);
        JScrollPane sp = Theme.scroll(body);
        sp.getViewport().setBackground(Color.WHITE);
        sp.setBorder(null);
        root.add(sp, BorderLayout.CENTER);

        JPanel foot = new JPanel(new BorderLayout());
        foot.setBackground(new Color(0xF8FAFC));
        foot.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(12, 26, 12, 26)));
        foot.add(error, BorderLayout.CENTER);
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        Btn batal = Btn.secondary(saveLabel == null ? "Tutup" : "Batal");
        batal.addActionListener(e -> cancel());
        btns.add(batal);
        for (JButton b : extraButtons()) btns.add(b);
        if (saveLabel != null) {
            Btn simpan = Btn.primary(saveLabel);
            simpan.addActionListener(e -> act(this::save));
            btns.add(simpan);
            getRootPane().setDefaultButton(simpan);
        }
        foot.add(btns, BorderLayout.EAST);
        root.add(foot, BorderLayout.SOUTH);

        setContentPane(root);
        getRootPane().registerKeyboardAction(e -> cancel(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() { @Override public void windowClosing(WindowEvent e) { cancel(); } });
        pack();
        Dimension d = getSize();
        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        setSize(Math.max(d.width, 460), Math.min(d.height, screen.height - 80));
        setLocationRelativeTo(getOwner());
        setVisible(true);
        return saved;
    }

    private void cancel() { if (closable) dispose(); }
}
