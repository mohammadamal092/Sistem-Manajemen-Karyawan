package com.sgp.simka.ui;

import com.sgp.simka.dao.KaryawanDao;
import com.sgp.simka.dao.ResignDao;
import com.sgp.simka.model.Opsi;
import com.sgp.simka.model.Resign;
import com.sgp.simka.service.ResignService;
import com.sgp.simka.util.Fmt;
import com.sgp.simka.util.Session;
import com.sgp.simka.util.ValidationException;

import javax.swing.*;
import java.awt.Font;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.List;

public final class ResignPage extends CrudPage {
    private final boolean self;
    private final JComboBox<String> status = Theme.combo(List.of("Semua status", "Menunggu", "Disetujui", "Ditolak"));

    public ResignPage(boolean self) {
        super(self ? "Pengajuan Resign" : "Resign", self ? "Ajukan pengunduran diri dan pantau statusnya." : "Pengajuan pengunduran diri karyawan.",
                "Nomor", "Karyawan", "Tgl Pengajuan", "Tgl Resign", "Status", "Lampiran", "Diputuskan Oleh");
        this.self = self;
        status.addActionListener(e -> refresh());
        if (!self) { status.setSelectedItem("Menunggu"); filters.add(status); }
        addAction(Btn.primary("+ Ajukan Resign"), this::ajukan);
        addAction(Btn.secondary(self ? "Detail" : "Detail / Proses"), this::detail);
        addAction(Btn.danger(self ? "Batalkan" : "Hapus"), this::hapus);
        addExport();
    }

    @Override protected List<Object[]> load() {
        String s = (String) status.getSelectedItem();
        return ResignDao.list(self ? Session.idKaryawan() : null, self || "Semua status".equals(s) ? null : s);
    }

    @Override protected void onDoubleClick() { detail(); }

    private void hapus() {
        int id = (Integer) requireSelection();
        if (!Msg.confirm(this, (self ? "Batalkan" : "Hapus") + " pengajuan " + selectedValue(0) + "?")) return;
        ResignService.hapus(id);
        refresh();
    }

    private void ajukan() {
        boolean ok = new FormDialog(this, "Ajukan Resign", "Setelah disetujui dan tanggalnya tiba, status kerja berubah menjadi Resign dan akun tidak bisa login.", "Ajukan", 1) {
            final JComboBox<Opsi> karyawan = Theme.combo(KaryawanDao.opsiAktif());
            final DateField tanggal = new DateField(LocalDate.now().plusDays(30));
            final JTextArea alasan = Theme.area(4, 24);
            final JLabel fileLabel = Theme.label("Belum ada lampiran (opsional, maks. 5 MB)", Font.PLAIN, 12, Theme.MUTED);
            File lampiran;

            @Override protected void build(Form f) {
                Btn pilih = Btn.secondary("Pilih File...");
                pilih.addActionListener(e -> {
                    JFileChooser fc = new JFileChooser();
                    if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) { lampiran = fc.getSelectedFile(); fileLabel.setText(lampiran.getName()); }
                });
                JPanel lp = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 10, 0));
                lp.setOpaque(false); lp.add(pilih); lp.add(fileLabel);
                if (self) f.add("Karyawan", Theme.label(Session.user().nama() + " (" + Session.idKaryawan() + ")", Font.PLAIN, 13.5f, Theme.TEXT));
                else f.add("Karyawan *", karyawan);
                f.add("Tanggal Resign *", tanggal).add("Alasan *", Theme.scroll(alasan)).add("Lampiran (surat pengunduran diri)", lp);
            }

            @Override protected void save() {
                String no = ResignService.ajukan(self ? Session.idKaryawan() : Ui.idStr(karyawan), tanggal.getDate(), alasan.getText(), lampiran);
                Msg.info(this, "Pengajuan resign berhasil dengan nomor " + no + ".");
            }
        }.open();
        if (ok) refresh();
    }

    private void detail() {
        Resign r = ResignDao.find((Integer) requireSelection());
        boolean bisaProses = !self && "Menunggu".equals(r.status());
        boolean ok = new FormDialog(this, "Resign " + r.nomor(), r.namaKaryawan() + " · " + r.idKaryawan(), null, 2) {
            final JTextArea ket = Theme.area(3, 24);
            @Override protected void build(Form f) {
                f.info("Status", r.status()).info("Tanggal Pengajuan", Fmt.tanggal(r.pengajuan()))
                        .info("Tanggal Resign", Fmt.tanggal(r.tanggalResign())).info("Lampiran", r.namaFile())
                        .infoWide("Alasan", r.alasan());
                if (r.keputusan() != null) f.info("Diputuskan oleh", r.oleh()).info("Pada", Fmt.tanggalJam(r.keputusan())).infoWide("Keterangan", r.keterangan());
                if (bisaProses) f.addWide("Keterangan keputusan (wajib bila ditolak)", Theme.scroll(ket));
            }
            @Override protected List<JButton> extraButtons() {
                java.util.ArrayList<JButton> l = new java.util.ArrayList<>();
                if (r.namaFile() != null) {
                    Btn unduh = Btn.secondary("Unduh Lampiran");
                    unduh.addActionListener(e -> Msg.guard(this, () -> unduh(r)));
                    l.add(unduh);
                }
                if (bisaProses) {
                    Btn tolak = Btn.danger("Tolak"), setuju = Btn.primary("Setujui");
                    tolak.addActionListener(e -> act(() -> ResignService.putuskan(r.id(), false, ket.getText())));
                    setuju.addActionListener(e -> act(() -> ResignService.putuskan(r.id(), true, ket.getText())));
                    l.add(tolak); l.add(setuju);
                }
                return l;
            }
        }.open();
        if (ok) refresh();
    }

    private void unduh(Resign r) {
        if (!Session.isAdmin() && !r.idKaryawan().equals(Session.idKaryawan())) throw new ValidationException("Tidak diizinkan.");
        byte[] data = ResignDao.lampiran(r.id());
        if (data == null) throw new ValidationException("Lampiran tidak ditemukan.");
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File(r.namaFile()));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try { Files.write(fc.getSelectedFile().toPath(), data); Msg.info(this, "Lampiran tersimpan."); }
        catch (IOException e) { throw new ValidationException("Gagal menyimpan: " + e.getMessage()); }
    }
}
