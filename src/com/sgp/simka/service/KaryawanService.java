package com.sgp.simka.service;

import com.sgp.simka.config.DataAccessException;
import com.sgp.simka.dao.AuditDao;
import com.sgp.simka.dao.KaryawanDao;
import com.sgp.simka.model.Karyawan;
import com.sgp.simka.util.Akses;
import com.sgp.simka.util.ValidationException;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.Period;

public final class KaryawanService {
    private KaryawanService() {}

    public static void simpan(Karyawan k, boolean baru) {
        Akses.wajibAdmin();
        validasi(k, baru);
        if (baru) {
            if (KaryawanDao.exists(k.id())) throw new ValidationException("ID Karyawan '" + k.id() + "' sudah dipakai.");
            KaryawanDao.insert(k);
        } else {
            KaryawanDao.update(k);
        }
        AuditDao.log(baru ? "TAMBAH" : "UBAH", "karyawan", k.id() + " - " + k.nama());
    }

    public static void hapus(String id) {
        Akses.wajibAdmin();
        try {
            KaryawanDao.delete(id);
            AuditDao.log("HAPUS", "karyawan", id);
        } catch (DataAccessException e) {
            throw new ValidationException("Karyawan ini memiliki riwayat (cuti/gaji/mutasi/resign) sehingga tidak dapat dihapus.\n"
                    + "Ubah Status Kerja menjadi 'Resign' untuk menonaktifkannya.");
        }
    }

    private static void validasi(Karyawan k, boolean baru) {
        if (k.id() == null || !k.id().matches("[A-Za-z0-9 ._/-]{1,20}"))
            throw new ValidationException("ID Karyawan wajib diisi (maks. 20 karakter: huruf, angka, spasi, . _ / -).");
        if (k.nama() == null || k.nama().isBlank()) throw new ValidationException("Nama karyawan wajib diisi.");
        if (k.jenisKelamin() == null) throw new ValidationException("Pilih jenis kelamin.");
        if (k.tanggalMasuk() == null) throw new ValidationException("Tanggal masuk wajib diisi (format dd/MM/yyyy).");
        if (k.tanggalMasuk().isAfter(LocalDate.now().plusYears(1))) throw new ValidationException("Tanggal masuk tidak wajar.");
        if (k.tanggalLahir() != null) {
            int umur = Period.between(k.tanggalLahir(), LocalDate.now()).getYears();
            if (umur < 15 || umur > 80) throw new ValidationException("Tanggal lahir tidak wajar (umur " + umur + " tahun).");
        }
        if (k.email() != null && !k.email().matches("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$")) throw new ValidationException("Format email tidak valid.");
        if (k.telepon() != null && !k.telepon().matches("[0-9+\\- ]{8,20}")) throw new ValidationException("No. telepon tidak valid (8-20 digit).");
        if (k.nip() != null && KaryawanDao.nipDipakai(k.nip(), baru ? null : k.id())) throw new ValidationException("NIP sudah dipakai karyawan lain.");
        if (k.gajiPokok() == null || k.gajiPokok().signum() < 0) throw new ValidationException("Gaji pokok tidak boleh negatif.");
        if (k.tipe() == null) throw new ValidationException("Pilih status kepegawaian.");
    }

    /** Memperkecil foto agar maksimal 400x500 px dan disimpan sebagai JPEG (hemat database). */
    public static byte[] skalaFoto(File file) {
        try {
            BufferedImage src = ImageIO.read(file);
            if (src == null) throw new ValidationException("File bukan gambar yang valid.");
            double skala = Math.min(1.0, Math.min(400.0 / src.getWidth(), 500.0 / src.getHeight()));
            int w = Math.max(1, (int) (src.getWidth() * skala)), h = Math.max(1, (int) (src.getHeight() * skala));
            BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = out.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.drawImage(src, 0, 0, w, h, null);
            g.dispose();
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            ImageIO.write(out, "jpg", bos);
            return bos.toByteArray();
        } catch (IOException e) {
            throw new ValidationException("Gagal membaca gambar: " + e.getMessage());
        }
    }
}
