package gui;

import java.awt.*;
import java.time.LocalDate;
import java.util.List;
import javax.swing.*;
import javax.swing.border.Border;
import service.PaymentEntry;
import service.PaymentService;
import util.DataException;
import util.ValidationException;

/**
 * AD3 Payment Records: view and filter past payments made by students (read-only).
 * Filters: student ID or name, from date, to date, method. Filters combine (AND); blank ones are ignored.
 * Validation: dates must be yyyy-MM-dd and from-date cannot be after to-date. No add/edit/delete here.
 * Additional feature: "View receipt" (or double-click a row) opens a printable receipt for that payment.
 */
public class PaymentRecordsPanel extends JPanel {
    private static final Color ERROR = AdminTheme.ERROR;

    private final PaymentService service = new PaymentService();
    private final JTextField txtStudent = new HintTextField("e.g. STU001", 10);
    private final JTextField txtFrom = new HintTextField("yyyy-MM-dd", 8);
    private final JTextField txtTo = new HintTextField("yyyy-MM-dd", 8);
    private final JComboBox<String> cmbMethod = new JComboBox<>();
    private final JLabel lblError = new JLabel(" ");
    private final JLabel lblCount = new JLabel(" ");
    private final JLabel lblTotal = new JLabel("RM 0.00");
    private final SortableTable table =
            new SortableTable("Payment ID", "Student", "Class", "Method", "Paid on", "Amount (RM)");
    private final Border normalBorder = txtFrom.getBorder();
    private final WelcomeHeader welcome;
    private final String adminId;
    private final JButton btnReceipt = new AdminButton("View receipt");

    public PaymentRecordsPanel(String adminId) {
        this.adminId = adminId;
        setLayout(new BorderLayout(10, 12));
        AdminTheme.stylePage(this);

        welcome = new WelcomeHeader(adminId, "Payment Records",
                "View and filter past payments made by students (read-only)");

        cmbMethod.addItem("All");
        for (String m : PaymentService.METHODS) cmbMethod.addItem(m);
        txtStudent.setToolTipText("e.g. STU001 or Nurul");
        txtFrom.setToolTipText("yyyy-MM-dd");
        txtTo.setToolTipText("yyyy-MM-dd");

        JButton btnFilter = new AdminButton("Filter", AdminButton.Style.PRIMARY);
        JButton btnReset = new AdminButton("Reset");
        btnFilter.addActionListener(e -> applyFilter());
        btnReset.addActionListener(e -> reset());
        for (JTextField f : new JTextField[]{txtStudent, txtFrom, txtTo}) f.addActionListener(e -> applyFilter());

        JPanel filters = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(0, 0, 2, 6);
        c.anchor = GridBagConstraints.WEST;
        String[] labels = {"Student ID or name", "From date", "To date", "Method"};
        JComponent[] inputs = {txtStudent, txtFrom, txtTo, cmbMethod};
        for (int i = 0; i < labels.length; i++) {
            c.gridx = i; c.gridy = 0; filters.add(new JLabel(labels[i]), c);
            c.gridy = 1; c.fill = GridBagConstraints.HORIZONTAL; filters.add(inputs[i], c);
            c.fill = GridBagConstraints.NONE;
        }
        c.gridy = 1; c.gridx = 4; filters.add(btnFilter, c);
        c.gridx = 5; filters.add(btnReset, c);

        lblError.setForeground(ERROR);

        AdminTheme.card(filters);
        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        for (JComponent comp : new JComponent[]{welcome, (JComponent) Box.createVerticalStrut(12), filters, lblError}) {
            comp.setAlignmentX(LEFT_ALIGNMENT);
            header.add(comp);
        }

        lblTotal.setFont(lblTotal.getFont().deriveFont(Font.BOLD, 14f));
        lblTotal.setForeground(AdminTheme.ACCENT);
        JPanel totalBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        totalBox.add(new JLabel("Total of rows shown:"));
        totalBox.add(lblTotal);
        // receipt button: enabled only while a payment is selected
        btnReceipt.setEnabled(false);
        btnReceipt.setToolTipText("Open a printable receipt for the selected payment (or double-click the row)");
        btnReceipt.addActionListener(e -> openReceipt());
        table.getSelectionModel().addListSelectionListener(e -> btnReceipt.setEnabled(table.getSelectedRow() >= 0));
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2 && table.getSelectedRow() >= 0) openReceipt();
            }
        });

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        left.add(btnReceipt);
        lblCount.setForeground(AdminTheme.TEXT_MUTED);
        left.add(lblCount);
        JPanel footer = new JPanel(new BorderLayout());
        footer.add(left, BorderLayout.WEST);
        footer.add(totalBox, BorderLayout.EAST);

        table.setColumnWidths(80, 150, 130, 110, 90, 90);
        AdminTheme.styleTable(table, -1);
        add(header, BorderLayout.NORTH);
        JPanel tableCard = AdminTheme.card(new JPanel(new BorderLayout(0, 8)));
        tableCard.add(AdminTheme.tableScroll(table), BorderLayout.CENTER);
        footer.setOpaque(false);
        left.setOpaque(false);
        totalBox.setOpaque(false);
        tableCard.add(footer, BorderLayout.SOUTH);
        add(tableCard, BorderLayout.CENTER);

        // refresh every time the screen is opened, so new student payments appear
        addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentShown(java.awt.event.ComponentEvent e) { welcome.refresh(); applyFilter(); }
        });
        applyFilter();
    }

    private void applyFilter() {
        lblError.setText(" ");
        txtFrom.setBorder(normalBorder);
        txtTo.setBorder(normalBorder);
        try {
            List<PaymentEntry> rows = service.filter(txtStudent.getText(), txtFrom.getText(),
                    txtTo.getText(), (String) cmbMethod.getSelectedItem());
            List<Object[]> data = new java.util.ArrayList<>();
            for (PaymentEntry p : rows) {
                data.add(new Object[]{p.getPaymentId(), p.getStudentLabel(), p.getClassLabel(),
                        p.getMethod(), p.getPaidDate(), p.getAmount()});
            }
            table.setRows(data);
            lblCount.setText(rows.isEmpty() ? "No records found"
                    : rows.size() + " payment" + (rows.size() == 1 ? "" : "s") + " shown · double-click a row for its receipt");
            lblTotal.setText(String.format("RM %,.2f", PaymentService.total(rows)));
        } catch (ValidationException ex) {
            lblError.setText(ex.getMessage());
            JTextField bad = "to".equals(ex.getField()) ? txtTo : txtFrom;
            bad.setBorder(BorderFactory.createLineBorder(ERROR, 2));
            bad.requestFocusInWindow();
        } catch (DataException ex) {
            lblError.setText("Could not read the data files: " + ex.getMessage());
        }
    }

    /** Opens the receipt of the selected payment. */
    private void openReceipt() {
        Object id = table.selectedValue(0);
        if (id == null) return;
        try {
            new PaymentReceiptDialog(SwingUtilities.getWindowAncestor(this),
                    service.receiptFor((String) id), adminId).setVisible(true);
        } catch (ValidationException | DataException ex) {
            lblError.setText(ex.getMessage());
        }
    }

    /** Shows only payments between two dates (used when a bar on the Overview chart is clicked). */
    public void showRange(LocalDate from, LocalDate to) {
        txtStudent.setText("");
        txtFrom.setText(from.toString());
        txtTo.setText(to.toString());
        cmbMethod.setSelectedIndex(0);
        applyFilter();
    }

    private void reset() {
        txtStudent.setText("");
        txtFrom.setText("");
        txtTo.setText("");
        cmbMethod.setSelectedIndex(0);
        applyFilter();
    }
}
