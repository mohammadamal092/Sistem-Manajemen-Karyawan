package com.sgp.simka.config;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.Properties;

/** Membaca konfigurasi dari config/app.properties (path bisa diganti dengan -Dsimka.config=...). */
public final class AppConfig {
    private static final Properties P = new Properties();
    private static final Path FILE = Path.of(System.getProperty("simka.config", "config/app.properties"));

    static {
        try (InputStream in = new FileInputStream(FILE.toFile())) {
            P.load(in);
        } catch (IOException e) {
            System.err.println("Peringatan: " + FILE.toAbsolutePath() + " tidak ditemukan, memakai nilai bawaan.");
        }
    }

    private AppConfig() {}

    public static Path file() { return FILE.toAbsolutePath(); }

    public static String dbUrl() {
        return P.getProperty("db.url", "jdbc:mysql://localhost:3306/simka_sgp?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Jakarta");
    }
    public static String dbUser() { return P.getProperty("db.user", "root"); }
    public static String dbPassword() {
        String env = System.getenv("SIMKA_DB_PASSWORD");
        return env != null ? env : P.getProperty("db.password", "");
    }
}
