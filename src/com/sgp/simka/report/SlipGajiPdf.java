package com.sgp.simka.report;

import com.itextpdf.text.*;
import com.itextpdf.text.pdf.PdfPCell;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;
import com.sgp.simka.dao.PengaturanDao;
import com.sgp.simka.model.Gaji;
import com.sgp.simka.util.Fmt;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Slip gaji satu halaman A5. */
public final class SlipGajiPdf {
    private SlipGajiPdf() {}

    private static final BaseColor NAVY = new BaseColor(0x0F, 0x17, 0x2A), MUTED = new BaseColor(0x64, 0x74, 0x8B), LINE = new BaseColor(0xE2, 0xE8, 0xF0);

    public static void tulis(File f, Gaji g) throws IOException, DocumentException {
        Document d = new Document(PageSize.A5, 36, 36, 36, 36);
        PdfWriter.getInstance(d, new FileOutputStream(f));
        d.open();
        d.add(new Paragraph(PengaturanDao.get("nama_perusahaan", "PT SGP Elektronik Indonesia"), FontFactory.getFont(FontFactory.HELVETICA_BOLD, 13, NAVY)));
        Paragraph t = new Paragraph("SLIP GAJI - " + Fmt.bulan(g.bulan).toUpperCase() + " " + g.tahun, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, MUTED));
        t.setSpacingAfter(12);
        d.add(t);

        PdfPTable info = new PdfPTable(new float[]{1.1f, 2f, 1.1f, 2f});
        info.setWidthPercentage(100);
        info.setSpacingAfter(12);
        baris(info, "ID Karyawan", g.idKaryawan, "Jabatan", g.jabatan);
        baris(info, "Nama", g.namaKaryawan, "Departemen", g.departemen);
        baris(info, "Hadir / Izin", g.hadir + " / " + g.izin + " hari", "Sakit / Alpha", g.sakit + " / " + g.alpha + " hari");
        d.add(info);

        PdfPTable t2 = new PdfPTable(new float[]{3f, 2f});
        t2.setWidthPercentage(100);
        judul(t2, "PENERIMAAN");
        item(t2, "Gaji pokok", g.gajiPokok, false);
        item(t2, "Tunjangan", g.tunjangan, false);
        item(t2, "Bonus", g.bonus, false);
        judul(t2, "POTONGAN");
        item(t2, "Potongan alpha (" + g.alpha + " hari)", g.potonganAlpha, true);
        item(t2, "Potongan lain", g.potonganLain, true);
        Font fb = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, NAVY);
        PdfPCell a = new PdfPCell(new Phrase("GAJI BERSIH", fb)); a.setPadding(8); a.setBackgroundColor(new BaseColor(0xDB, 0xEA, 0xFE)); a.setBorder(Rectangle.NO_BORDER);
        PdfPCell b = new PdfPCell(new Phrase(Fmt.rupiah(g.gajiBersih), fb)); b.setPadding(8); b.setHorizontalAlignment(Element.ALIGN_RIGHT);
        b.setBackgroundColor(new BaseColor(0xDB, 0xEA, 0xFE)); b.setBorder(Rectangle.NO_BORDER);
        t2.addCell(a); t2.addCell(b);
        d.add(t2);

        Paragraph foot = new Paragraph("Status: " + g.status.toUpperCase() + (g.tanggalBayar != null ? " - dibayar " + Fmt.tanggal(g.tanggalBayar) : "")
                + "\nDicetak " + Fmt.tanggal(LocalDate.now()) + ". Dokumen ini dihasilkan sistem.", FontFactory.getFont(FontFactory.HELVETICA, 8, MUTED));
        foot.setSpacingBefore(14);
        d.add(foot);
        d.close();
    }

    private static void baris(PdfPTable t, String l1, String v1, String l2, String v2) {
        Font fl = FontFactory.getFont(FontFactory.HELVETICA, 8.5f, MUTED), fv = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, NAVY);
        for (String[] p : new String[][]{{l1, "l"}, {v1, "v"}, {l2, "l"}, {v2, "v"}}) {
            PdfPCell c = new PdfPCell(new Phrase(p[0] == null ? "-" : p[0], p[1].equals("l") ? fl : fv));
            c.setBorder(Rectangle.NO_BORDER); c.setPaddingBottom(4);
            t.addCell(c);
        }
    }

    private static void judul(PdfPTable t, String s) {
        PdfPCell c = new PdfPCell(new Phrase(s, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, MUTED)));
        c.setColspan(2); c.setBorder(Rectangle.BOTTOM); c.setBorderColor(LINE); c.setPaddingTop(8); c.setPaddingBottom(4);
        t.addCell(c);
    }

    private static void item(PdfPTable t, String l, BigDecimal v, boolean minus) {
        Font f = FontFactory.getFont(FontFactory.HELVETICA, 9.5f);
        PdfPCell a = new PdfPCell(new Phrase(l, f)); a.setBorder(Rectangle.BOTTOM); a.setBorderColor(LINE); a.setPadding(5);
        PdfPCell b = new PdfPCell(new Phrase((minus && v.signum() > 0 ? "- " : "") + Fmt.rupiah(v), f));
        b.setBorder(Rectangle.BOTTOM); b.setBorderColor(LINE); b.setPadding(5); b.setHorizontalAlignment(Element.ALIGN_RIGHT);
        t.addCell(a); t.addCell(b);
    }
}
