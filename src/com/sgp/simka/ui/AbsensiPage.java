package com.sgp.simka.ui;

import com.sgp.simka.dao.AbsensiDao;
import com.sgp.simka.service.AbsensiService;
import com.sgp.simka.util.Akses;
import com.sgp.simka.util.ValidationException;

import javax.swing.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;

public final class AbsensiPage extends CrudPage {
    private final DateField tanggal = new DateField(LocalDate.now());

    public AbsensiPage() {
        super("Absensi", "Kehadiran harian karyawan aktif. Data absensi dipakai otomatis saat memproses gaji.",
                "ID", "Karyawan", "Jam Masuk", "Jam Pulang", "Status", "Terlambat (menit)", "Keterangan");
        tanggal.setPreferredSize(new java.awt.Dimension(150, 36));
        tanggal.onChange(this::refresh);
        Btn prev = Btn.ghost("‹"), next = Btn.ghost("›"), today = Btn.ghost("Hari ini");
        prev.addActionListener(e -> geser(-1));
        next.addActionListener(e -> geser(1));
        today.addActionListener(e -> tanggal.setDate(LocalDate.now()));
        filters.add(prev); filters.add(tanggal); filters.add(next); filters.add(today);
        addAction(Btn.primary("Input / Ubah"), () -> form((String) requireSelection()));
        addAction(Btn.danger("Hapus Input"), this::hapus);
        addExport();
    }

    private void geser(int hari) {
        LocalDate d = tanggal.getDate() == null ? LocalDate.now() : tanggal.getDate();
        tanggal.setDate(d.plusDays(hari));
    }

    @Override protected List<Object[]> load() {
        LocalDate d = tanggal.getDate();
        if (d == null) throw new ValidationException("Tanggal tidak valid (dd/MM/yyyy).");
        return AbsensiDao.harian(d);
    }

    @Override protected void onDoubleClick() { form((String) selectedId()); }

    private void hapus() {
        String id = (String) requireSelection();
        Akses.wajibAdmin();
        if (!Msg.confirm(this, "Hapus data absensi " + selectedValue(1) + " pada " + com.sgp.simka.util.Fmt.tanggal(tanggal.getDate()) + "?")) return;
        AbsensiDao.hapus(id, tanggal.getDate());
        refresh();
    }

    private void form(String idKaryawan) {
        LocalDate tgl = tanggal.getDate();
        Object[] lama = AbsensiDao.find(idKaryawan, tgl);
        boolean ok = new FormDialog(this, "Absensi " + selectedValue(1), com.sgp.simka.util.Fmt.tanggal(tgl), "Simpan", 2) {
            final JComboBox<String> status = Theme.combo(List.of("hadir", "izin", "sakit", "alpha", "cuti", "libur"));
            final JTextField masuk = Theme.field(8), pulang = Theme.field(8), ket = Theme.field(20);
            @Override protected void build(Form f) {
                if (lama != null) {
                    status.setSelectedItem(lama[2]);
                    masuk.setText(lama[0] == null ? "" : lama[0].toString().substring(0, 5));
                    pulang.setText(lama[1] == null ? "" : lama[1].toString().substring(0, 5));
                    ket.setText(lama[3] == null ? "" : (String) lama[3]);
                } else masuk.setText("08:00");
                f.addWide("Status", status).add("Jam Masuk (HH:mm)", masuk).add("Jam Pulang (HH:mm)", pulang).addWide("Keterangan", ket);
            }
            @Override protected void save() {
                AbsensiService.simpan(idKaryawan, tgl, jam(masuk.getText()), jam(pulang.getText()), (String) status.getSelectedItem(), ket.getText());
            }
        }.open();
        if (ok) refresh();
    }

    private static LocalTime jam(String s) {
        if (s == null || s.isBlank()) return null;
        try { return LocalTime.parse(s.trim().length() == 4 ? "0" + s.trim() : s.trim()); }
        catch (DateTimeParseException e) { throw new ValidationException("Format jam harus HH:mm, mis. 08:15."); }
    }
}
