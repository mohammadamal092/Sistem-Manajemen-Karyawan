package com.sgp.simka.ui;

import com.sgp.simka.dao.GajiDao;
import com.sgp.simka.dao.KaryawanDao;
import com.sgp.simka.model.Gaji;
import com.sgp.simka.model.Opsi;
import com.sgp.simka.report.SlipGajiPdf;
import com.sgp.simka.service.GajiService;
import com.sgp.simka.util.Fmt;
import com.sgp.simka.util.Session;
import com.sgp.simka.util.ValidationException;

import javax.swing.*;
import java.awt.Font;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Mode admin: proses & kelola gaji. Mode self: hanya slip milik sendiri yang sudah final/dibayar. */
public final class GajiPage extends CrudPage {
    private final boolean self;
    private final JComboBox<String> bulan, tahun;

    public GajiPage(boolean self) {
        super(self ? "Slip Gaji Saya" : "Penggajian", self ? "Slip gaji yang sudah diterbitkan." : "Proses gaji bulanan: draft, final, lalu dibayar.",
                "Karyawan", "Periode", "Gaji Pokok", "Tunjangan + Bonus", "Potongan", "Gaji Bersih", "Status");
        this.self = self;
        emptyText = self ? "Belum ada slip gaji yang diterbitkan." : "Belum ada gaji pada periode ini. Gunakan + Proses Gaji atau Proses Massal.";
        List<String> bl = new ArrayList<>(List.of("Semua bulan"));
        for (String b : Fmt.BULAN) bl.add(b);
        List<String> th = new ArrayList<>(List.of("Semua tahun"));
        int now = LocalDate.now().getYear();
        for (int y = now; y >= now - 6; y--) th.add(String.valueOf(y));
        bulan = Theme.combo(bl); tahun = Theme.combo(th);
        bulan.setSelectedIndex(LocalDate.now().getMonthValue());
        tahun.setSelectedIndex(1);
        if (self) { bulan.setSelectedIndex(0); tahun.setSelectedIndex(0); }
        bulan.addActionListener(e -> refresh());
        tahun.addActionListener(e -> refresh());
        filters.add(bulan); filters.add(tahun);

        if (!self) {
            addAction(Btn.primary("+ Proses Gaji"), () -> form(null));
            addAction(Btn.secondary("Proses Massal"), this::massal);
            addAction(Btn.secondary("Ubah"), () -> form((Long) requireSelection()));
            addAction(Btn.secondary("Finalkan"), () -> { GajiService.finalkan((Long) requireSelection()); refresh(); });
            addAction(Btn.secondary("Tandai Dibayar"), () -> { GajiService.bayar((Long) requireSelection(), LocalDate.now()); refresh(); });
        }
        addAction(Btn.secondary("Slip PDF"), this::slip);
        if (!self) addAction(Btn.danger("Hapus"), this::hapus);
        addExport();
    }

    @Override protected List<Object[]> load() {
        return GajiDao.list(self ? Session.idKaryawan() : null, bulan.getSelectedIndex(),
                tahun.getSelectedIndex() == 0 ? 0 : Integer.parseInt((String) tahun.getSelectedItem()), self);
    }

    @Override protected void onDoubleClick() { slip(); }

    private void massal() {
        int b = bulan.getSelectedIndex() == 0 ? LocalDate.now().getMonthValue() : bulan.getSelectedIndex();
        int t = tahun.getSelectedIndex() == 0 ? LocalDate.now().getYear() : Integer.parseInt((String) tahun.getSelectedItem());
        if (!Msg.confirm(this, "Buat draft gaji " + Fmt.bulan(b) + " " + t + " untuk semua karyawan aktif yang belum diproses?\n"
                + "Hari hadir/izin/sakit/alpha diambil dari data absensi.")) return;
        int n = GajiService.prosesSemua(b, t);
        Msg.info(this, n + " draft gaji dibuat. Periksa, ubah bila perlu, lalu finalkan.");
        refresh();
    }

    private void hapus() {
        long id = (Long) requireSelection();
        if (!Msg.confirm(this, "Hapus draft gaji ini?")) return;
        GajiService.hapus(id);
        refresh();
    }

    private void slip() {
        Gaji g = GajiDao.find((Long) requireSelection());
        if (!Session.isAdmin() && (!g.idKaryawan.equals(Session.idKaryawan()) || "draft".equals(g.status)))
            throw new ValidationException("Slip ini belum tersedia.");
        File f = Export.pilihFile(this, "Slip_" + g.idKaryawan.replace(' ', '_') + "_" + g.tahun + "-" + String.format("%02d", g.bulan), "pdf");
        if (f == null) return;
        try { SlipGajiPdf.tulis(f, g); }
        catch (IOException | com.itextpdf.text.DocumentException e) { throw new ValidationException("Gagal membuat slip: " + e.getMessage()); }
        Msg.info(this, "Slip gaji tersimpan:\n" + f.getAbsolutePath());
    }

    private void form(Long id) {
        Gaji lama = id == null ? null : GajiDao.find(id);
        if (lama != null && !"draft".equals(lama.status)) throw new ValidationException("Hanya gaji berstatus draft yang dapat diubah.");
        boolean ok = new FormDialog(this, id == null ? "Proses Gaji" : "Ubah Gaji", id == null ? "Pilih karyawan dan periode; data dihitung dari master karyawan dan absensi." : lama.namaKaryawan + " · " + Fmt.bulan(lama.bulan) + " " + lama.tahun, "Simpan", 2) {
            final JComboBox<Opsi> karyawan = Theme.combo(KaryawanDao.opsiAktif());
            final JComboBox<String> bln = Theme.combo(List.of(Fmt.BULAN));
            final JTextField thn = Theme.field(6), pokok = Theme.field(10), hadir = Theme.field(4), izin = Theme.field(4), sakit = Theme.field(4),
                    alpha = Theme.field(4), tunj = Theme.field(10), bonus = Theme.field(10), potAlpha = Theme.field(10), potLain = Theme.field(10);
            final DateField tglProses = new DateField(LocalDate.now());
            final JLabel bersih = Theme.label("Rp 0", Font.BOLD, 20, Theme.ACCENT_DARK);
            boolean memuat;

            @Override protected void build(Form f) {
                if (lama == null) {
                    bln.setSelectedIndex(LocalDate.now().getMonthValue() - 1);
                    thn.setText(String.valueOf(LocalDate.now().getYear()));
                    karyawan.addActionListener(e -> muat());
                    bln.addActionListener(e -> muat());
                    Ui.onChange(thn, this::muat);
                    f.addWide("Karyawan *", karyawan).add("Bulan *", bln).add("Tahun *", thn);
                    muat();
                } else {
                    isi(lama);
                }
                Ui.onChange(alpha, () -> { if (!memuat) { Gaji tmp = new Gaji(); tmp.alpha = angkaInt(alpha); GajiService.hitungPotonganAlpha(tmp); potAlpha.setText(tmp.potonganAlpha.toBigInteger().toString()); } });
                for (JTextField t : List.of(pokok, tunj, bonus, potAlpha, potLain)) Ui.onChange(t, this::total);
                f.add("Tanggal Proses", tglProses).add("Gaji Pokok (Rp)", pokok)
                        .add("Hadir (hari)", hadir).add("Izin (hari)", izin).add("Sakit (hari)", sakit).add("Alpha (hari)", alpha)
                        .add("Tunjangan (Rp)", tunj).add("Bonus (Rp)", bonus)
                        .add("Potongan Alpha (Rp)", potAlpha).add("Potongan Lain (Rp)", potLain)
                        .addWide("Gaji Bersih", bersih);
                total();
            }

            private void muat() {
                Integer t = null;
                try { t = Integer.parseInt(thn.getText().trim()); } catch (NumberFormatException ignored) { }
                String idK = Ui.idStr(karyawan);
                if (idK == null || t == null || t < 2000 || t > 2100) return;
                try {
                    Gaji g = GajiService.siapkan(idK, bln.getSelectedIndex() + 1, t);
                    if (g.id != null) { showError("Gaji karyawan ini untuk periode tersebut sudah ada. Tutup dan gunakan tombol Ubah."); return; }
                    showError(" ");
                    isi(g);
                } catch (RuntimeException e) { String m = Msg.userMessage(e); if (m != null) showError(m); }
            }

            private void isi(Gaji g) {
                memuat = true;
                pokok.setText(g.gajiPokok.toBigInteger().toString()); hadir.setText("" + g.hadir); izin.setText("" + g.izin);
                sakit.setText("" + g.sakit); alpha.setText("" + g.alpha); tunj.setText(g.tunjangan.toBigInteger().toString());
                bonus.setText(g.bonus.toBigInteger().toString()); potAlpha.setText(g.potonganAlpha.toBigInteger().toString());
                potLain.setText(g.potonganLain.toBigInteger().toString()); tglProses.setDate(g.tanggalProses);
                memuat = false;
                total();
            }

            private int angkaInt(JTextField t) { try { return Integer.parseInt(t.getText().trim()); } catch (NumberFormatException e) { return 0; } }

            private BigDecimal nominal(JTextField t) { try { return Fmt.angka(t.getText()); } catch (NumberFormatException e) { return BigDecimal.ZERO; } }

            private void total() {
                BigDecimal b = nominal(pokok).add(nominal(tunj)).add(nominal(bonus)).subtract(nominal(potAlpha)).subtract(nominal(potLain));
                bersih.setText(Fmt.rupiah(b));
                bersih.setForeground(b.signum() < 0 ? Theme.BAD : Theme.ACCENT_DARK);
            }

            @Override protected void save() {
                Gaji g;
                if (lama != null) g = lama;
                else {
                    g = GajiService.siapkan(Ui.idStr(karyawan), bln.getSelectedIndex() + 1, Integer.parseInt(thn.getText().trim()));
                    g.id = null;
                }
                if (tglProses.getDate() == null) throw new ValidationException("Tanggal proses tidak valid (dd/MM/yyyy).");
                try {
                    g.tanggalProses = tglProses.getDate();
                    g.gajiPokok = Fmt.angka(pokok.getText()); g.tunjangan = Fmt.angka(tunj.getText()); g.bonus = Fmt.angka(bonus.getText());
                    g.potonganAlpha = Fmt.angka(potAlpha.getText()); g.potonganLain = Fmt.angka(potLain.getText());
                    g.hadir = Integer.parseInt(hadir.getText().trim()); g.izin = Integer.parseInt(izin.getText().trim());
                    g.sakit = Integer.parseInt(sakit.getText().trim()); g.alpha = Integer.parseInt(alpha.getText().trim());
                } catch (NumberFormatException e) { throw new ValidationException("Semua isian nominal dan jumlah hari harus berupa angka."); }
                GajiService.simpan(g);
            }
        }.open();
        if (ok) refresh();
    }
}
