package gui;

import java.awt.Dimension;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.SwingConstants;

/** Shared SDA artwork for the login page and Manager dashboard. */
public final class AcademyLogo {
    private static final String PATH = "assets/student/sda-logo.png";
    private static final BufferedImage IMAGE = loadImage();

    private AcademyLogo() { }

    private static BufferedImage loadImage() {
        try {
            URL resource = AcademyLogo.class.getResource("/" + PATH);
            if (resource != null) return ImageIO.read(resource);

            // Eclipse's default working directory is typically the project root.
            Path file = Path.of(PATH);
            if (Files.isRegularFile(file)) return ImageIO.read(file.toFile());
        } catch (IOException ex) {
            System.err.println("Could not load SDA logo: " + ex.getMessage());
        }
        return null;
    }

    /** Create a correctly proportioned logo that fits within the supplied size. */
    public static JLabel createLabel(int maxWidth, int maxHeight) {
        if (maxWidth <= 0 || maxHeight <= 0) {
            throw new IllegalArgumentException("Logo dimensions must be positive");
        }
        JLabel label = new JLabel("SDA", SwingConstants.CENTER);
        label.setOpaque(false);
        label.setToolTipText("Self Defence Academy");
        Dimension size = new Dimension(maxWidth, maxHeight);
        label.setPreferredSize(size);
        label.setMinimumSize(size);
        label.setMaximumSize(size);

        if (IMAGE != null && IMAGE.getWidth() > 0 && IMAGE.getHeight() > 0) {
            double scale = Math.min((double) maxWidth / IMAGE.getWidth(),
                    (double) maxHeight / IMAGE.getHeight());
            int width = Math.max(1, (int) Math.round(IMAGE.getWidth() * scale));
            int height = Math.max(1, (int) Math.round(IMAGE.getHeight() * scale));
            Image scaled = IMAGE.getScaledInstance(width, height, Image.SCALE_SMOOTH);
            label.setText(null);
            label.setIcon(new ImageIcon(scaled));
        }
        return label;
    }
}
