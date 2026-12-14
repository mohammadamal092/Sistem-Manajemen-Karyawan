package com.sgp.simka;

import com.sgp.simka.service.AuthService;
import com.sgp.simka.ui.*;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** Mengambil tangkapan layar tiap halaman (butuh display, mis. xvfb-run). */
public class UiShot {
    static Robot robot;
    static File dir = new File("shots");

    static void snap(Window w, String name) throws Exception {
        Thread.sleep(500);
        Rectangle r = w.getBounds();
        BufferedImage img = robot.createScreenCapture(r);
        ImageIO.write(img, "png", new File(dir, name + ".png"));
        System.out.println("shot " + name + " " + r.width + "x" + r.height);
    }

    static AbstractButton find(Container c, String text) {
        for (Component k : c.getComponents()) {
            if (k instanceof AbstractButton b && text.equals(b.getText())) return b;
            if (k instanceof Container cc) { AbstractButton r = find(cc, text); if (r != null) return r; }
        }
        return null;
    }

    /** Klik tombol yang memunculkan dialog modal, ambil gambar dialog, lalu tutup. */
    static void dialogShot(Window owner, String button, String name) throws Exception {
        AbstractButton b = find((Container) ((RootPaneContainer) owner).getContentPane(), button);
        if (b == null) { System.out.println("tombol tidak ditemukan: " + button); return; }
        new javax.swing.Timer(900, e -> {
            for (Window w : Window.getWindows()) if (w instanceof JDialog d && d.isShowing()) {
                try { snap(d, name); } catch (Exception ex) { ex.printStackTrace(); }
                d.dispose();
            }
        }) {{ setRepeats(false); start(); }};
        SwingUtilities.invokeAndWait(b::doClick);
    }

    public static void main(String[] a) throws Exception {
        dir.mkdirs();
        robot = new Robot();
        String user = a.length > 0 ? a[0] : "aaa";
        SwingUtilities.invokeAndWait(Theme::install);
        LoginFrame lf = new LoginFrame();
        SwingUtilities.invokeAndWait(() -> lf.setVisible(true));
        snap(lf, "00_login");
        SwingUtilities.invokeAndWait(lf::dispose);

        AuthService.login(user, a.length > 1 ? a[1] : "aaa");
        MainFrame[] mf = new MainFrame[1];
        SwingUtilities.invokeAndWait(() -> { mf[0] = new MainFrame(); mf[0].setVisible(true); });
        MainFrame f = mf[0];
        List<String> pages = new ArrayList<>(List.of(a.length > 2 ? a[2].split(",") : new String[]{"dashboard", "karyawan", "departemen", "jabatan", "absensi", "cuti", "mutasi", "resign", "gaji", "user", "audit"}));
        int i = 1;
        for (String p : pages) {
            SwingUtilities.invokeAndWait(() -> f.go(p));
            snap(f, String.format("%02d_%s", i++, p));
        }
        if (a.length > 3) {
            for (String spec : a[3].split(";")) {   // halaman|tombol|nama
                String[] s = spec.split("\\|");
                SwingUtilities.invokeAndWait(() -> f.go(s[0]));
                dialogShot(f, s[1], s[2]);
            }
        }
        System.exit(0);
    }
}
