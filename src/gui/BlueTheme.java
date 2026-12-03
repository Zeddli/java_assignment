package gui;

import java.awt.Color;
import javax.swing.UIManager;
import javax.swing.plaf.ColorUIResource;

/** Shared blue and white Swing palette for every dashboard. */
public final class BlueTheme {
    public static final Color NAVY = new Color(21, 56, 112);
    public static final Color BLUE = new Color(37, 99, 235);
    public static final Color PALE = new Color(239, 246, 255);
    public static final Color BORDER = new Color(191, 219, 254);
    public static final Color INK = new Color(24, 49, 83);

    private BlueTheme() { }

    public static void install() {
        for (String key : new String[]{"Panel.background", "OptionPane.background", "Table.background", "TextField.background", "PasswordField.background", "TextArea.background", "Viewport.background", "ComboBox.background"}) {
            UIManager.put(key, new ColorUIResource(Color.WHITE));
        }
        for (String key : new String[]{"Label.foreground", "Table.foreground", "TextField.foreground", "PasswordField.foreground", "TextArea.foreground", "ComboBox.foreground", "Button.foreground"}) {
            UIManager.put(key, new ColorUIResource(INK));
        }
        UIManager.put("Button.background", new ColorUIResource(PALE));
        UIManager.put("TableHeader.background", new ColorUIResource(NAVY));
        UIManager.put("TableHeader.foreground", new ColorUIResource(Color.WHITE));
        UIManager.put("Table.selectionBackground", new ColorUIResource(BLUE));
        UIManager.put("Table.selectionForeground", new ColorUIResource(Color.WHITE));
        UIManager.put("Table.gridColor", new ColorUIResource(BORDER));
        UIManager.put("TextField.selectionBackground", new ColorUIResource(BLUE));
        UIManager.put("TextField.selectionForeground", new ColorUIResource(Color.WHITE));
    }
}
