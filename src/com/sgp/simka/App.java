package com.sgp.simka;

import com.sgp.simka.config.AppConfig;
import com.sgp.simka.config.Db;
import com.sgp.simka.ui.LoginFrame;
import com.sgp.simka.ui.Msg;
import com.sgp.simka.ui.Theme;

import javax.swing.*;

/** Titik masuk aplikasi. */
public final class App {
    private App() {}

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Theme.install();
            Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
                e.printStackTrace();
                Msg.error(null, "Terjadi kesalahan tak terduga:\n" + e);
            });
            try {
                Db.ping();
            } catch (RuntimeException e) {
                Msg.error(null, e.getMessage() + "\n\nPeriksa pengaturan di:\n" + AppConfig.file());
                System.exit(1);
            }
            new LoginFrame().setVisible(true);
        });
    }
}
