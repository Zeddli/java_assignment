package gui;

import java.awt.*;
import java.awt.event.*;
import java.util.Locale;
import javax.swing.*;
import service.InstructorService;
import model.User;
import util.DataException;
import util.ValidationException;

/** Common searchable table layout and error handling for instructor screens. */
public abstract class InstructorPanel extends JPanel {
    protected final InstructorService service;
    protected final SortableTable table;
    protected final JTextField search = new HintTextField("Search records", 18);
    protected final JLabel message = new JLabel(" ");
    protected final JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
    protected InstructorPanel(User user, String title, String... columns) {
        service = new InstructorService(user);
        table = new SortableTable(columns);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        for (int i = 0; i < columns.length; i++) table.getColumnModel().getColumn(i).setPreferredWidth(115);
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        setBackground(Color.WHITE);
        InstructorTheme.styleTable(table);
        InstructorTheme.styleField(search);
        JLabel heading = InstructorTheme.heading(title);
        JPanel top = new JPanel(new BorderLayout(0, 8)); top.setOpaque(false); top.add(heading, BorderLayout.NORTH);
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT)); filters.setOpaque(false);
        filters.add(InstructorTheme.fieldLabel("Search:")); filters.add(search);
        JButton find = InstructorTheme.primaryButton("Search"), refresh = InstructorTheme.secondaryButton("Show all");
        filters.add(find); filters.add(refresh); top.add(filters, BorderLayout.CENTER);
        find.addActionListener(e -> reload()); search.addActionListener(e -> reload());
        refresh.addActionListener(e -> { search.setText(""); reload(); });
        JScrollPane scroll = new JScrollPane(table);
        scroll.setColumnHeaderView(table.getTableHeader());
        scroll.setBorder(BorderFactory.createLineBorder(InstructorTheme.BORDER));
        scroll.getViewport().setBackground(Color.WHITE);
        add(top, BorderLayout.NORTH); add(scroll, BorderLayout.CENTER);
        JPanel bottom = new JPanel(new BorderLayout()); bottom.setOpaque(false);
        actions.setOpaque(false); bottom.add(actions, BorderLayout.NORTH);
        message.setPreferredSize(new Dimension(100, 38));
        bottom.add(message, BorderLayout.SOUTH); add(bottom, BorderLayout.SOUTH);
        addComponentListener(new ComponentAdapter() {
            @Override public void componentShown(ComponentEvent e) { reload(); }
        });
    }
    protected abstract void loadRows();
    protected final void reload() {
        runAction(() -> { table.clearRows(); loadRows(); });
    }
    protected final boolean matches(Object... values) {
        String q = search.getText().trim().toLowerCase(Locale.ROOT);
        for (Object v : values) if (String.valueOf(v).toLowerCase(Locale.ROOT).contains(q)) return true;
        return false;
    }
    protected final String selectedId() throws ValidationException {
        Object id = table.selectedValue(0);
        if (id == null) throw new ValidationException("Select a record first.");
        return id.toString();
    }
    @FunctionalInterface protected interface Action { void execute() throws ValidationException; }
    protected final void runAction(Action action) {
        try { action.execute(); }
        catch (ValidationException | DataException ex) {
            message.setForeground(InstructorTheme.ERROR); message.setText(html(ex.getMessage()));
        }
    }
    protected final void button(String title, boolean selectionRequired, Action action) {
        JButton button = InstructorTheme.primaryButton(title); actions.add(button);
        if (selectionRequired) {
            button.setEnabled(false);
            table.getSelectionModel().addListSelectionListener(e -> button.setEnabled(table.getSelectedRow() >= 0));
        }
        button.addActionListener(e -> runAction(action));
    }
    private static String html(String text) {
        return "<html>" + text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;") + "</html>";
    }
    protected final void info(String text) { message.setForeground(InstructorTheme.SUCCESS); message.setText(html(text)); }
    protected final boolean confirm(String text) {
        return JOptionPane.showConfirmDialog(this, text, "Confirm", JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
    }
    protected final void field(JPanel form, String label, JComponent input) {
        if (input instanceof JTextField) InstructorTheme.styleField((JTextField) input);
        form.add(InstructorTheme.fieldLabel(label)); form.add(input);
    }
}
