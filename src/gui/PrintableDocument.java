package gui;

import java.awt.*;
import java.awt.print.PageFormat;
import java.awt.print.Printable;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import javax.swing.JPanel;

/**
 * Base class for any official one-page document SDAMS can show and print.
 *
 * ABSTRACTION: it fixes WHAT every document has (paper, academy letterhead, title, reference,
 * body, footer) and leaves HOW the body looks to subclasses through abstract methods.
 * TEMPLATE METHOD: draw() always runs letterhead -> title -> body -> footer, in that order.
 * INHERITANCE: ReceiptView (and any future document, e.g. a statement) extends this class.
 * POLYMORPHISM: the same draw() is used by paintComponent (screen) and print (paper), and
 * PrinterJob calls print() through the Printable interface without knowing the subclass.
 */
public abstract class PrintableDocument extends JPanel implements Printable {
    protected static final Color LINE = new Color(0xDDE3EA);
    protected static final int PAD = 24;
    private static final DateTimeFormatter LONG_DATE = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH);
    private static final int LETTERHEAD_H = 82;

    private final int docWidth, docHeight;

    protected PrintableDocument(int width, int height) {
        this.docWidth = width;
        this.docHeight = height;
        setPreferredSize(new Dimension(width, height));
        setBackground(Color.WHITE);
    }

    // ---------- what each document must provide ----------

    /** Big title under the letterhead, e.g. "OFFICIAL RECEIPT". */
    protected abstract String documentTitle();

    /** Reference shown at the top right, e.g. the receipt number. */
    protected abstract String documentReference();

    /**
     * Draws the document's own content between {@code top} and {@code bottom}.
     * Text should stay between PAD and getDocWidth() - PAD.
     */
    protected abstract void drawBody(Graphics2D g, int top, int bottom);

    /** Lines printed at the bottom left (default: none). */
    protected String[] footerLeft() { return new String[0]; }

    /** Lines printed at the bottom right (default: none). */
    protected String[] footerRight() { return new String[0]; }

    public int getDocWidth() { return docWidth; }
    public int getDocHeight() { return docHeight; }

    // ---------- screen and paper share one drawing ----------

    @Override
    protected final void paintComponent(Graphics g) {
        super.paintComponent(g);
        draw((Graphics2D) g);
    }

    /** One page only, scaled down if needed to fit the printable area, centred horizontally. */
    @Override
    public final int print(Graphics g, PageFormat pf, int pageIndex) {
        if (pageIndex > 0) return NO_SUCH_PAGE;
        Graphics2D g2 = (Graphics2D) g.create();
        double scale = Math.min(1.0, Math.min(pf.getImageableWidth() / docWidth, pf.getImageableHeight() / docHeight));
        g2.translate(pf.getImageableX() + (pf.getImageableWidth() - docWidth * scale) / 2, pf.getImageableY());
        g2.scale(scale, scale);
        draw(g2);
        g2.dispose();
        return PAGE_EXISTS;
    }

    /** TEMPLATE METHOD: the fixed layout every document follows. */
    private void draw(Graphics2D g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int right = docWidth - PAD;

        // paper
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, docWidth, docHeight);
        g.setColor(LINE);
        g.drawRect(0, 0, docWidth - 1, docHeight - 1);

        // letterhead: issuer name, registration, address and contact
        g.setColor(AdminTheme.ACCENT);
        g.fillRect(0, 0, docWidth, LETTERHEAD_H);
        g.setColor(Color.WHITE);
        text(g, AcademyInfo.NAME, PAD, 28, Font.BOLD, 15);
        g.setColor(new Color(0xC9D6E3));
        text(g, AcademyInfo.REGISTRATION, PAD, 44, Font.PLAIN, 9.5f);
        text(g, fit(g, AcademyInfo.ADDRESS, Font.PLAIN, 9.5f, right - PAD), PAD, 58, Font.PLAIN, 9.5f);
        text(g, "Tel " + AcademyInfo.PHONE + "  ·  " + AcademyInfo.EMAIL, PAD, 72, Font.PLAIN, 9.5f);

        // title and reference
        int y = LETTERHEAD_H + 30;
        g.setColor(AdminTheme.ACCENT);
        text(g, documentTitle(), PAD, y, Font.BOLD, 16);
        g.setColor(AdminTheme.TEXT_MUTED);
        textRight(g, "No.", right - 70, y, Font.PLAIN, 10);
        g.setColor(AdminTheme.TEXT);
        textRight(g, documentReference(), right, y, Font.BOLD, 14);
        y += 12;
        g.setColor(AdminTheme.ACCENT);
        g.fillRect(PAD, y, right - PAD, 2);

        // body (subclass)
        int footerTop = docHeight - 52;
        drawBody(g, y + 22, footerTop - 10);

        // footer
        rule(g, PAD, right, footerTop);
        g.setColor(AdminTheme.TEXT_MUTED);
        String[] left = footerLeft(), rightLines = footerRight();
        for (int i = 0; i < left.length; i++) text(g, left[i], PAD, footerTop + 18 + i * 13, Font.PLAIN, 9.5f);
        for (int i = 0; i < rightLines.length; i++) {
            textRight(g, rightLines[i], right, footerTop + 18 + i * 13, Font.ITALIC, 9.5f);
        }
        g.dispose();
    }

    // ---------- drawing helpers for subclasses ----------

    protected static void text(Graphics2D g, String s, int x, int y, int style, float size) {
        g.setFont(font(style, size));
        g.drawString(s, x, y);
    }

    protected static void textRight(Graphics2D g, String s, int rightX, int y, int style, float size) {
        g.setFont(font(style, size));
        g.drawString(s, rightX - g.getFontMetrics().stringWidth(s), y);
    }

    protected static void rule(Graphics2D g, int x1, int x2, int y) {
        g.setColor(LINE);
        g.drawLine(x1, y, x2, y);
    }

    /** Shortens text with "..." so it never runs past maxWidth. */
    protected static String fit(Graphics2D g, String s, int style, float size, int maxWidth) {
        g.setFont(font(style, size));
        FontMetrics fm = g.getFontMetrics();
        if (fm.stringWidth(s) <= maxWidth) return s;
        while (s.length() > 1 && fm.stringWidth(s + "...") > maxWidth) s = s.substring(0, s.length() - 1);
        return s + "...";
    }

    /**
     * Draws text that wraps onto more lines when it is wider than maxWidth.
     * @return the baseline y of the line AFTER the last one drawn
     */
    protected static int wrap(Graphics2D g, String s, int x, int y, int maxWidth, int style, float size, int lineHeight) {
        g.setFont(font(style, size));
        FontMetrics fm = g.getFontMetrics();
        StringBuilder line = new StringBuilder();
        for (String word : s.split(" ")) {
            String candidate = line.length() == 0 ? word : line + " " + word;
            if (fm.stringWidth(candidate) > maxWidth && line.length() > 0) {
                g.drawString(line.toString(), x, y);
                y += lineHeight;
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(candidate);
            }
        }
        if (line.length() > 0) {
            g.drawString(line.toString(), x, y);
            y += lineHeight;
        }
        return y;
    }

    /** "2026-10-20" or "2026-10-20 10:00" -> "20 October 2026" (+ time). Unknown formats are left as they are. */
    protected static String longDate(String value) {
        if (value == null || value.length() < 10) return value == null ? "-" : value;
        try {
            String rest = value.length() > 10 ? value.substring(10) : "";
            return LocalDate.parse(value.substring(0, 10)).format(LONG_DATE) + (rest.isBlank() ? "" : "," + rest);
        } catch (DateTimeParseException e) {
            return value;
        }
    }

    private static Font font(int style, float size) {
        return new Font("SansSerif", style, Math.round(size)).deriveFont(size);
    }
}
