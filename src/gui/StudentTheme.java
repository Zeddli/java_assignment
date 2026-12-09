package gui;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;

/** Shared visual styling for Student screens; contains no booking or payment logic. */
public final class StudentTheme {

    private StudentTheme() { }

    public static final Color NAVY = AdminTheme.ACCENT;
    public static final Color HOVER = AdminTheme.ACCENT_HOVER;
    public static final Color TINT = AdminTheme.ACCENT_TINT;
    public static final Color BACKGROUND = new Color(0xF4F7FA);
    public static final Color TEXT = AdminTheme.TEXT;
    public static final Color MUTED = AdminTheme.TEXT_MUTED;
    public static final Color BORDER = AdminTheme.BORDER;
    public static final Font BODY = new Font("SansSerif", Font.PLAIN, 13);

    private static final BufferedImage LOGO = loadAsset("sda-logo.png");
    private static final BufferedImage WATERMARK = loadAsset("martial-arts-watermark.png");

    /** Load packaged resources or images relative to the project root. */
    private static BufferedImage loadAsset(String name) {
        String path = "assets/student/" + name;

        try {
            URL resource = StudentTheme.class.getResource("/" + path);

            if (resource != null) return ImageIO.read(resource);

            Path file = Path.of(path);

            if (Files.isRegularFile(file)) return ImageIO.read(file.toFile());

        } catch (IOException ex) {
            System.err.println("Unable to load Student artwork: " + name);
        }

        return null;
    }

    /** Reuse Admin button styling with improved Student disabled states. */
    public static JButton primaryButton(String text) {
        return new StudentButton(text, AdminButton.Style.PRIMARY);
    }

    public static JButton secondaryButton(String text) {
        return new StudentButton(text, AdminButton.Style.SECONDARY);
    }

    public static JButton dangerButton(String text) {
        return new StudentButton(text, AdminButton.Style.DANGER);
    }

    /** Preserve enabled styling and improve disabled text contrast. */
    private static final class StudentButton extends AdminButton {

        StudentButton(String text, AdminButton.Style style) {
            super(text, style);
        }

        @Override
        protected void paintComponent(Graphics graphics) {

            if (isEnabled()) {
                super.paintComponent(graphics);
                return;
            }

            Graphics2D g = (Graphics2D) graphics.create();

            try {
                g.setRenderingHint(
                        RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);

                g.setColor(new Color(0xE1E7EE));
                g.fillRoundRect(
                        0, 0, getWidth() - 1,
                        getHeight() - 1, 10, 10);

                g.setColor(new Color(0xBEC6D0));
                g.drawRoundRect(
                        0, 0, getWidth() - 1,
                        getHeight() - 1, 10, 10);

                g.setFont(getFont());
                g.setColor(new Color(0x526174));

                FontMetrics fm = g.getFontMetrics();
                String text = getText();

                int x = (getWidth() - fm.stringWidth(text)) / 2;
                int y = (getHeight() - fm.getHeight()) / 2
                        + fm.getAscent();

                g.drawString(text, x, y);

            } finally {
                g.dispose();
            }
        }
    }

    /** Match Admin table headers while preserving Student row spacing. */
    public static void styleTable(JTable table) {

        AdminTheme.styleTable(table, -1);

        table.setFont(BODY);
        table.setForeground(TEXT);
        table.setRowHeight(32);

        table.getTableHeader().setPreferredSize(new Dimension(0, 34));

        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {

            @Override
            public Component getTableCellRendererComponent(
                    JTable t, Object value,
                    boolean selected, boolean focused,
                    int row, int column) {

                super.getTableCellRendererComponent(
                        t, value, selected, focused, row, column);

                setBackground(selected ? TINT
                        : row % 2 == 0 ? Color.WHITE : BACKGROUND);

                setForeground(TEXT);
                setBorder(BorderFactory.createEmptyBorder(0, 9, 0, 7));

                return this;
            }
        });
    }

    /** A local Student page header, with a decorative watermark behind empty space. */
    public static JPanel pageHeader(String title, String subtitle) {
        return pageHeader(title, subtitle, null);
    }

    /** Same header with an optional component (e.g. greeting) on the right; the watermark moves left of it. */
    public static JPanel pageHeader(String title, String subtitle, JComponent east) {

        JPanel panel = new JPanel(new BorderLayout(12, 0)) {

            @Override
            protected void paintComponent(Graphics graphics) {

                super.paintComponent(graphics);

                if (WATERMARK == null) return;

                Graphics2D g = (Graphics2D) graphics.create();

                try {
                    g.setRenderingHint(
                            RenderingHints.KEY_INTERPOLATION,
                            RenderingHints.VALUE_INTERPOLATION_BICUBIC);

                    int h = Math.max(1, getHeight() - 8);

                    int w = Math.max(
                            1, h * WATERMARK.getWidth()
                            / WATERMARK.getHeight());

                    // Leave the heading readable on narrow windows.
                    if (getWidth() > 650) {

                        g.setComposite(
                                AlphaComposite.SrcOver.derive(0.60f));

                        g.drawImage(
                                WATERMARK,
                                getWidth() - w - 18
                                        - (east == null ? 0 : east.getWidth() + 12),
                                4, w, h, null);
                    }

                } finally {
                    g.dispose();
                }
            }
        };

        panel.setBackground(Color.WHITE);

        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 2, 0, NAVY),
                BorderFactory.createEmptyBorder(12, 14, 12, 14)));

        if (LOGO != null) {

            int height = 52;

            int width = Math.max(
                    1, height * LOGO.getWidth()
                    / LOGO.getHeight());

            JLabel logo = new JLabel(new ImageIcon(
                    LOGO.getScaledInstance(
                            width, height, Image.SCALE_SMOOTH)));

            panel.add(logo, BorderLayout.WEST);
        }

        JPanel textPanel = new JPanel(new GridLayout(2, 1, 0, 4));
        textPanel.setOpaque(false);

        JLabel heading = new JLabel(title);
        heading.setFont(BODY.deriveFont(Font.BOLD, 23f));
        heading.setForeground(NAVY);

        JLabel description = new JLabel(subtitle);
        description.setFont(BODY);
        description.setForeground(MUTED);

        textPanel.add(heading);
        textPanel.add(description);

        panel.add(textPanel, BorderLayout.CENTER);

        if (east != null) panel.add(east, BorderLayout.EAST);

        return panel;
    }
}