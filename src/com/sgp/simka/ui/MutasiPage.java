package com.sgp.simka.ui;

import com.sgp.simka.dao.DepartemenDao;
import com.sgp.simka.dao.JabatanDao;
import com.sgp.simka.dao.KaryawanDao;
import com.sgp.simka.dao.MutasiDao;
import com.sgp.simka.model.Karyawan;
import com.sgp.simka.model.Opsi;
import com.sgp.simka.service.MutasiService;

import javax.swing.*;
import java.awt.Font;
import java.time.LocalDate;
import java.util.List;

public final class MutasiPage extends CrudPage {
    public MutasiPage() {
        super("Mutasi", "Perpindahan Line No/jabatan. Pembuatan mutasi langsung memperbarui data karyawan.",
                "Nomor", "Karyawan", "Tanggal", "Dari (Line No / Jabatan)", "Ke (Line No / Jabatan)", "Lokasi", "Alasan");
        addAction(Btn.primary("+ Buat Mutasi"), this::buat);
        addExport();
    }

    @Override protected List<Object[]> load() { return MutasiDao.list(); }

    private void buat() {
        boolean ok = new FormDialog(this, "Buat Mutasi", "Line No/jabatan karyawan langsung berubah setelah disimpan.", "Simpan Mutasi", 2) {
            final JComboBox<Opsi> karyawan = Theme.combo(KaryawanDao.opsiAktif());
            final JLabel posisi = Theme.label(" ", Font.BOLD, 13, Theme.ACCENT_DARK);
            final JComboBox<Opsi> dep = Theme.combo(Ui.denganKosong(DepartemenDao.opsi(), "(tidak berubah)"));
            final JComboBox<Opsi> jab = Theme.combo(Ui.denganKosong(JabatanDao.opsi(), "(tidak berubah)"));
            final JTextField lokasi = Theme.field(16);
            final DateField tanggal = new DateField(LocalDate.now());
            final JTextArea alasan = Theme.area(3, 24);

            @Override protected void build(Form f) {
                karyawan.addActionListener(e -> tampilPosisi());
                tampilPosisi();
                f.addWide("Karyawan *", karyawan).addWide("Posisi saat ini", posisi)
                        .add("Line No tujuan", dep).add("Jabatan tujuan", jab)
                        .add("Lokasi baru", lokasi).add("Tanggal Mutasi *", tanggal)
                        .addWide("Alasan *", Theme.scroll(alasan));
            }

            private void tampilPosisi() {
                String id = Ui.idStr(karyawan);
                if (id == null) { posisi.setText(" "); return; }
                Karyawan k = KaryawanDao.find(id);
                posisi.setText((k.namaDepartemen() == null ? "-" : k.namaDepartemen()) + " / " + (k.namaJabatan() == null ? "-" : k.namaJabatan()));
            }

            @Override protected void save() {
                String no = MutasiService.buat(Ui.idStr(karyawan), Ui.idInt(dep), Ui.idInt(jab), lokasi.getText(), tanggal.getDate(), alasan.getText());
                Msg.info(this, "Mutasi " + no + " tersimpan dan data karyawan telah diperbarui.");
            }
        }.open();
        if (ok) refresh();
    }
}
