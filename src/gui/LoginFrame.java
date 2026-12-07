package gui;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.GridBagConstraints;
import java.awt.Insets;
import java.io.IOException;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Optional;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

import model.User;
import service.AuthService;
import service.TextFileAuthService;

/**
 * Shared login screen.
 * Users can log in but cannot register here.
 */
public class LoginFrame extends JFrame {

    private final AuthService authService;

    private final JTextField usernameField = new JTextField();

    private final JPasswordField passwordField = new JPasswordField();

    private final JLabel errorLabel = new JLabel(" ");

    public LoginFrame() {
        this(new TextFileAuthService(Paths.get("data", "users.txt")));
    }

    public LoginFrame(AuthService authService) {

        this.authService = authService;

        setTitle("SDAMS - Sign in");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        setSize(960, 600);
        setMinimumSize(new Dimension(700, 500));
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        // main heading.
        JPanel topBar = new JPanel(new BorderLayout());

        topBar.setBackground(new Color(30, 30, 30));

        topBar.setBorder(
                BorderFactory.createEmptyBorder(
                        11, 20, 11, 20));

        JLabel appName = new JLabel("SDAMS - Self Defence Academy");

        appName.setForeground(Color.WHITE);
        appName.setFont(
                new Font("SansSerif", Font.BOLD, 14));

        topBar.add(appName, BorderLayout.WEST);

        add(topBar, BorderLayout.NORTH);

        // background.
        JPanel background = new JPanel(new GridBagLayout());

        background.setBackground(
                new Color(242, 243, 245));

        // A single GridBagLayout keeps the logo centred and all inputs full width.
        JPanel card = new JPanel(new GridBagLayout());
        card.setBackground(Color.WHITE);
        card.setPreferredSize(new Dimension(380, 440));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(210, 214, 220)),
                BorderFactory.createEmptyBorder(26, 32, 26, 32)));

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1.0;

        JLabel logo = AcademyLogo.createLabel(96, 96);
        c.gridy = 0;
        c.fill = GridBagConstraints.NONE;
        c.anchor = GridBagConstraints.CENTER;
        c.insets = new Insets(0, 0, 14, 0);
        card.add(logo, c);

        JLabel heading = new JLabel("Sign in", SwingConstants.CENTER);
        heading.setFont(new Font("SansSerif", Font.BOLD, 22));
        c.gridy = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(0, 0, 20, 0);
        card.add(heading, c);

        // Every field uses the same grid column and stretches across the card.
        c.anchor = GridBagConstraints.WEST;
        c.gridy = 2;
        c.insets = new Insets(0, 0, 5, 0);
        card.add(fieldLabel("Username"), c);

        styleInput(usernameField);
        usernameField.setToolTipText("Example: stu001");
        c.gridy = 3;
        c.insets = new Insets(0, 0, 16, 0);
        card.add(usernameField, c);

        c.gridy = 4;
        c.insets = new Insets(0, 0, 5, 0);
        card.add(fieldLabel("Password"), c);

        styleInput(passwordField);
        c.gridy = 5;
        c.insets = new Insets(0, 0, 8, 0);
        card.add(passwordField, c);

        errorLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
        errorLabel.setForeground(new Color(185, 0, 0));
        c.gridy = 6;
        c.insets = new Insets(0, 0, 14, 0);
        card.add(errorLabel, c);

        JButton loginButton = new JButton("Login");
        loginButton.setBackground(new Color(30, 30, 30));
        loginButton.setForeground(Color.WHITE);
        loginButton.setFocusPainted(false);
        loginButton.setPreferredSize(new Dimension(280, 42));
        loginButton.addActionListener(event -> login());
        c.gridy = 7;
        c.insets = new Insets(0, 0, 0, 0);
        card.add(loginButton, c);

        background.add(card);

        add(background, BorderLayout.CENTER);

        // Allow the Enter key to submit the login form.
        getRootPane().setDefaultButton(loginButton);
    }

    /**
     * Creates a common field label.
     */
    private static JLabel fieldLabel(String text) {

        JLabel label = new JLabel(text);

        label.setFont(
                new Font("SansSerif", Font.PLAIN, 12));

        return label;
    }

    /**
     * Applies consistent sizing to input fields.
     */
    private static void styleInput(JTextField field) {

        field.setPreferredSize(new Dimension(280, 38));
    }

    /**
     * Validates the login fields, checks credentials,
     * and opens the correct dashboard.
     */
    private void login() {

        String username = usernameField.getText().trim();

        char[] password = passwordField.getPassword();

        try {

            // Clear previous error.
            errorLabel.setText(" ");

            // Validate required fields.
            if (username.isEmpty()
                    || password.length == 0) {

                errorLabel.setText(
                        "Username and password are required.");

                return;
            }

            // Validate username for invalid characters.
            if (username.contains("|")) {

                errorLabel.setText(
                        "Invalid username.");

                return;
            }

            // Authenticate against users.txt.
            Optional<User> result = authService.login(username, password);

            // Invalid credentials or INACTIVE account.
            if (!result.isPresent()) {

                errorLabel.setText(
                        "Username or password is incorrect.");

                return;
            }

            // Redirect to the authenticated role.
            DashboardFrame dashboard = new DashboardFrame(
                    result.get(),
                    () -> new LoginFrame(authService)
                            .setVisible(true));

            // Register modules belonging to the logged-in role.
            ModuleSetup.register(dashboard, result.get());

            // Open the dashboard.
            dashboard.setVisible(true);

            dispose();

        } catch (IOException ex) {

            errorLabel.setText(
                    "Unable to read users.txt.");

            // debug, dont delete
            ex.printStackTrace();

        } finally {

            // Clear the temporary password data.
            Arrays.fill(password, '\0');

            passwordField.setText("");
        }
    }
}