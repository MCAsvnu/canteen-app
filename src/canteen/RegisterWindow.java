package canteen;

import javax.swing.*;
import java.awt.*;
import java.sql.*;

/**
 * RegisterWindow: Lets a new staff member create an account.
 * Checks that the username isn't already taken, then inserts into 'users'
 * On success, shows a message and returns to LoginWindow
 * On failure, shows an error message
 */
public class RegisterWindow extends JFrame {

    private JTextField usernameField;
    private JPasswordField passwordField;
    private JPasswordField confirmField;
    private JLabel statusLabel;

    public RegisterWindow() {
        // Window setup
        setTitle("Canteen Portal — Register");
        setSize(380, 320);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);

        // Main panel with GridBagLayout for flexible layout
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(20, 30, 20, 30));
        add(panel);

        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(5, 0, 5, 0);

        // Title label
        JLabel title = new JLabel("Create Staff Account", SwingConstants.CENTER);
        title.setFont(new Font("SansSerif", Font.BOLD, 17));
        c.gridx = 0;
        c.gridy = 0;
        c.gridwidth = 2;
        panel.add(title, c);

        // Username
        c.gridwidth = 1;
        c.gridy = 1;
        c.gridx = 0;
        panel.add(new JLabel("Username:"), c);
        c.gridx = 1;
        usernameField = new JTextField(15);
        panel.add(usernameField, c);

        // Password
        c.gridx = 0;
        c.gridy = 2;
        panel.add(new JLabel("Password:"), c);
        c.gridx = 1;
        passwordField = new JPasswordField(15);
        panel.add(passwordField, c);

        // Confirm password
        c.gridx = 0;
        c.gridy = 3;
        panel.add(new JLabel("Confirm Password:"), c);
        c.gridx = 1;
        confirmField = new JPasswordField(15);
        panel.add(confirmField, c);

        // Register button
        JButton registerBtn = new JButton("Register");
        c.gridx = 0;
        c.gridy = 4;
        c.gridwidth = 2;
        panel.add(registerBtn, c);

        // Back to login link
        JButton backBtn = new JButton("Back to Login");
        backBtn.setFont(new Font("SansSerif", Font.PLAIN, 12));
        backBtn.setBorderPainted(false);
        backBtn.setContentAreaFilled(false);
        backBtn.setForeground(new Color(24, 95, 165));
        backBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        c.gridy = 5;
        panel.add(backBtn, c);

        // Status label for errors/success
        statusLabel = new JLabel(" ", SwingConstants.CENTER);
        statusLabel.setForeground(Color.RED);
        c.gridy = 6;
        panel.add(statusLabel, c);

        // Action listeners
        registerBtn.addActionListener(e -> attemptRegister());
        backBtn.addActionListener(e -> {
            dispose();
            new LoginWindow();
        });

        setVisible(true);
    }

    // Handles the registration logic: validation, DB checks, and insertion
    private void attemptRegister() {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword()).trim();
        String confirm = new String(confirmField.getPassword()).trim();

        // Client side validation
        if (username.isEmpty() || password.isEmpty()) {
            statusLabel.setText("All fields are required.");
            return;
        }
        if (username.length() < 3) {
            statusLabel.setText("Username must be at least 3 characters.");
            return;
        }
        if (password.length() < 4) {
            statusLabel.setText("Password must be at least 4 characters.");
            return;
        }
        if (!password.equals(confirm)) {
            statusLabel.setForeground(Color.RED);
            statusLabel.setText("Passwords do not match.");
            return;
        }

        try (Connection conn = DBConn.getConnection()) {

            // Check if username already exists
            PreparedStatement checkStmt = conn.prepareStatement(
                    "SELECT id FROM users WHERE username = ?");
            checkStmt.setString(1, username);
            ResultSet rs = checkStmt.executeQuery();

            if (rs.next()) {
                statusLabel.setForeground(Color.RED);
                statusLabel.setText("Username already taken. Choose another.");
                return;
            }

            // Insert new user
            PreparedStatement insertStmt = conn.prepareStatement(
                    "INSERT INTO users (username, password) VALUES (?, ?)");
            insertStmt.setString(1, username);
            insertStmt.setString(2, password);
            insertStmt.executeUpdate();

            // Show success, then go back to login
            JOptionPane.showMessageDialog(this,
                    "Account created! You can now log in.",
                    "Registered", JOptionPane.INFORMATION_MESSAGE);

            dispose();
            // Go back to login
            new LoginWindow();

        } catch (SQLException ex) {
            statusLabel.setForeground(Color.RED);
            statusLabel.setText("DB error: " + ex.getMessage());
        }
    }
}
