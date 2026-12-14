package com.sgp.simka.ui;

import com.sgp.simka.dao.CutiDao;
import com.sgp.simka.dao.KaryawanDao;
import com.sgp.simka.model.Cuti;
import com.sgp.simka.model.Opsi;
import com.sgp.simka.service.CutiService;
import com.sgp.simka.util.Fmt;
import com.sgp.simka.util.Session;

import javax.swing.*;
import java.awt.Font;
import java.util.List;

/** Mode admin: semua pengajuan + proses persetujuan. Mode self: hanya milik sendiri. */
public final class CutiPage extends CrudPage {
    private final boolean self;
    private final JComboBox<String> status = Theme.combo(List.of("Semua status", "Menunggu", "Disetujui", "Ditolak"));

    public CutiPage(boolean self) {
        super(self ? "Cuti Saya" : "Cuti", self ? "Ajukan cuti dan pantau statusnya." : "Pengajuan dan persetujuan cuti karyawan.",
                "Nomor", "Karyawan", "Jenis Cuti", "Mulai", "Selesai", "Hari", "Status", "Diajukan");
        this.self = self;
        status.addActionListener(e -> refresh());
        if (!self) { status.setSelectedItem("Menunggu"); filters.add(status); }
        addAction(Btn.primary("+ Ajukan Cuti"), this::ajukan);
        addAction(Btn.secondary(self ? "Detail" : "Detail / Proses"), this::detail);
        addAction(Btn.danger(self ? "Batalkan" : "Hapus"), this::hapus);
        addExport();
    }

    @Override protected List<Object[]> load() {
        String s = (String) status.getSelectedItem();
        return CutiDao.list(self ? Session.idKaryawan() : null, self || "Semua status".equals(s) ? null : s);
    }

    @Override protected void onDoubleClick() { detail(); }

    private void hapus() {
        int id = (Integer) requireSelection();
        if (!Msg.confirm(this, (self ? "Batalkan" : "Hapus") + " pengajuan cuti " + selectedValue(0) + "?")) return;
        CutiService.hapus(id);
        refresh();
    }

    private void ajukan() {
        boolean ok = new FormDialog(this, "Ajukan Cuti", "Kuota dan bentrok tanggal diperiksa otomatis.", "Ajukan", 2) {
            final JComboBox<Opsi> karyawan = Theme.combo(KaryawanDao.opsiAktif());
            final JComboBox<Opsi> jenis = Theme.combo(CutiDao.jenisOpsi());
            final DateField mulai = new DateField(), selesai = new DateField();
            final JLabel lama = Theme.label(" ", Font.BOLD, 13, Theme.ACCENT);
            final JTextArea alasan = Theme.area(3, 24);

            @Override protected void build(Form f) {
                Runnable hitung = () -> {
                    if (mulai.getDate() != null && selesai.getDate() != null && !selesai.getDate().isBefore(mulai.getDate()))
                        lama.setText(CutiService.hitungHari(mulai.getDate(), selesai.getDate()) + " hari");
                    else lama.setText(" ");
                };
                mulai.onChange(hitung); selesai.onChange(hitung);
                if (self) f.addWide("Karyawan", Theme.label(Session.user().nama() + " (" + Session.idKaryawan() + ")", Font.PLAIN, 13.5f, Theme.TEXT));
                else f.addWide("Karyawan *", karyawan);
                f.addWide("Jenis Cuti *", jenis).add("Tanggal Mulai *", mulai).add("Tanggal Selesai *", selesai)
                        .addWide("Lama Cuti", lama).addWide("Alasan *", Theme.scroll(alasan));
            }

            @Override protected void save() {
                String id = self ? Session.idKaryawan() : Ui.idStr(karyawan);
                String no = CutiService.ajukan(id, Ui.idInt(jenis), mulai.getDate(), selesai.getDate(), alasan.getText());
                Msg.info(this, "Pengajuan cuti berhasil dengan nomor " + no + ".");
            }
        }.open();
        if (ok) refresh();
    }

    private void detail() {
        Cuti c = CutiDao.find((Integer) requireSelection());
        boolean bisaProses = !self && "Menunggu".equals(c.status());
        boolean ok = new FormDialog(this, "Cuti " + c.nomor(), c.namaKaryawan() + " · " + c.idKaryawan(), null, 2) {
            final JTextArea ket = Theme.area(3, 24);
            @Override protected void build(Form f) {
                f.info("Jenis Cuti", c.jenis()).info("Status", c.status())
                        .info("Tanggal Mulai", Fmt.tanggal(c.mulai())).info("Tanggal Selesai", Fmt.tanggal(c.selesai()))
                        .info("Lama", c.hari() + " hari").info("Diajukan", Fmt.tanggal(c.pengajuan()))
                        .infoWide("Alasan", c.alasan());
                if (c.keputusan() != null) f.info("Diputuskan oleh", c.oleh()).info("Pada", Fmt.tanggalJam(c.keputusan())).infoWide("Keterangan", c.keterangan());
                if (bisaProses) f.addWide("Keterangan keputusan (wajib bila ditolak)", Theme.scroll(ket));
            }
            @Override protected List<JButton> extraButtons() {
                if (!bisaProses) return List.of();
                Btn tolak = Btn.danger("Tolak"), setuju = Btn.primary("Setujui");
                tolak.addActionListener(e -> act(() -> CutiService.putuskan(c.id(), false, ket.getText())));
                setuju.addActionListener(e -> act(() -> CutiService.putuskan(c.id(), true, ket.getText())));
                return List.of(tolak, setuju);
            }
        }.open();
        if (ok) refresh();
    }
}
