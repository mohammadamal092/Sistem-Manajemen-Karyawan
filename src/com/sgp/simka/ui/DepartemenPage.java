package com.sgp.simka.ui;

import com.sgp.simka.config.DataAccessException;
import com.sgp.simka.dao.AuditDao;
import com.sgp.simka.dao.DepartemenDao;
import com.sgp.simka.util.Akses;
import com.sgp.simka.util.Fmt;
import com.sgp.simka.util.ValidationException;

import javax.swing.*;
import java.util.List;

public final class DepartemenPage extends CrudPage {
    public DepartemenPage() {
        super("Line No", "Master Line No / bagian perusahaan.", "Nama Line No", "Keterangan", "Karyawan Aktif");
        addAction(Btn.primary("+ Tambah"), () -> form(null));
        addAction(Btn.secondary("Ubah"), () -> form((Integer) requireSelection()));
        addAction(Btn.danger("Hapus"), this::hapus);
        addExport();
    }

    @Override protected List<Object[]> load() { return DepartemenDao.list(); }
    @Override protected void onDoubleClick() { form((Integer) selectedId()); }

    private void hapus() {
        int id = (Integer) requireSelection();
        if (!Msg.confirm(this, "Hapus Line No '" + selectedValue(0) + "'?")) return;
        Akses.wajibAdmin();
        try { DepartemenDao.delete(id); }
        catch (DataAccessException e) { throw new ValidationException("Line No masih dipakai karyawan/mutasi sehingga tidak dapat dihapus."); }
        AuditDao.log("HAPUS", "line_no", "id=" + id);
        refresh();
    }

    private void form(Integer id) {
        Object[] lama = id == null ? null : DepartemenDao.find(id);
        boolean ok = new FormDialog(this, id == null ? "Tambah Line No" : "Ubah Line No", null, "Simpan", 1) {
            final JTextField nama = Theme.field(24);
            final JTextArea ket = Theme.area(3, 24);
            @Override protected void build(Form f) {
                if (lama != null) { nama.setText((String) lama[0]); ket.setText((String) lama[1]); }
                f.add("Nama Line No *", nama).add("Keterangan", Theme.scroll(ket));
            }
            @Override protected void save() {
                Akses.wajibAdmin();
                if (nama.getText().isBlank()) throw new ValidationException("Nama Line No wajib diisi.");
                if (id == null) DepartemenDao.insert(nama.getText().trim(), Fmt.nullIfBlank(ket.getText()));
                else DepartemenDao.update(id, nama.getText().trim(), Fmt.nullIfBlank(ket.getText()));
                AuditDao.log(id == null ? "TAMBAH" : "UBAH", "line_no", nama.getText().trim());
            }
        }.open();
        if (ok) refresh();
    }
}
