package gui;

import java.awt.*;
import service.PaymentReceipt;

/**
 * Official receipt for one payment, laid out in the standard Malaysian receipt format:
 *
 *   [Letterhead: academy name, registration no., address, contact]   (from PrintableDocument)
 *   OFFICIAL RECEIPT                                   No. PAY001
 *   Date: 20 October 2026                    Payment method: Card
 *   Received with thanks from   Nurul Huda (STU001)
 *   The sum of                  Ringgit Malaysia Forty Only
 *   Being payment for           Taekwondo class (CLS001), date, time, room, instructor, booking
 *   Description / Amount table, TOTAL RM 40.00, PAID stamp
 *   Issued by ... / computer-generated, no signature required        (footer)
 *
 * INHERITANCE: extends the abstract PrintableDocument, which supplies the paper, letterhead,
 * footer and printing. POLYMORPHISM: overrides its abstract methods to supply receipt content.
 */
public class ReceiptView extends PrintableDocument {
    /** Receipt size in points (1/72 inch). */
    static final int W = 420, H = 600;
    private static final int LABEL_W = 152; // width of the left-hand label column

    private final PaymentReceipt r;
    private final String issuedBy;   // e.g. "Aisha Rahman (ADM001)"
    private final String issuedOn;   // e.g. "1 December 2026, 10:15"

    public ReceiptView(PaymentReceipt receipt, String issuedBy, String issuedOn) {
        super(W, H);
        this.r = receipt;
        this.issuedBy = issuedBy;
        this.issuedOn = issuedOn;
    }

    @Override
    protected String documentTitle() { return "OFFICIAL RECEIPT"; }

    @Override
    protected String documentReference() { return r.getPaymentId(); }

    @Override
    protected String[] footerLeft() {
        return new String[]{"Issued by " + issuedBy, "on " + issuedOn};
    }

    @Override
    protected String[] footerRight() {
        return new String[]{"This is a computer-generated receipt.", "No signature is required."};
    }

    @Override
    protected void drawBody(Graphics2D g, int top, int bottom) {
        int right = W - PAD, valueX = PAD + LABEL_W, valueW = right - valueX;
        int y = top;

        // date and payment method
        g.setColor(AdminTheme.TEXT_MUTED);
        text(g, "Date", PAD, y, Font.PLAIN, 10);
        textRight(g, "Payment method", right, y, Font.PLAIN, 10);
        g.setColor(AdminTheme.TEXT);
        text(g, longDate(r.getPaidAt()), PAD, y + 16, Font.BOLD, 12);
        textRight(g, r.getMethod(), right, y + 16, Font.BOLD, 12);
        y += 32;
        rule(g, PAD, right, y);
        y += 24;

        // standard receipt wording
        label(g, "Received with thanks from", y);
        g.setColor(AdminTheme.TEXT);
        y = wrap(g, r.getStudentName() + " (" + r.getStudentId() + ")", valueX, y, valueW, Font.BOLD, 12, 15);
        g.setColor(AdminTheme.TEXT_MUTED);
        text(g, fit(g, r.getStudentEmail(), Font.PLAIN, 10.5f, valueW), valueX, y, Font.PLAIN, 10.5f);
        y += 22;

        label(g, "The sum of", y);
        g.setColor(AdminTheme.TEXT);
        y = wrap(g, r.getAmountInWords(), valueX, y, valueW, Font.BOLD, 11.5f, 15) + 10;

        label(g, "Being payment for", y);
        g.setColor(AdminTheme.TEXT);
        text(g, fit(g, r.getDiscipline() + " class (" + r.getClassId() + ")", Font.BOLD, 12, valueW), valueX, y, Font.BOLD, 12);
        g.setColor(AdminTheme.TEXT_MUTED);
        text(g, fit(g, longDate(r.getClassDate()) + ", " + r.getStartTime() + "–" + r.getEndTime(),
                Font.PLAIN, 10.5f, valueW), valueX, y + 15, Font.PLAIN, 10.5f);
        text(g, fit(g, "Venue: " + r.getRoom(), Font.PLAIN, 10.5f, valueW), valueX, y + 29, Font.PLAIN, 10.5f);
        text(g, fit(g, "Instructor: " + r.getInstructorName(), Font.PLAIN, 10.5f, valueW), valueX, y + 43, Font.PLAIN, 10.5f);
        text(g, "Booking " + r.getBookingId(), valueX, y + 57, Font.PLAIN, 10.5f);
        y += 78;

        // amount table
        g.setColor(AdminTheme.ACCENT_TINT);
        g.fillRect(PAD, y, right - PAD, 24);
        g.setColor(AdminTheme.ACCENT);
        text(g, "Description", PAD + 8, y + 16, Font.BOLD, 11);
        textRight(g, "Amount (RM)", right - 8, y + 16, Font.BOLD, 11);
        y += 24;
        g.setColor(AdminTheme.TEXT);
        text(g, r.getDiscipline() + " class fee – " + r.getClassId(), PAD + 8, y + 18, Font.PLAIN, 11.5f);
        textRight(g, String.format("%,.2f", r.getAmount()), right - 8, y + 18, Font.PLAIN, 11.5f);
        y += 28;
        rule(g, PAD, right, y);
        g.setColor(AdminTheme.ACCENT);
        text(g, "TOTAL", PAD + 8, y + 22, Font.BOLD, 13);
        textRight(g, "RM " + String.format("%,.2f", r.getAmount()), right - 8, y + 22, Font.BOLD, 16);
        y += 34;
        rule(g, PAD, right, y);

        // status stamp
        stamp(g, r.getStatus(), right, Math.min(y + 18, bottom - 30));
    }

    /** Grey label in the left-hand column. */
    private static void label(Graphics2D g, String s, int y) {
        g.setColor(AdminTheme.TEXT_MUTED);
        text(g, s, PAD, y, Font.PLAIN, 10.5f);
    }

    /** Rounded green "PAID" stamp, right-aligned at the given top y. */
    private static void stamp(Graphics2D g, String status, int rightX, int y) {
        boolean paid = "PAID".equalsIgnoreCase(status);
        g.setFont(new Font("SansSerif", Font.BOLD, 14));
        int w = g.getFontMetrics().stringWidth(status) + 28, h = 28, x = rightX - w;
        g.setColor(paid ? AdminTheme.SUCCESS_BG : AdminTheme.NEUTRAL_BG);
        g.fillRoundRect(x, y, w, h, 10, 10);
        g.setColor(paid ? AdminTheme.SUCCESS : AdminTheme.NEUTRAL);
        g.setStroke(new BasicStroke(1.6f));
        g.drawRoundRect(x, y, w, h, 10, 10);
        g.drawString(status, x + 14, y + 19);
    }
}
