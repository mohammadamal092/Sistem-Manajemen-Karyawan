package com.sgp.simka;

import com.sgp.simka.config.Db;
import com.sgp.simka.dao.*;
import com.sgp.simka.model.*;
import com.sgp.simka.service.*;
import com.sgp.simka.util.*;

import java.time.LocalDate;
import java.util.List;

/** Uji asap (tanpa framework) untuk aturan bisnis. Jalankan setelah migrasi: lihat README. */
public class SmokeTest {
    static int ok = 0, gagal = 0;

    static void cek(String nama, boolean kondisi) {
        if (kondisi) ok++; else gagal++;
        System.out.println((kondisi ? "  PASS  " : "  FAIL  ") + nama);
    }

    static boolean menolak(Runnable r) {
        try { r.run(); return false; } catch (ValidationException e) { System.out.println("        (ditolak: " + e.getMessage().replace('\n', ' ') + ")"); return true; }
    }

    public static void main(String[] a) {
        System.out.println("== Autentikasi");
        cek("password salah ditolak", menolak(() -> AuthService.login("aaa", "salah")));
        for (int i = 0; i < 5; i++) menolak(() -> AuthService.login("abi", "x"));
        cek("akun terkunci setelah 5 gagal (password benar pun ditolak)", menolak(() -> AuthService.login("abi", "aaa")));
        User admin = AuthService.login("aaa", "aaa");
        cek("login migrasi (password lama 'aaa' ter-hash)", admin != null && admin.level() == Level.SUPER_ADMIN && admin.wajibGantiPassword());
        cek("kebijakan password: 'aaa' ditolak", AuthService.cekKebijakan("aaa") != null);
        cek("kebijakan password: 'Rahasia2026' diterima", AuthService.cekKebijakan("Rahasia2026") == null);
        cek("karyawan resign tidak bisa login", menolak(() -> AuthService.login("Ali", "aaa")));

        System.out.println("== Cuti");
        LocalDate besok = LocalDate.now().plusDays(30);
        String idK = "AIBK 3456";
        String no = CutiService.ajukan(idK, 1, besok, besok.plusDays(2), "Liburan keluarga");
        cek("pengajuan cuti memberi nomor otomatis " + no, no.startsWith("CUTI/" + LocalDate.now().getYear()));
        cek("tanggal bentrok ditolak", menolak(() -> CutiService.ajukan(idK, 1, besok.plusDays(1), besok.plusDays(3), "x")));
        cek("melebihi jatah tahunan ditolak", menolak(() -> CutiService.ajukan(idK, 1, besok.plusDays(60), besok.plusDays(75), "x")));
        cek("tanggal selesai < mulai ditolak", menolak(() -> CutiService.ajukan(idK, 1, besok, besok.minusDays(1), "x")));
        int idCuti = (int) Db.count("SELECT MAX(id_cuti) FROM cuti");
        cek("tolak tanpa keterangan ditolak", menolak(() -> CutiService.putuskan(idCuti, false, " ")));
        CutiService.putuskan(idCuti, true, "Silakan");
        cek("cuti disetujui", "Disetujui".equals(CutiDao.find(idCuti).status()));
        cek("putusan ganda ditolak", menolak(() -> CutiService.putuskan(idCuti, false, "lagi")));
        cek("cuti disetujui tidak bisa dihapus", menolak(() -> CutiService.hapus(idCuti)));
        // admin tidak boleh menyetujui cuti sendiri
        String noSendiri = CutiService.ajukan("AIBT 1107", 3, besok, besok, "Urusan keluarga");
        int idSendiri = (int) Db.count("SELECT MAX(id_cuti) FROM cuti");
        cek("admin tidak bisa menyetujui cuti sendiri (" + noSendiri + ")", menolak(() -> CutiService.putuskan(idSendiri, true, "")));

        System.out.println("== Mutasi");
        Karyawan sebelum = KaryawanDao.find("AIBK 3456");
        int depBaru = DepartemenDao.opsi().get(0).intId();
        String nm = MutasiService.buat("AIBK 3456", depBaru, null, "Pabrik 2", LocalDate.now(), "Penyesuaian kebutuhan");
        Karyawan sesudah = KaryawanDao.find("AIBK 3456");
        cek("mutasi " + nm + " benar-benar mengubah departemen karyawan", sesudah.idDepartemen() == depBaru);
        cek("mutasi tanpa perubahan ditolak", menolak(() -> MutasiService.buat("AIBK 3456", depBaru, null, null, LocalDate.now(), "x")));

        System.out.println("== Gaji");
        int bln = LocalDate.now().getMonthValue(), thn = LocalDate.now().getYear();
        Gaji g = GajiService.siapkan("AIBK 3456", bln, thn);
        g.tunjangan = new java.math.BigDecimal("500000"); g.alpha = 2; GajiService.hitungPotonganAlpha(g);
        GajiService.simpan(g);
        cek("gaji bersih = pokok + tunjangan - 2x alpha(50rb)", g.gajiBersih.compareTo(g.gajiPokok.add(new java.math.BigDecimal("400000"))) == 0);
        cek("gaji ganda per periode ditolak", menolak(() -> { Gaji d = GajiService.siapkan("AIBK 3456", bln, thn); d.id = null; GajiService.simpan(d); }));
        GajiService.finalkan(g.id);
        cek("gaji final tidak bisa diubah", menolak(() -> { Gaji x = GajiDao.find(g.id); GajiService.simpan(x); }));
        GajiService.bayar(g.id, LocalDate.now());
        cek("gaji ditandai dibayar", "dibayar".equals(GajiDao.find(g.id).status));
        int n = GajiService.prosesSemua(bln, thn);
        cek("proses massal membuat draft untuk karyawan aktif lain (" + n + ")", n > 0 && GajiService.prosesSemua(bln, thn) == 0);

        System.out.println("== Resign");
        String nr = ResignService.ajukan("AIBK 9876", LocalDate.now(), "Pindah kota", null);
        int idR = (int) Db.count("SELECT MAX(id_resign) FROM resign");
        cek("resign kedua saat masih menunggu ditolak", menolak(() -> ResignService.ajukan("AIBK 9876", LocalDate.now(), "lagi", null)));
        ResignService.putuskan(idR, true, "OK");
        cek("resign disetujui (" + nr + ") + tanggal tiba => status kerja 'Resign'", "Resign".equals(KaryawanDao.find("AIBK 9876").statusKerja()));

        System.out.println("== Hak akses & akun");
        AuthService.logout();
        User ojan = AuthService.login("ojan", "aaa");
        cek("karyawan biasa tidak boleh mengubah data karyawan", menolak(() -> KaryawanService.hapus("AIBK 3456")));
        cek("karyawan biasa tidak boleh mengajukan cuti orang lain", menolak(() -> CutiService.ajukan("AIBK 3456", 1, besok, besok, "x")));
        cek("karyawan biasa tidak boleh menyetujui", menolak(() -> CutiService.putuskan(1, true, "")));
        AuthService.gantiPassword(ojan, "aaa", "Baru12345");
        AuthService.logout();
        cek("password baru berlaku", AuthService.login("ojan", "Baru12345") != null);
        AuthService.logout();
        AuthService.login("aaa", "aaa");
        cek("tidak bisa hapus akun sendiri", menolak(() -> UserService.hapus(Session.user().id())));
        cek("karyawan beriwayat tidak bisa dihapus (disarankan Resign)", menolak(() -> KaryawanService.hapus("AIBK 3456")));
        cek("jabatan yang dipakai tidak bisa dihapus", tolakDb(() -> JabatanDao.delete(1)));
        cek("audit log tercatat", AuditDao.recent(5).size() > 0);

        System.out.println("\nHasil: " + ok + " lulus, " + gagal + " gagal");
        System.exit(gagal == 0 ? 0 : 1);
    }

    static boolean tolakDb(Runnable r) {
        try { r.run(); return false; } catch (com.sgp.simka.config.DataAccessException e) { System.out.println("        (ditolak DB: " + e.getMessage() + ")"); return true; }
    }
}
