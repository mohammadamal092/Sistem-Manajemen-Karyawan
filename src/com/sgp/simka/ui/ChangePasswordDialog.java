package com.sgp.simka.ui;

import com.sgp.simka.service.AuthService;
import com.sgp.simka.util.Session;
import com.sgp.simka.util.ValidationException;

import javax.swing.*;
import java.awt.Component;

public final class ChangePasswordDialog extends FormDialog {
    private final JPasswordField lama = Theme.password(22), baru = Theme.password(22), ulang = Theme.password(22);

    public ChangePasswordDialog(Component owner, boolean wajib) {
        super(owner, "Ganti Password", wajib ? "Demi keamanan, Anda wajib mengganti password sebelum melanjutkan." : "Minimal 8 karakter, mengandung huruf dan angka.", "Simpan", 1);
    }

    @Override protected void build(Form f) {
        f.add("Password lama", lama).add("Password baru", baru).add("Ulangi password baru", ulang);
    }

    @Override protected void save() {
        if (!new String(baru.getPassword()).equals(new String(ulang.getPassword()))) throw new ValidationException("Konfirmasi password tidak sama.");
        AuthService.gantiPassword(Session.user(), new String(lama.getPassword()), new String(baru.getPassword()));
    }
}
