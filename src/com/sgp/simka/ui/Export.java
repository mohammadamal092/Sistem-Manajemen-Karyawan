package com.sgp.simka.ui;

import com.sgp.simka.util.Fmt;
import com.sgp.simka.util.Session;
import com.sgp.simka.util.ValidationException;

import com.itextpdf.text.*;
import com.itextpdf.text.pdf.*;
import com.sgp.simka.dao.PengaturanDao;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.Component;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/** Ekspor tabel yang sedang tampil (sesuai filter/pencarian) ke PDF atau CSV. */
public final class Export {
    private Export() {}

    public static void dariTabel(Component parent, JTable t, String judul, boolean pdf) {
        if (t.getRowCount() == 0) { Msg.info(parent, "Tidak ada data untuk diekspor."); return; }
        String[] head = new String[t.getColumnCount()];
        for (int c = 0; c < head.length; c++) head[c] = t.getColumnName(c);
        List<String[]> rows = new ArrayList<>();
        for (int r = 0; r < t.getRowCount(); r++) {
            String[] row = new String[head.length];
            for (int c = 0; c < head.length; c++) row[c] = Cells.text(t.getValueAt(r, c));
            rows.add(row);
        }
        File f = pilihFile(parent, judul.replaceAll("[^A-Za-z0-9]+", "_") + "_" + LocalDate.now(), pdf ? "pdf" : "csv");
        if (f == null) return;
        Msg.guard(parent, () -> {
            try {
                if (pdf) tulisPdf(f, judul, head, rows); else tulisCsv(f, head, rows);
            } catch (IOException | DocumentException e) {
                throw new ValidationException("Gagal membuat file: " + e.getMessage());
            }
            Msg.info(parent, "Berhasil disimpan:\n" + f.getAbsolutePath());
        });
    }

    public static File pilihFile(Component parent, String namaDefault, String ext) {
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File(namaDefault + "." + ext));
        fc.setFileFilter(new FileNameExtensionFilter(ext.toUpperCase() + " (*." + ext + ")", ext));
        if (fc.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) return null;
        File f = fc.getSelectedFile();
        if (!f.getName().toLowerCase().endsWith("." + ext)) f = new File(f.getParentFile(), f.getName() + "." + ext);
        if (f.exists() && !Msg.confirm(parent, "File sudah ada. Timpa?")) return null;
        return f;
    }

    /** CSV berpemisah titik-koma + BOM UTF-8 agar terbuka rapi di Excel (regional Indonesia). */
    public static void tulisCsv(File f, String[] head, List<String[]> rows) throws IOException {
        StringBuilder sb = new StringBuilder("\uFEFF");
        sb.append(String.join(";", java.util.Arrays.stream(head).map(Export::csv).toList())).append("\r\n");
        for (String[] r : rows) sb.append(java.util.Arrays.stream(r).map(Export::csv).collect(Collectors.joining(";"))).append("\r\n");
        Files.write(f.toPath(), sb.toString().getBytes(StandardCharsets.UTF_8));
    }

    private static String csv(String s) {
        String v = s == null ? "" : s;
        // cegah formula injection di Excel
        if (!v.isEmpty() && "=+@".indexOf(v.charAt(0)) >= 0) v = "'" + v;
        return "\"" + v.replace("\"", "\"\"") + "\"";
    }

    public static void tulisPdf(File f, String judul, String[] head, List<String[]> rows) throws IOException, DocumentException {
        Rectangle page = head.length > 6 ? PageSize.A4.rotate() : PageSize.A4;
        Document doc = new Document(page, 36, 36, 40, 44);
        PdfWriter w = PdfWriter.getInstance(doc, new FileOutputStream(f));
        String oleh = Session.user() == null ? "-" : Session.user().nama();
        w.setPageEvent(new PdfPageEventHelper() {
            @Override public void onEndPage(PdfWriter writer, Document d) {
                Font ft = FontFactory.getFont(FontFactory.HELVETICA, 8, BaseColor.GRAY);
                ColumnText.showTextAligned(writer.getDirectContent(), Element.ALIGN_LEFT,
                        new Phrase("Dicetak oleh " + oleh + " pada " + Fmt.tanggalJam(java.time.LocalDateTime.now()), ft), d.left(), 24, 0);
                ColumnText.showTextAligned(writer.getDirectContent(), Element.ALIGN_RIGHT,
                        new Phrase("Halaman " + writer.getPageNumber(), ft), d.right(), 24, 0);
            }
        });
        doc.open();
        doc.add(new Paragraph(PengaturanDao.get("nama_perusahaan", "PT SGP Elektronik Indonesia"),
                FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, new BaseColor(0x64, 0x74, 0x8B))));
        Paragraph p = new Paragraph(judul, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16));
        p.setSpacingAfter(10);
        doc.add(p);
        PdfPTable tbl = new PdfPTable(head.length);
        tbl.setWidthPercentage(100);
        tbl.setHeaderRows(1);
        Font fh = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8.5f, BaseColor.WHITE);
        Font fb = FontFactory.getFont(FontFactory.HELVETICA, 8.5f);
        for (String h : head) {
            PdfPCell c = new PdfPCell(new Phrase(h, fh));
            c.setBackgroundColor(new BaseColor(0x1E, 0x29, 0x3B));
            c.setPadding(6); c.setBorderColor(BaseColor.WHITE);
            tbl.addCell(c);
        }
        boolean zebra = false;
        for (String[] r : rows) {
            for (String v : r) {
                PdfPCell c = new PdfPCell(new Phrase(v, fb));
                c.setPadding(5); c.setBorderColor(new BaseColor(0xE2, 0xE8, 0xF0));
                if (zebra) c.setBackgroundColor(new BaseColor(0xF8, 0xFA, 0xFC));
                tbl.addCell(c);
            }
            zebra = !zebra;
        }
        doc.add(tbl);
        Paragraph tot = new Paragraph("Total: " + rows.size() + " data", FontFactory.getFont(FontFactory.HELVETICA, 9, BaseColor.GRAY));
        tot.setSpacingBefore(8);
        doc.add(tot);
        doc.close();
    }
}
