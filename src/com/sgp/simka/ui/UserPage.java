package com.sgp.simka.ui;

import com.sgp.simka.dao.KaryawanDao;
import com.sgp.simka.dao.UserDao;
import com.sgp.simka.model.Level;
import com.sgp.simka.model.Opsi;
import com.sgp.simka.model.User;
import com.sgp.simka.service.UserService;

import javax.swing.*;
import java.util.List;

public final class UserPage extends CrudPage {
    public UserPage() {
        super("Akun Pengguna", "Kelola akun login dan level akses (khusus Super Admin).",
                "Username", "Nama", "ID Karyawan", "Level", "Status", "Login Terakhir");
        addAction(Btn.primary("+ Tambah Akun"), this::tambah);
        addAction(Btn.secondary("Ubah"), this::ubah);
        addAction(Btn.secondary("Reset Password"), this::reset);
        addAction(Btn.danger("Hapus"), this::hapus);
        addExport();
    }

    @Override protected List<Object[]> load() { return UserDao.list(); }
    @Override protected void onDoubleClick() { ubah(); }

    private void hapus() {
        int id = (Integer) requireSelection();
        if (!Msg.confirm(this, "Hapus akun '" + selectedValue(0) + "'?")) return;
        UserService.hapus(id);
        refresh();
    }

    private void tambah() {
        boolean ok = new FormDialog(this, "Tambah Akun", "Pengguna wajib mengganti password saat login pertama.", "Simpan", 1) {
            final JComboBox<Opsi> karyawan = Theme.combo(KaryawanDao.opsiTanpaAkun());
            final JTextField username = Theme.field(20);
            final JPasswordField pass = Theme.password(20);
            final JComboBox<Level> level = Theme.combo(List.of(Level.values()));
            @Override protected void build(Form f) {
                level.setSelectedItem(Level.KARYAWAN);
                f.add("Karyawan *", karyawan).add("Username *", username).add("Password awal * (min. 8, huruf + angka)", pass).add("Level Akses *", level);
            }
            @Override protected void save() {
                UserService.buat(Ui.idStr(karyawan), username.getText(), new String(pass.getPassword()), (Level) level.getSelectedItem());
            }
        }.open();
        if (ok) refresh();
    }

    private void ubah() {
        User u = UserDao.find((Integer) requireSelection());
        boolean ok = new FormDialog(this, "Ubah Akun", u.username() + " · " + u.nama(), "Simpan", 1) {
            final JComboBox<Level> level = Theme.combo(List.of(Level.values()));
            final JCheckBox aktif = new JCheckBox("Akun aktif", u.aktif());
            @Override protected void build(Form f) { level.setSelectedItem(u.level()); aktif.setOpaque(false); f.add("Level Akses", level).add("Status", aktif); }
            @Override protected void save() { UserService.ubah(u.id(), (Level) level.getSelectedItem(), aktif.isSelected()); }
        }.open();
        if (ok) refresh();
    }

    private void reset() {
        User u = UserDao.find((Integer) requireSelection());
        new FormDialog(this, "Reset Password", u.username() + " · " + u.nama(), "Reset", 1) {
            final JPasswordField pass = Theme.password(20);
            @Override protected void build(Form f) { f.add("Password baru * (min. 8, huruf + angka)", pass); }
            @Override protected void save() {
                UserService.resetPassword(u.id(), new String(pass.getPassword()));
                Msg.info(this, "Password direset. Pengguna wajib menggantinya saat login berikutnya.");
            }
        }.open();
    }
}
