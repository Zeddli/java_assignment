package gui;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import javax.imageio.ImageIO;
import javax.swing.*;
import model.Booking;
import model.Payment;
import model.User;
import repository.BookingRepository;
import service.PaymentReceipt;
import service.PaymentService;
import util.ValidationException;

/** Displays and prints a Student's own payment receipt without modifying payment records. */
public class StudentPaymentReceiptDialog extends JDialog {
    private static final DateTimeFormatter ISSUED =
            DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.ENGLISH);

    public StudentPaymentReceiptDialog(Window owner, User student, Payment payment) {
        super(owner, "Payment Receipt", Dialog.ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        buildInterface(student, payment);
        Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setSize(Math.min(680, screen.width), Math.min(815, screen.height - 40));
        setLocationRelativeTo(owner);
    }

    private void buildInterface(User student, Payment payment) {
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBackground(StudentTheme.BACKGROUND);
        root.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        root.add(StudentTheme.pageHeader("Payment Receipt", "Official payment record"), BorderLayout.NORTH);

        JButton printButton = StudentTheme.primaryButton("Print Receipt");
        JButton closeButton = StudentTheme.secondaryButton("Close");
        // Closing is available even if the receipt cannot be displayed.
        closeButton.addActionListener(e -> dispose());
        printButton.setEnabled(false);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(closeButton);
        buttons.add(printButton);
        JPanel footer = new JPanel(new BorderLayout(8, 0));
        footer.setOpaque(false);
        JLabel hint = new JLabel("Print or choose Microsoft Print to PDF.");
        hint.setForeground(StudentTheme.MUTED);
        hint.setFont(StudentTheme.BODY.deriveFont(11f));
        footer.add(hint, BorderLayout.CENTER);
        footer.add(buttons, BorderLayout.EAST);
        root.add(footer, BorderLayout.SOUTH);
        setContentPane(root);

        // Verify ownership before requesting details and again after loading the record.
        if (student == null || payment == null || !student.getId().equals(payment.getStudentId())) {
            showUnavailable(root, "Access denied.");
            return;
        }
        try {
            PaymentReceipt receipt = new PaymentService().receiptFor(payment.getId());
            Booking booking = new BookingRepository().findById(receipt.getBookingId());
            if (!student.getId().equals(receipt.getStudentId())
                    || (booking != null && !student.getId().equals(booking.getStudentId()))) {
                showUnavailable(root, "Access denied.");
                return;
            }
            StudentReceiptView view = new StudentReceiptView(receipt);
            JPanel desk = new JPanel(new GridBagLayout());
            desk.setBackground(StudentTheme.BACKGROUND);
            desk.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
            desk.add(view);
            JScrollPane scroll = new JScrollPane(desk);
            scroll.setBorder(BorderFactory.createLineBorder(StudentTheme.BORDER));
            scroll.getVerticalScrollBar().setUnitIncrement(16);
            root.add(scroll, BorderLayout.CENTER);
            printButton.addActionListener(e -> printReceipt(view, receipt.getPaymentId()));
            printButton.setEnabled(true);
        } catch (ValidationException | RuntimeException ex) {
            showUnavailable(root, "The payment receipt could not be loaded.");
        }
    }

    private void showUnavailable(JPanel root, String message) {
        JLabel label = new JLabel(message, SwingConstants.CENTER);
        label.setForeground(AdminTheme.ERROR);
        label.setFont(StudentTheme.BODY);
        root.add(label, BorderLayout.CENTER);
    }

    /** Print the same document drawn on screen, using the shared Printable contract. */
    private void printReceipt(StudentReceiptView view, String paymentId) {
        try {
            PrinterJob job = PrinterJob.getPrinterJob();
            job.setJobName("SDAMS receipt " + paymentId);
            job.setPrintable(view);
            if (job.printDialog()) job.print();
        } catch (PrinterException | RuntimeException ex) {
            JOptionPane.showMessageDialog(this, "Unable to print receipt: " + ex.getMessage(),
                    "Printing Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Reuse the group's document template; draw Student-specific content and branding. */
    private static final class StudentReceiptView extends PrintableDocument {
        private static final int W = 500, H = 650;
        private static final BufferedImage LOGO = loadLogo();
        private final PaymentReceipt receipt;
        private final String issuedOn = LocalDateTime.now().format(ISSUED);

        StudentReceiptView(PaymentReceipt receipt) {
            super(W, H);
            this.receipt = receipt;
        }

        @Override protected String documentTitle() { return "OFFICIAL RECEIPT"; }
        @Override protected String documentReference() { return receipt.getPaymentId(); }
        @Override protected String[] footerLeft() {
            return new String[]{"Student copy", "Viewed on " + issuedOn};
        }
        @Override protected String[] footerRight() {
            return new String[]{"Computer-generated receipt.", "No signature required."};
        }

        @Override protected void drawBody(Graphics2D g, int top, int bottom) {
            int right = W - PAD;
            int left = PAD;
            int mid = W / 2 + 5;
            int columnWidth = (W - 2 * PAD) / 2 - 12;
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            if (LOGO != null) {
                int h = 56, w = Math.max(1, h * LOGO.getWidth() / LOGO.getHeight());
                g.drawImage(LOGO, left, top - 6, w, h, null);
                left += w + 12;
            }
            g.setColor(StudentTheme.NAVY);
            text(g, "Student payment", left, top + 16, Font.BOLD, 16);
            g.setColor(StudentTheme.MUTED);
            text(g, "Self Defence Academy", left, top + 34, Font.PLAIN, 11);
            drawStatus(g, right, top + 4);
            rule(g, PAD, right, top + 62);

            section(g, "PAYMENT DETAILS", top + 83);
            field(g, "Payment date", longDate(receipt.getPaidAt()), PAD, top + 105, columnWidth);
            field(g, "Payment method", receipt.getMethod(), mid, top + 105, columnWidth);
            field(g, "Student", receipt.getStudentName(), PAD, top + 151, columnWidth);
            field(g, "Student ID", receipt.getStudentId(), mid, top + 151, columnWidth);
            rule(g, PAD, right, top + 185);

            section(g, "TRAINING DETAILS", top + 207);
            field(g, "Class", receipt.getDiscipline() + " (" + receipt.getClassId() + ")", PAD, top + 229, columnWidth);
            field(g, "Booking ID", receipt.getBookingId(), mid, top + 229, columnWidth);
            field(g, "Class date / time", longDate(receipt.getClassDate()) + ", " + receipt.getStartTime()
                    + "–" + receipt.getEndTime(), PAD, top + 275, columnWidth);
            field(g, "Venue / Instructor", receipt.getRoom() + " / " + receipt.getInstructorName(), mid, top + 275, columnWidth);

            int y = top + 315;
            g.setColor(StudentTheme.NAVY);
            g.fillRoundRect(PAD, y, right - PAD, 53, 10, 10);
            g.setColor(Color.WHITE);
            text(g, "TOTAL PAID", PAD + 14, y + 31, Font.BOLD, 13);
            textRight(g, "RM " + String.format(Locale.ROOT, "%,.2f", receipt.getAmount()),
                    right - 14, y + 32, Font.BOLD, 22);
            g.setColor(StudentTheme.MUTED);
            double amount = receipt.getAmount();
            if (Double.isFinite(amount) && amount >= 0 && amount <= 999999.99) {
                wrap(g, receipt.getAmountInWords(), PAD, y + 72, right - PAD, Font.PLAIN, 11, 14);
            }
            g.setColor(StudentTheme.NAVY);
            text(g, "Thank you for your payment.", PAD, bottom - 8, Font.BOLD, 11);
        }

        private void section(Graphics2D g, String title, int y) {
            g.setColor(StudentTheme.NAVY);
            text(g, title, PAD, y, Font.BOLD, 11);
        }

        private void field(Graphics2D g, String label, String value, int x, int y, int width) {
            g.setColor(StudentTheme.MUTED);
            text(g, label, x, y, Font.PLAIN, 10);
            g.setColor(StudentTheme.TEXT);
            text(g, fit(g, value, Font.BOLD, 11.5f, width), x, y + 16, Font.BOLD, 11.5f);
        }

        private void drawStatus(Graphics2D g, int right, int y) {
            boolean paid = "PAID".equalsIgnoreCase(receipt.getStatus());
            String status = receipt.getStatus();

            g.setFont(StudentTheme.BODY.deriveFont(Font.BOLD, 14f));

            int w = Math.min(110, Math.max(76,
                    g.getFontMetrics().stringWidth(status) + 22));

            int h = 30;
            int x = right - w;

            g.setColor(paid ? AdminTheme.SUCCESS_BG : AdminTheme.NEUTRAL_BG);
            g.fillRoundRect(x, y, w, h, 10, 10);

            g.setColor(paid ? AdminTheme.SUCCESS : AdminTheme.NEUTRAL);
            g.drawRoundRect(x, y, w, h, 10, 10);

            // Centre the status text horizontally and vertically.
            String label = fit(g, status, Font.BOLD, 14, w - 14);
            FontMetrics fm = g.getFontMetrics();

            int textX = x + (w - fm.stringWidth(label)) / 2;
            int textY = y + (h - fm.getHeight()) / 2 + fm.getAscent();

            g.drawString(label, textX, textY);
        }

        /** Keep the receipt usable when the optional logo asset is unavailable. */
        private static BufferedImage loadLogo() {
            String name = "assets/student/sda-logo.png";
            try {
                URL url = StudentReceiptView.class.getResource("/" + name);
                if (url != null) return ImageIO.read(url);
                Path file = Path.of(name);
                if (Files.isRegularFile(file)) return ImageIO.read(file.toFile());
            } catch (IOException ex) {
                System.err.println("Unable to load receipt logo.");
            }
            return null;
        }
    }
}
