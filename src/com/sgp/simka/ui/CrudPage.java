package com.sgp.simka.ui;


import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Kerangka halaman daftar: judul, pencarian, tombol aksi, tabel, ekspor PDF/CSV.
 * Kolom pertama dari load() adalah ID (disembunyikan); sisanya ditampilkan sesuai 'columns'.
 */
public abstract class CrudPage extends JPanel implements Page {
    protected final DefaultTableModel model;
    protected final JTable table;
    protected final JTextField search = new HintField("Cari di semua kolom...", 20);
    protected final JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
    protected final JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
    protected final JPanel exports = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
    /** Teks yang tampil di tengah tabel saat tidak ada data. */
    protected String emptyText = "Tidak ada data.";
    private final JLabel count = Theme.label(" ", Font.PLAIN, 12, Theme.MUTED);
    private final TableRowSorter<DefaultTableModel> sorter;
    private final String title;

    protected CrudPage(String title, String subtitle, String... columns) {
        super(new BorderLayout(0, 16));
        this.title = title;
        setBackground(Theme.BG);
        setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));

        String[] all = new String[columns.length + 1];
        all[0] = "id";
        System.arraycopy(columns, 0, all, 1, columns.length);
        model = new DefaultTableModel(all, 0) { @Override public boolean isCellEditable(int r, int c) { return false; } };
        table = new JTable(model) {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (getRowCount() == 0) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                    g2.setFont(Theme.font(Font.PLAIN, 14));
                    g2.setColor(Theme.MUTED);
                    FontMetrics fm = g2.getFontMetrics();
                    g2.drawString(emptyText, Math.max(12, (getWidth() - fm.stringWidth(emptyText)) / 2), 80);
                    g2.dispose();
                }
            }
        };
        Theme.styleTable(table);
        table.setDefaultRenderer(Object.class, Cells.renderer());
        table.removeColumn(table.getColumnModel().getColumn(0));
        sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);
        table.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { if (e.getClickCount() == 2 && selectedId() != null) onDoubleClick(); }
        });

        JPanel head = new JPanel(new BorderLayout(0, 2));
        head.setOpaque(false);
        head.add(Theme.label(title, Font.BOLD, 24, Theme.TEXT), BorderLayout.NORTH);
        head.add(Theme.label(subtitle, Font.PLAIN, 13, Theme.MUTED), BorderLayout.CENTER);
        add(head, BorderLayout.NORTH);

        Card card = new Card();
        card.setBorder(BorderFactory.createEmptyBorder(16, 16, 10, 16));
        JPanel bar = new JPanel(new BorderLayout(12, 0));
        bar.setOpaque(false);
        bar.setBorder(BorderFactory.createEmptyBorder(0, 0, 12, 0));
        search.setToolTipText("Ketik untuk mencari di semua kolom");
        search.getDocument().addDocumentListener(new DocumentListener() {
            void f() { applyFilter(); }
            public void insertUpdate(DocumentEvent e) { f(); }
            public void removeUpdate(DocumentEvent e) { f(); }
            public void changedUpdate(DocumentEvent e) { f(); }
        });
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);
        left.add(search);
        filters.setOpaque(false);
        left.add(filters);
        actions.setOpaque(false);
        exports.setOpaque(false);
        bar.add(left, BorderLayout.WEST);
        bar.add(exports, BorderLayout.EAST);
        JPanel toolbar = new JPanel(new BorderLayout(0, 10));
        toolbar.setOpaque(false);
        toolbar.setBorder(BorderFactory.createEmptyBorder(0, 0, 12, 0));
        bar.setBorder(null);
        toolbar.add(bar, BorderLayout.NORTH);
        toolbar.add(actions, BorderLayout.CENTER);
        card.add(toolbar, BorderLayout.NORTH);
        card.add(Theme.scroll(table), BorderLayout.CENTER);
        card.add(count, BorderLayout.SOUTH);
        count.setBorder(BorderFactory.createEmptyBorder(8, 2, 0, 0));
        add(card, BorderLayout.CENTER);
    }

    /** Baris data; kolom 0 = ID tersembunyi. */
    protected abstract List<Object[]> load();

    protected void onDoubleClick() { }

    /** Tambahkan tombol ekspor PDF/CSV di ujung kanan toolbar. */
    protected void addExport() {
        Btn pdf = Btn.secondary("PDF");
        pdf.setToolTipText("Ekspor tabel ke PDF");
        pdf.addActionListener(e -> Export.dariTabel(this, table, title, true));
        Btn csv = Btn.secondary("CSV");
        csv.setToolTipText("Ekspor tabel ke CSV (Excel)");
        csv.addActionListener(e -> Export.dariTabel(this, table, title, false));
        exports.add(csv);
        exports.add(pdf);
    }

    protected Btn addAction(Btn b, Runnable r) {
        b.addActionListener(e -> Msg.guard(this, r));
        actions.add(b);
        return b;
    }

    public void refresh() {
        Object keep = selectedId();
        List<Object[]> rows;
        try { rows = load(); }
        catch (RuntimeException e) {
            String m = Msg.userMessage(e);
            if (m == null) { e.printStackTrace(); m = e.toString(); }
            Msg.error(this, m);
            rows = new ArrayList<>();
        }
        model.setRowCount(0);
        for (Object[] r : rows) model.addRow(r);
        applyFilter();
        if (keep != null) selectId(keep);
    }

    @Override public void onShow() { refresh(); }

    private void applyFilter() {
        String q = search.getText().trim();
        sorter.setRowFilter(q.isEmpty() ? null : RowFilter.regexFilter("(?i)" + Pattern.quote(q)));
        count.setText(table.getRowCount() + " data" + (q.isEmpty() ? "" : " (hasil pencarian)"));
    }

    public Object selectedId() {
        int r = table.getSelectedRow();
        return r < 0 ? null : model.getValueAt(table.convertRowIndexToModel(r), 0);
    }

    /** Nilai kolom tampilan ke-n (0 = kolom pertama setelah ID) pada baris terpilih. */
    protected Object selectedValue(int col) {
        int r = table.getSelectedRow();
        return r < 0 ? null : model.getValueAt(table.convertRowIndexToModel(r), col + 1);
    }

    private void selectId(Object id) {
        for (int i = 0; i < table.getRowCount(); i++)
            if (id.equals(model.getValueAt(table.convertRowIndexToModel(i), 0))) { table.setRowSelectionInterval(i, i); return; }
    }

    /** ID terpilih, atau peringatan bila belum ada baris dipilih. */
    protected Object requireSelection() {
        Object id = selectedId();
        if (id == null) throw new com.sgp.simka.util.ValidationException("Pilih satu baris data terlebih dahulu.");
        return id;
    }
}
