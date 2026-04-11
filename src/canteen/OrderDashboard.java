package canteen;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class OrderDashboard extends JFrame {

    private static class ItemRow {
        int id;
        String name;
        double price;
        int stock;
        JCheckBox checkBox;
        JSpinner spinner;

        ItemRow(int id, String name, double price, int stock) {
            this.id = id;
            this.name = name;
            this.price = price;
            this.stock = stock;
            this.checkBox = new JCheckBox(name + "  (₹" + String.format("%.2f", price) + ")");
            // Max quantity capped at available stock
            this.spinner = new JSpinner(new SpinnerNumberModel(0, 0, stock, 1));
            this.spinner.setPreferredSize(new Dimension(55, 26));
            if (stock == 0) {
                this.checkBox.setEnabled(false);
                this.spinner.setEnabled(false);
            }
        }
    }

    private static final double TAX_RATE = 0.05;

    private List<ItemRow> itemRows = new ArrayList<>();
    private JLabel runningTotalLabel;
    private JTextField studentIdField;
    private JPanel itemsPanel;

    public OrderDashboard(String username) {
        setTitle("Canteen — Order Dashboard  [" + username + "]");
        setSize(560, 520);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));

        // TOP: student ID + nav buttons
        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.setBorder(BorderFactory.createEmptyBorder(8, 12, 4, 12));

        JPanel leftTop = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        leftTop.add(new JLabel("Student ID:"));
        studentIdField = new JTextField(14);
        leftTop.add(studentIdField);
        topPanel.add(leftTop, BorderLayout.WEST);

        JPanel rightTop = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton inventoryBtn = new JButton("Manage Inventory");
        JButton logoutBtn = new JButton("Log out");
        rightTop.add(inventoryBtn);
        rightTop.add(logoutBtn);
        topPanel.add(rightTop, BorderLayout.EAST);
        add(topPanel, BorderLayout.NORTH);

        // CENTER: food items list
        itemsPanel = new JPanel();
        itemsPanel.setLayout(new BoxLayout(itemsPanel, BoxLayout.Y_AXIS));
        itemsPanel.setBorder(new TitledBorder("Menu"));
        loadFoodItemsFromDB();
        add(new JScrollPane(itemsPanel), BorderLayout.CENTER);

        // BOTTOM: running total + place order
        JPanel bottomPanel = new JPanel(new BorderLayout(10, 0));
        bottomPanel.setBorder(BorderFactory.createEmptyBorder(8, 16, 12, 16));

        runningTotalLabel = new JLabel("Running Total: ₹0.00");
        runningTotalLabel.setFont(new Font("SansSerif", Font.BOLD, 15));
        bottomPanel.add(runningTotalLabel, BorderLayout.WEST);

        JButton placeOrderBtn = new JButton("Place Order");
        placeOrderBtn.setBackground(new Color(24, 95, 165));
        placeOrderBtn.setForeground(Color.WHITE);
        placeOrderBtn.setFocusPainted(false);
        bottomPanel.add(placeOrderBtn, BorderLayout.EAST);
        add(bottomPanel, BorderLayout.SOUTH);

        // Button actions
        placeOrderBtn.addActionListener(e -> handlePlaceOrder());
        inventoryBtn.addActionListener(e -> new InventoryWindow(this));
        logoutBtn.addActionListener(e -> {
            dispose();
            new LoginWindow();
        });

        setVisible(true);
    }

    /** Loads (or reloads) all food items from the DB into the menu panel. */
    public void loadFoodItemsFromDB() {
        itemRows.clear();
        itemsPanel.removeAll();

        try (Connection conn = DBConn.getConnection()) {
            String sql = "SELECT f.id, f.name, f.price, i.stock " +
                    "FROM food_items f JOIN inventory i ON f.id = i.food_item_id " +
                    "ORDER BY f.id";
            ResultSet rs = conn.createStatement().executeQuery(sql);

            while (rs.next()) {
                int id = rs.getInt("id");
                String name = rs.getString("name");
                double price = rs.getDouble("price");
                int stock = rs.getInt("stock");

                ItemRow row = new ItemRow(id, name, price, stock);
                itemRows.add(row);

                JPanel rowPanel = new JPanel(new BorderLayout());
                rowPanel.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));

                JLabel stockLabel = new JLabel("  stock: " + stock);
                stockLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
                stockLabel.setForeground(stock < 10 ? Color.RED : Color.GRAY);

                JPanel leftSide = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
                leftSide.add(row.checkBox);
                leftSide.add(stockLabel);

                JPanel rightSide = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
                rightSide.add(new JLabel("Qty: "));
                rightSide.add(row.spinner);

                rowPanel.add(leftSide, BorderLayout.WEST);
                rowPanel.add(rightSide, BorderLayout.EAST);
                itemsPanel.add(rowPanel);
                itemsPanel.add(new JSeparator());

                // Checkbox ticked → set qty to 1 if still at 0
                // Checkbox unticked → reset qty to 0
                row.checkBox.addActionListener(e -> {
                    if (row.checkBox.isSelected() && (int) row.spinner.getValue() == 0)
                        row.spinner.setValue(1);
                    if (!row.checkBox.isSelected())
                        row.spinner.setValue(0);
                    updateRunningTotal();
                });

                // Spinner changed → auto-check/uncheck box
                row.spinner.addChangeListener(e -> {
                    int qty = (int) row.spinner.getValue();
                    row.checkBox.setSelected(qty > 0);
                    updateRunningTotal();
                });
            }

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Could not load menu: " + ex.getMessage(),
                    "DB Error", JOptionPane.ERROR_MESSAGE);
        }

        itemsPanel.revalidate();
        itemsPanel.repaint();
    }

    private void updateRunningTotal() {
        double subtotal = 0;
        for (ItemRow row : itemRows) {
            if (row.checkBox.isSelected())
                subtotal += row.price * (int) row.spinner.getValue();
        }
        double total = subtotal * (1 + TAX_RATE);
        runningTotalLabel.setText(String.format("Running Total (incl. 5%% tax): ₹%.2f", total));
    }

    private void handlePlaceOrder() {
        String studentId = studentIdField.getText().trim();
        if (studentId.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter a Student ID.",
                    "Missing Info", JOptionPane.WARNING_MESSAGE);
            return;
        }

        List<ItemRow> selected = new ArrayList<>();
        for (ItemRow row : itemRows)
            if (row.checkBox.isSelected() && (int) row.spinner.getValue() > 0)
                selected.add(row);

        if (selected.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please select at least one item.",
                    "Nothing selected", JOptionPane.WARNING_MESSAGE);
            return;
        }

        double subtotal = 0;
        StringBuilder receipt = new StringBuilder();
        receipt.append(String.format("%-22s %5s  %8s%n", "Item", "Qty", "Amount"));
        receipt.append("-".repeat(38)).append("\n");

        for (ItemRow row : selected) {
            int qty = (int) row.spinner.getValue();
            double lineTotal = row.price * qty;
            subtotal += lineTotal;
            receipt.append(String.format("%-22s %5d  ₹%7.2f%n", row.name, qty, lineTotal));
        }

        double tax = subtotal * TAX_RATE;
        double total = subtotal + tax;
        receipt.append("-".repeat(38)).append("\n");
        receipt.append(String.format("%-22s %14s%n", "Subtotal", "₹" + String.format("%.2f", subtotal)));
        receipt.append(String.format("%-22s %14s%n", "Tax (5%)", "₹" + String.format("%.2f", tax)));
        receipt.append(String.format("%-22s %14s%n", "TOTAL", "₹" + String.format("%.2f", total)));

        JTextArea textArea = new JTextArea(receipt.toString());
        textArea.setFont(new Font("Monospaced", Font.PLAIN, 13));
        textArea.setEditable(false);

        int confirm = JOptionPane.showConfirmDialog(this, textArea,
                "Order Summary — Student: " + studentId,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (confirm == JOptionPane.OK_OPTION)
            saveOrderToDB(studentId, selected, total);
    }

    private void saveOrderToDB(String studentId, List<ItemRow> selected, double total) {
        try (Connection conn = DBConn.getConnection()) {
            conn.setAutoCommit(false);

            PreparedStatement txStmt = conn.prepareStatement(
                    "INSERT INTO transactions (student_id, total_amount) VALUES (?, ?)");
            txStmt.setString(1, studentId);
            txStmt.setDouble(2, total);
            txStmt.executeUpdate();

            PreparedStatement invStmt = conn.prepareStatement(
                    "UPDATE inventory SET stock = stock - ? WHERE food_item_id = ?");
            for (ItemRow row : selected) {
                invStmt.setInt(1, (int) row.spinner.getValue());
                invStmt.setInt(2, row.id);
                invStmt.executeUpdate();
            }

            conn.commit();
            JOptionPane.showMessageDialog(this,
                    "Order placed! Transaction saved & inventory updated.",
                    "Success", JOptionPane.INFORMATION_MESSAGE);

            resetForm();
            loadFoodItemsFromDB(); // refresh stock counts

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Failed to save order: " + ex.getMessage(),
                    "DB Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void resetForm() {
        studentIdField.setText("");
        for (ItemRow row : itemRows) {
            row.checkBox.setSelected(false);
            row.spinner.setValue(0);
        }
        runningTotalLabel.setText("Running Total: ₹0.00");
    }
}
