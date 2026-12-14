package com.sgp.simka.ui;

import com.sgp.simka.dao.DepartemenDao;
import com.sgp.simka.dao.JabatanDao;
import com.sgp.simka.dao.KaryawanDao;
import com.sgp.simka.model.Karyawan;
import com.sgp.simka.model.Opsi;
import com.sgp.simka.service.KaryawanService;
import com.sgp.simka.util.Fmt;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.math.BigDecimal;
import java.util.List;

public final class KaryawanPage extends CrudPage {
    private final JComboBox<String> status = Theme.combo(List.of("Semua status", "Aktif", "Resign"));

    public KaryawanPage() {
        super("Data Karyawan", "Kelola data pribadi dan kepegawaian seluruh karyawan.",
                "ID", "NIP", "Nama", "Line No", "Jabatan", "Status Pegawai", "Status Kerja", "Tgl Masuk");
        status.setSelectedItem("Aktif");
        status.addActionListener(e -> refresh());
        filters.add(status);
        addAction(Btn.primary("+ Tambah"), () -> form(null));
        addAction(Btn.secondary("Ubah"), () -> form((String) requireSelection()));
        addAction(Btn.secondary("Detail"), this::detail);
        addAction(Btn.danger("Hapus"), this::hapus);
        addExport();
    }

    @Override protected List<Object[]> load() {
        String s = (String) status.getSelectedItem();
        return KaryawanDao.list("Semua status".equals(s) ? null : s);
    }

    @Override protected void onDoubleClick() { detail(); }

    private void detail() {
        Karyawan k = KaryawanDao.find((String) requireSelection());
        new FormDialog(this, k.nama(), k.id() + (k.nip() != null ? " · NIP " + k.nip() : ""), null, 2) {
            final PhotoView pv = new PhotoView(150, 190, 20);
            @Override protected JComponent leftPanel() { pv.setData(k.foto(), k.nama()); JPanel p = new JPanel(new BorderLayout()); p.setOpaque(false); p.add(pv, BorderLayout.NORTH); return p; }
            @Override protected void build(Form f) {
                f.info("Jenis Kelamin", k.jenisKelamin()).info("Tanggal Lahir", Fmt.tanggal(k.tanggalLahir()))
                        .info("Line No", k.namaDepartemen()).info("Jabatan", k.namaJabatan())
                        .info("Status Pegawai", k.tipe()).info("Status Kerja", k.statusKerja())
                        .info("Tanggal Masuk", Fmt.tanggal(k.tanggalMasuk())).info("Gaji Pokok", Fmt.rupiah(k.gajiPokok()))
                        .info("No. Telepon", k.telepon()).info("Email", k.email()).infoWide("Alamat", k.alamat());
            }
        }.open();
    }

    private void hapus() {
        String id = (String) requireSelection();
        if (!Msg.confirm(this, "Hapus karyawan '" + selectedValue(2) + "' (" + id + ")?\nAkun login karyawan ini juga ikut terhapus.")) return;
        KaryawanService.hapus(id);
        refresh();
    }

    private void form(String id) {
        Karyawan lama = id == null ? null : KaryawanDao.find(id);
        boolean baru = lama == null;
        boolean ok = new FormDialog(this, baru ? "Tambah Karyawan" : "Ubah Karyawan", "Kolom bertanda * wajib diisi.", "Simpan", 2) {
            final JTextField tId = Theme.field(12), tNip = Theme.field(12), tNama = Theme.field(12), tTelp = Theme.field(12),
                    tEmail = Theme.field(12), tGaji = Theme.field(12);
            final JTextArea tAlamat = Theme.area(3, 20);
            final JComboBox<String> cJk = Theme.combo(List.of("Laki-Laki", "Perempuan"));
            final JComboBox<String> cTipe = Theme.combo(List.of("Tetap", "Bulanan Kontrak", "Harian Kontrak", "Harian Lepas", "Magang", "Prakerin", "Masa Tenggang"));
            final JComboBox<String> cStatus = Theme.combo(List.of("Aktif", "Resign"));
            final JComboBox<Opsi> cDep = Theme.combo(Ui.denganKosong(DepartemenDao.opsi(), "- Pilih Line No -"));
            final JComboBox<Opsi> cJab = Theme.combo(Ui.denganKosong(JabatanDao.opsi(), "- Pilih jabatan -"));
            final DateField dLahir = new DateField(), dMasuk = new DateField(java.time.LocalDate.now());
            final PhotoView pv = new PhotoView(150, 190, 20);
            byte[] fotoBaru;
            boolean hapusFoto;
            String gajiOtomatis = "";

            @Override protected JComponent leftPanel() {
                pv.setData(lama == null ? null : lama.foto(), lama == null ? "?" : lama.nama());
                Btn pilih = Btn.secondary("Pilih Foto"), hapus = Btn.ghost("Hapus Foto");
                pilih.addActionListener(e -> {
                    JFileChooser fc = new JFileChooser();
                    fc.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Gambar (jpg, png)", "jpg", "jpeg", "png"));
                    if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
                    File f = fc.getSelectedFile();
                    try { fotoBaru = KaryawanService.skalaFoto(f); hapusFoto = false; pv.setData(fotoBaru, tNama.getText()); }
                    catch (RuntimeException ex) { showError(ex.getMessage()); }
                });
                hapus.addActionListener(e -> { fotoBaru = null; hapusFoto = true; pv.setData(null, tNama.getText()); });
                JPanel p = new JPanel(new BorderLayout(0, 8));
                p.setOpaque(false);
                JPanel b = new JPanel(new GridLayout(2, 1, 0, 4));
                b.setOpaque(false); b.add(pilih); b.add(hapus);
                p.add(pv, BorderLayout.NORTH); p.add(b, BorderLayout.CENTER);
                JPanel wrap = new JPanel(new BorderLayout()); wrap.setOpaque(false); wrap.add(p, BorderLayout.NORTH);
                return wrap;
            }

            @Override protected void build(Form f) {
                if (lama != null) {
                    tId.setText(lama.id()); tId.setEnabled(false);
                    tNip.setText(lama.nip() == null ? "" : lama.nip()); tNama.setText(lama.nama());
                    cJk.setSelectedItem(lama.jenisKelamin()); dLahir.setDate(lama.tanggalLahir()); dMasuk.setDate(lama.tanggalMasuk());
                    cTipe.setSelectedItem(lama.tipe()); cStatus.setSelectedItem(lama.statusKerja());
                    Ui.pilih(cDep, lama.idDepartemen()); Ui.pilih(cJab, lama.idJabatan());
                    tGaji.setText(lama.gajiPokok().toPlainString().replaceAll("\\.00$", ""));
                    tTelp.setText(lama.telepon() == null ? "" : lama.telepon()); tEmail.setText(lama.email() == null ? "" : lama.email());
                    tAlamat.setText(lama.alamat() == null ? "" : lama.alamat());
                } else {
                    cStatus.setEnabled(false);
                    cJab.addActionListener(e -> {
                        Integer j = Ui.idInt(cJab);
                        if (j != null && (tGaji.getText().isBlank() || tGaji.getText().equals(gajiOtomatis))) {
                            gajiOtomatis = JabatanDao.gajiPokok(j).toBigInteger().toString();
                            tGaji.setText(gajiOtomatis);
                        }
                    });
                }
                f.add("ID Karyawan *", tId).add("NIP", tNip).addWide("Nama Lengkap *", tNama)
                        .add("Jenis Kelamin *", cJk).add("Tanggal Lahir", dLahir)
                        .add("Tanggal Masuk *", dMasuk).add("Status Pegawai *", cTipe)
                        .add("Line No", cDep).add("Jabatan", cJab)
                        .add("Gaji Pokok (Rp)", tGaji).add("Status Kerja", cStatus)
                        .add("No. Telepon", tTelp).add("Email", tEmail)
                        .addWide("Alamat", Theme.scroll(tAlamat));
            }

            @Override protected void save() {
                if (!dLahir.isBlank() && dLahir.getDate() == null) throw new com.sgp.simka.util.ValidationException("Format tanggal lahir harus dd/MM/yyyy.");
                if (dMasuk.getDate() == null) throw new com.sgp.simka.util.ValidationException("Tanggal masuk wajib diisi dengan format dd/MM/yyyy.");
                BigDecimal gaji;
                try { gaji = Fmt.angka(tGaji.getText()); } catch (NumberFormatException e) { throw new com.sgp.simka.util.ValidationException("Gaji pokok harus berupa angka."); }
                Karyawan k = new Karyawan(tId.getText().trim(), Fmt.nullIfBlank(tNip.getText()), tNama.getText().trim(), (String) cJk.getSelectedItem(),
                        dLahir.getDate(), Fmt.nullIfBlank(tAlamat.getText()), Fmt.nullIfBlank(tTelp.getText()), Fmt.nullIfBlank(tEmail.getText()),
                        dMasuk.getDate(), (String) cTipe.getSelectedItem(), (String) cStatus.getSelectedItem(), Ui.idInt(cDep), Ui.idInt(cJab),
                        gaji, fotoBaru, null, null);
                KaryawanService.simpan(k, baru);
                if (hapusFoto && !baru) KaryawanDao.hapusFoto(k.id());
            }
        }.open();
        if (ok) refresh();
    }
}
