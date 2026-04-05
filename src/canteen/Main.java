package canteen;

import javax.swing.SwingUtilities;

/**
 * Main:
 * entry point
 */
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new LoginWindow());
    }
}
