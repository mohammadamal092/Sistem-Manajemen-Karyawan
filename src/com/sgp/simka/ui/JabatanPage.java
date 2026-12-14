package com.sgp.simka.ui;

import com.sgp.simka.config.DataAccessException;
import com.sgp.simka.dao.AuditDao;
import com.sgp.simka.dao.JabatanDao;
import com.sgp.simka.util.Akses;
import com.sgp.simka.util.Fmt;
import com.sgp.simka.util.ValidationException;

import javax.swing.*;
import java.math.BigDecimal;
import java.util.List;

public final class JabatanPage extends CrudPage {
    public JabatanPage() {
        super("Jabatan", "Daftar jabatan beserta gaji pokok acuan.", "Jabatan", "Gaji Pokok", "Keterangan", "Karyawan Aktif");
        addAction(Btn.primary("+ Tambah"), () -> form(null));
        addAction(Btn.secondary("Ubah"), () -> form((Integer) requireSelection()));
        addAction(Btn.danger("Hapus"), this::hapus);
        addExport();
    }

    @Override protected List<Object[]> load() { return JabatanDao.list(); }
    @Override protected void onDoubleClick() { form((Integer) selectedId()); }

    private void hapus() {
        int id = (Integer) requireSelection();
        if (!Msg.confirm(this, "Hapus jabatan '" + selectedValue(0) + "'?")) return;
        Akses.wajibAdmin();
        try { JabatanDao.delete(id); }
        catch (DataAccessException e) { throw new ValidationException("Jabatan masih dipakai karyawan sehingga tidak dapat dihapus."); }
        AuditDao.log("HAPUS", "jabatan", "id=" + id);
        refresh();
    }

    private void form(Integer id) {
        Object[] lama = id == null ? null : JabatanDao.find(id);
        boolean ok = new FormDialog(this, id == null ? "Tambah Jabatan" : "Ubah Jabatan", "Gaji pokok dipakai sebagai nilai awal saat karyawan dipilihkan jabatan ini.", "Simpan", 1) {
            final JTextField nama = Theme.field(24), gaji = Theme.field(24);
            final JTextArea ket = Theme.area(3, 24);
            @Override protected void build(Form f) {
                if (lama != null) { nama.setText((String) lama[0]); gaji.setText(((BigDecimal) lama[1]).toBigInteger().toString()); ket.setText((String) lama[2]); }
                f.add("Nama Jabatan *", nama).add("Gaji Pokok (Rp)", gaji).add("Keterangan", Theme.scroll(ket));
            }
            @Override protected void save() {
                Akses.wajibAdmin();
                if (nama.getText().isBlank()) throw new ValidationException("Nama jabatan wajib diisi.");
                BigDecimal g;
                try { g = Fmt.angka(gaji.getText()); } catch (NumberFormatException e) { throw new ValidationException("Gaji pokok harus berupa angka."); }
                if (g.signum() < 0) throw new ValidationException("Gaji pokok tidak boleh negatif.");
                if (id == null) JabatanDao.insert(nama.getText().trim(), g, Fmt.nullIfBlank(ket.getText()));
                else JabatanDao.update(id, nama.getText().trim(), g, Fmt.nullIfBlank(ket.getText()));
                AuditDao.log(id == null ? "TAMBAH" : "UBAH", "jabatan", nama.getText().trim());
            }
        }.open();
        if (ok) refresh();
    }
}
