package canteen;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.awt.Color;

/**
 * Main:
 * entry point
 */
public class Main {
    public static void main(String[] args) {
        setupDraculaTheme();
        SwingUtilities.invokeLater(() -> new LoginWindow());
    }

    private static void setupDraculaTheme() {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.put("nimbusBase", new Color(68, 71, 90));
                    UIManager.put("nimbusBlueGrey", new Color(40, 42, 54));
                    UIManager.put("control", new Color(40, 42, 54));
                    UIManager.put("text", new Color(248, 248, 242));
                    UIManager.put("nimbusLightBackground", new Color(68, 71, 90)); // Text fields etc
                    UIManager.put("info", new Color(40, 42, 54));
                    UIManager.put("nimbusSelectionBackground", new Color(255, 85, 85)); // Red selection
                    UIManager.put("nimbusSelectedText", new Color(248, 248, 242));
                    // Checkboxes and general elements
                    UIManager.put("Button.background", new Color(68, 71, 90));
                    UIManager.put("Button.foreground", new Color(255, 85, 85));
                    
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception e) {
            // fallback to default
        }
    }
}
