package com.sgp.simka.config;

import java.sql.SQLException;

/** Error database yang sudah diterjemahkan ke pesan yang bisa dibaca pengguna. */
public class DataAccessException extends RuntimeException {
    public DataAccessException(String message, SQLException cause) { super(message, cause); }

    public static DataAccessException from(SQLException e) {
        String msg = switch (e.getErrorCode()) {
            case 1062 -> "Data sudah ada (duplikat). Periksa kolom yang harus unik, mis. ID, NIP, username atau nomor.";
            case 1451 -> "Data tidak dapat dihapus/diubah karena masih dipakai oleh data lain.";
            case 1452 -> "Data rujukan (mis. departemen/jabatan/karyawan) tidak ditemukan.";
            case 3819, 4025 -> "Nilai yang diisi tidak memenuhi aturan data (mis. tanggal akhir lebih awal dari tanggal mulai).";
            case 1045 -> "Username/password database salah. Periksa config/app.properties.";
            case 1049 -> "Database belum dibuat. Jalankan database/schema.sql terlebih dahulu.";
            default -> e.getSQLState() != null && e.getSQLState().startsWith("08")
                    ? "Tidak dapat terhubung ke server database. Pastikan MySQL/MariaDB berjalan."
                    : "Terjadi kesalahan database: " + e.getMessage();
        };
        return new DataAccessException(msg, e);
    }
}
