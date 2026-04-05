package canteen;

import javax.swing.*;
import java.awt.*;
import java.sql.*;

/*
LoginWindow:
- Login form for staff
- Connects to DB to verify credentials
- registers new staff via RegisterWindow
- On success, opens OrderDashboard
- On failure, shows error message
- Provides feedback on success/failure
*/
public class LoginWindow extends JFrame {

    private JTextField usernameField;
    private JPasswordField passwordField;
    private JLabel statusLabel;

    public LoginWindow() {
        // Window setup
        setTitle("Canteen Portal — Staff Login");
        setSize(360, 290);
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
        JLabel title = new JLabel("Staff Login", SwingConstants.CENTER);
        title.setFont(new Font("SansSerif", Font.BOLD, 18));
        c.gridx = 0;
        c.gridy = 0;
        c.gridwidth = 2;
        panel.add(title, c);

        // Username and password fields
        c.gridwidth = 1;
        c.gridy = 1;
        c.gridx = 0;
        panel.add(new JLabel("Username:"), c);
        c.gridx = 1;
        usernameField = new JTextField(15);
        panel.add(usernameField, c);

        c.gridx = 0;
        c.gridy = 2;
        panel.add(new JLabel("Password:"), c);
        c.gridx = 1;
        passwordField = new JPasswordField(15);
        panel.add(passwordField, c);

        // Login button
        JButton loginBtn = new JButton("Sign In");
        c.gridx = 0;
        c.gridy = 3;
        c.gridwidth = 2;
        panel.add(loginBtn, c);

        // Register button styled as a link
        JButton registerBtn = new JButton("New staff? Register here");
        registerBtn.setFont(new Font("SansSerif", Font.PLAIN, 12));
        registerBtn.setBorderPainted(false);
        registerBtn.setContentAreaFilled(false);
        registerBtn.setForeground(new Color(24, 95, 165));
        registerBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        c.gridy = 4;
        panel.add(registerBtn, c);

        // Status label for feedback
        statusLabel = new JLabel(" ", SwingConstants.CENTER);
        statusLabel.setForeground(Color.RED);
        c.gridy = 5;
        panel.add(statusLabel, c);

        // Action listeners
        loginBtn.addActionListener(e -> attemptLogin());
        passwordField.addActionListener(e -> attemptLogin());

        registerBtn.addActionListener(e -> {
            dispose();
            new RegisterWindow();
        });

        // Show the window
        setVisible(true);
    }

    // Attempt to log in with the provided credentials
    private void attemptLogin() {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword()).trim();

        if (username.isEmpty() || password.isEmpty()) {
            statusLabel.setText("Please fill in both fields.");
            return;
        }

        try (Connection conn = DBConn.getConnection()) {
            // Use a prepared statement to prevent SQL injection
            PreparedStatement stmt = conn.prepareStatement(
                    "SELECT id FROM users WHERE username = ? AND password = ?");
            stmt.setString(1, username);
            stmt.setString(2, password);
            ResultSet rs = stmt.executeQuery();

            // If a record is found, login is successful
            if (rs.next()) {
                statusLabel.setForeground(new Color(0, 128, 0));
                statusLabel.setText("Login successful!");
                new OrderDashboard(username);
                dispose();
            } else {
                // Login failed
                statusLabel.setForeground(Color.RED);
                statusLabel.setText("Invalid username or password.");
            }

        } catch (SQLException ex) {
            // Handle DB connection errors
            statusLabel.setText("DB error: " + ex.getMessage());
        }
    }
}
