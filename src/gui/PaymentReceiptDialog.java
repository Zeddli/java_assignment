package gui;

import java.awt.*;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import javax.swing.*;
import model.User;
import repository.UserRepository;
import service.PaymentReceipt;

/**
 * Additional feature for AD3: shows a formatted receipt for one payment and prints it.
 * "Print..." opens the operating system's print dialog, which also offers saving as PDF
 * (macOS: PDF button; Windows: "Microsoft Print to PDF").
 */
public class PaymentReceiptDialog extends JDialog {
    private static final DateTimeFormatter ISSUED =
            DateTimeFormatter.ofPattern("d MMMM yyyy, HH:mm", Locale.ENGLISH);

    private final ReceiptView view;

    public PaymentReceiptDialog(Window owner, PaymentReceipt receipt, String adminId) {
        super(owner, "Receipt · " + receipt.getPaymentId(), ModalityType.APPLICATION_MODAL);

        User admin = adminId == null ? null : new UserRepository().findById(adminId);
        String issuedBy = admin == null ? "SDAMS Administrator" : admin.getFullName() + " (" + admin.getId() + ")";
        view = new ReceiptView(receipt, issuedBy, LocalDateTime.now().format(ISSUED));

        // the receipt sits on a grey "desk" so it looks like a sheet of paper
        JPanel desk = new JPanel(new GridBagLayout());
        desk.setBackground(new Color(0xEEF1F4));
        desk.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        desk.add(view);
        JScrollPane scroll = new JScrollPane(desk);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        JButton btnPrint = new AdminButton("Print…", AdminButton.Style.PRIMARY);
        JButton btnClose = new AdminButton("Close");
        btnPrint.addActionListener(e -> print());
        btnClose.addActionListener(e -> dispose());
        btnPrint.setToolTipText("Print the receipt, or save it as a PDF from the print dialog");

        JLabel hint = AdminTheme.muted("Tip: pick \"Save as PDF\" when printing to keep a copy.");
        hint.setFont(hint.getFont().deriveFont(11.5f));
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        buttons.add(btnClose);
        buttons.add(btnPrint);
        JPanel south = new JPanel(new BorderLayout());
        south.setBorder(BorderFactory.createEmptyBorder(8, 12, 10, 12));
        south.add(hint, BorderLayout.WEST);
        south.add(buttons, BorderLayout.EAST);

        JPanel root = new JPanel(new BorderLayout());
        root.add(scroll, BorderLayout.CENTER);
        root.add(south, BorderLayout.SOUTH);
        setContentPane(root);
        getRootPane().setDefaultButton(btnPrint);
        // fit the receipt, but never taller than the screen
        int maxH = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds().height - 40;
        setSize(ReceiptView.W + 130, Math.min(ReceiptView.H + 110, maxH));
        setLocationRelativeTo(owner);
    }

    /** Opens the system print dialog and prints the receipt (one page). */
    private void print() {
        PrinterJob job = PrinterJob.getPrinterJob();
        job.setJobName("SDAMS receipt " + getTitle().replace("Receipt · ", ""));
        job.setPrintable(view); // POLYMORPHISM: PrinterJob only knows the Printable interface
        if (!job.printDialog()) return; // user cancelled
        try {
            job.print();
        } catch (PrinterException ex) {
            Dialogs.inform(this, "The receipt could not be printed:\n" + ex.getMessage(),
                    "Print failed", Dialogs.Kind.WARNING);
        }
    }

    /** For tests and screenshots: the component that is drawn and printed. */
    ReceiptView receiptView() { return view; }
}
