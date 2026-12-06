package gui;

import java.awt.*;
import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;

/**
 * Colours and styling for the Instructor screens (navy #12385E).
 * Change NAVY here and every Instructor screen restyles at once.
 * The shared top bar and sidebar are NOT touched.
 */
public final class InstructorTheme {
    private InstructorTheme() { }

    /** Instructor theme colour (#12385E, navy). */
    public static final Color NAVY = new Color(0x12385E);
    /** Slightly lighter navy for hover and header separators. */
    public static final Color NAVY_HOVER = new Color(0x1D5085);
    /** Very light navy tint for selected rows and soft backgrounds. */
    public static final Color NAVY_TINT = new Color(0xE4ECF4);
    public static final Color BORDER = new Color(0xD5DCE4);
    public static final Color TEXT = new Color(0x1F2933);
    public static final Color MUTED = new Color(0x5B6573);
    public static final Color ERROR = new Color(0xB00020);
    public static final Color SUCCESS = new Color(0x1E7A4C);

    public static JLabel heading(String text) {
        JLabel label = new JLabel(text);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 20f));
        label.setForeground(NAVY);
        return label;
    }

    public static JLabel fieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(NAVY);
        label.setFont(label.getFont().deriveFont(Font.BOLD));
        return label;
    }

    /** Filled navy button (main actions). */
    public static JButton primaryButton(String text) {
        return new AdminButton(text, AdminButton.Style.PRIMARY);
    }

    /** Navy outline button (secondary actions). */
    public static JButton secondaryButton(String text) {
        return new AdminButton(text, AdminButton.Style.SECONDARY);
    }

    /** Navy-bordered text field. */
    public static void styleField(JTextField field) {
        field.setForeground(TEXT);
        field.setCaretColor(NAVY);
        field.setSelectionColor(NAVY);
        field.setSelectedTextColor(Color.WHITE);
        field.setBorder(fieldBorder());
    }

    public static Border fieldBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(NAVY),
                BorderFactory.createEmptyBorder(3, 6, 3, 6));
    }

    /** Navy header row, tinted selection, light grid. */
    public static void styleTable(JTable table) {
        table.setSelectionBackground(NAVY_TINT);
        table.setSelectionForeground(TEXT);
        table.setForeground(TEXT);
        table.setGridColor(new Color(0xEDF0F3));
        table.setShowVerticalLines(false);
        table.setIntercellSpacing(new Dimension(0, 1));
        JTableHeader header = table.getTableHeader();
        header.setDefaultRenderer(new HeaderRenderer());
        header.setPreferredSize(new Dimension(0, 28));
    }

    /** Navy header cells with a sort arrow. */
    private static class HeaderRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object value, boolean sel,
                                                       boolean focus, int row, int col) {
            String text = value == null ? "" : value.toString();
            RowSorter<?> sorter = t.getRowSorter();
            if (sorter != null && !sorter.getSortKeys().isEmpty()) {
                RowSorter.SortKey key = sorter.getSortKeys().get(0);
                if (key.getColumn() == t.convertColumnIndexToModel(col)) {
                    text += key.getSortOrder() == SortOrder.ASCENDING ? "  ▲"
                          : key.getSortOrder() == SortOrder.DESCENDING ? "  ▼" : "";
                }
            }
            super.getTableCellRendererComponent(t, text, false, false, row, col);
            setBackground(NAVY);
            setForeground(Color.WHITE);
            setFont(t.getFont().deriveFont(Font.BOLD));
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 0, 1, NAVY_HOVER),
                    BorderFactory.createEmptyBorder(0, 6, 0, 6)));
            return this;
        }
    }
}
