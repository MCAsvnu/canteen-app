package canteen;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;

/**
 * InventoryWindow: Opened from the Order Dashboard.
 *
 * Staff can:
 * 1. See all items with current stock
 * 2. Increase or decrease stock for any item
 * 3. Add a brand-new food item (inserted into food_items + inventory)
 *
 * When this window is closed, it calls dashboard.loadFoodItemsFromDB()
 * so the menu reflects any changes immediately.
 */
public class InventoryWindow extends JFrame {

    private OrderDashboard dashboard; // reference to refresh the menu on close
    private JTable table;
    private DefaultTableModel tableModel;

    // Column indices — makes the code easier to read than magic numbers
    private static final int COL_ID = 0;
    private static final int COL_NAME = 1;
    private static final int COL_PRICE = 2;
    private static final int COL_STOCK = 3;

    public InventoryWindow(OrderDashboard dashboard) {
        this.dashboard = dashboard;

        // Window setup
        setTitle("Inventory Management");
        setSize(620, 460);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE); // don't exit the whole app
        setLocationRelativeTo(dashboard);
        setLayout(new BorderLayout(10, 10));

        // Table setup
        String[] columns = { "ID", "Item Name", "Price (₹)", "Stock" };
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false; // all editing done via buttons below, not inline
            }
        };
        table = new JTable(tableModel);
        table.setRowHeight(26);
        table.getColumnModel().getColumn(COL_ID).setMaxWidth(40);
        table.getColumnModel().getColumn(COL_STOCK).setMaxWidth(70);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        loadInventoryData();
        add(new JScrollPane(table), BorderLayout.CENTER);

        // Bottom button bar
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));

        JButton addStockBtn    = new JButton("+ Add Stock");
        JButton reduceStockBtn  = new JButton("- Reduce Stock");
        JButton setStockBtn     = new JButton("Set Stock");
        JButton addItemBtn      = new JButton("Add New Item");
        JButton deleteItemBtn   = new JButton("Delete Item");
        JButton refreshBtn      = new JButton("Refresh");

        addStockBtn.setBackground(new Color(59, 109, 17));
        addStockBtn.setForeground(Color.WHITE);
        addStockBtn.setFocusPainted(false);

        reduceStockBtn.setBackground(new Color(163, 45, 45));
        reduceStockBtn.setForeground(Color.WHITE);
        reduceStockBtn.setFocusPainted(false);

        addItemBtn.setBackground(new Color(24, 95, 165));
        addItemBtn.setForeground(Color.WHITE);
        addItemBtn.setFocusPainted(false);

        deleteItemBtn.setBackground(new Color(140, 30, 30));
        deleteItemBtn.setForeground(Color.WHITE);
        deleteItemBtn.setFocusPainted(false);

        btnPanel.add(addStockBtn);
        btnPanel.add(reduceStockBtn);
        btnPanel.add(setStockBtn);
        btnPanel.add(Box.createHorizontalStrut(20));
        btnPanel.add(addItemBtn);
        btnPanel.add(deleteItemBtn);
        btnPanel.add(refreshBtn);
        add(btnPanel, BorderLayout.SOUTH);

        // Actions
        addStockBtn.addActionListener(e -> adjustStock(true));
        reduceStockBtn.addActionListener(e -> adjustStock(false));
        setStockBtn.addActionListener(e -> setStockDirectly());
        addItemBtn.addActionListener(e -> showAddItemDialog());
        deleteItemBtn.addActionListener(e -> deleteItem());
        refreshBtn.addActionListener(e -> loadInventoryData());

        // When this window closes, refresh the dashboard menu
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                dashboard.loadFoodItemsFromDB();
            }
        });

        setVisible(true);
    }

    /** Fetches all rows from food_items + inventory and populates the table. */
    private void loadInventoryData() {
        tableModel.setRowCount(0); // clear existing rows

        try (Connection conn = DBConn.getConnection()) {
            String sql = "SELECT f.id, f.name, f.price, i.stock " +
                    "FROM food_items f JOIN inventory i ON f.id = i.food_item_id " +
                    "ORDER BY f.id";
            ResultSet rs = conn.createStatement().executeQuery(sql);

            while (rs.next()) {
                tableModel.addRow(new Object[] {
                        rs.getInt("id"),
                        rs.getString("name"),
                        String.format("%.2f", rs.getDouble("price")),
                        rs.getInt("stock")
                });
            }

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Could not load inventory: " + ex.getMessage(),
                    "DB Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Permanently deletes the selected item from food_items and inventory. */
    private void deleteItem() {
        int selectedRow = table.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Please select an item to delete.",
                    "No selection", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int itemId  = (int) tableModel.getValueAt(selectedRow, COL_ID);
        String name = (String) tableModel.getValueAt(selectedRow, COL_NAME);

        int confirm = JOptionPane.showConfirmDialog(this,
                "Permanently delete \"" + name + "\"?\nThis cannot be undone.",
                "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);

        if (confirm != JOptionPane.YES_OPTION) return;

        try (Connection conn = DBConn.getConnection()) {
            conn.setAutoCommit(false);
            conn.prepareStatement(
                    "DELETE FROM inventory WHERE food_item_id = " + itemId).executeUpdate();
            conn.prepareStatement(
                    "DELETE FROM food_items WHERE id = " + itemId).executeUpdate();
            conn.commit();

            JOptionPane.showMessageDialog(this,
                    "\"" + name + "\" deleted.", "Deleted", JOptionPane.INFORMATION_MESSAGE);
            loadInventoryData();

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Failed to delete: " + ex.getMessage(),
                    "DB Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Add or reduce stock for the selected item.
     * Opens a dialog to ask how many units to add/reduce.
     * @param isAdd true = add stock, false = reduce stock
     */
    private void adjustStock(boolean isAdd) {
        int selectedRow = table.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Please select an item from the table first.",
                    "No selection", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int itemId = (int) tableModel.getValueAt(selectedRow, COL_ID);
        String name = (String) tableModel.getValueAt(selectedRow, COL_NAME);
        int currentStock = (int) tableModel.getValueAt(selectedRow, COL_STOCK);

        String action = isAdd ? "add to" : "reduce from";
        String input = JOptionPane.showInputDialog(this,
                "How many units to " + action + " stock for:\n" + name +
                        "\n(Current stock: " + currentStock + ")",
                "Adjust Stock", JOptionPane.QUESTION_MESSAGE);

        if (input == null || input.trim().isEmpty())
            return;

        int amount;
        try {
            amount = Integer.parseInt(input.trim());
            if (amount <= 0)
                throw new NumberFormatException();
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Please enter a positive whole number.",
                    "Invalid input", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // Guard: don't let stock go below 0
        if (!isAdd && amount > currentStock) {
            JOptionPane.showMessageDialog(this,
                    "Cannot reduce by " + amount + ". Only " + currentStock + " in stock.",
                    "Insufficient stock", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String sql = isAdd
                ? "UPDATE inventory SET stock = stock + ? WHERE food_item_id = ?"
                : "UPDATE inventory SET stock = stock - ? WHERE food_item_id = ?";

        try (Connection conn = DBConn.getConnection()) {
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, amount);
            stmt.setInt(2, itemId);
            stmt.executeUpdate();
            loadInventoryData(); // refresh table

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Failed to update stock: " + ex.getMessage(),
                    "DB Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Lets the user type an exact stock value directly. */
    private void setStockDirectly() {
        int selectedRow = table.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Please select an item first.",
                    "No selection", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int itemId = (int) tableModel.getValueAt(selectedRow, COL_ID);
        String name = (String) tableModel.getValueAt(selectedRow, COL_NAME);

        String input = JOptionPane.showInputDialog(this,
                "Set exact stock for:\n" + name, "Set Stock", JOptionPane.QUESTION_MESSAGE);

        if (input == null || input.trim().isEmpty())
            return;

        int newStock;
        try {
            newStock = Integer.parseInt(input.trim());
            if (newStock < 0)
                throw new NumberFormatException();
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Please enter a non-negative whole number.",
                    "Invalid input", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try (Connection conn = DBConn.getConnection()) {
            PreparedStatement stmt = conn.prepareStatement(
                    "UPDATE inventory SET stock = ? WHERE food_item_id = ?");
            stmt.setInt(1, newStock);
            stmt.setInt(2, itemId);
            stmt.executeUpdate();
            loadInventoryData();

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Failed to set stock: " + ex.getMessage(),
                    "DB Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Dialog to add a brand-new food item.
     * Inserts into food_items first, then uses the generated ID for inventory.
     */
    private void showAddItemDialog() {
        JTextField nameField = new JTextField(16);
        JTextField priceField = new JTextField(8);
        JTextField stockField = new JTextField(8);
        stockField.setText("0");

        JPanel form = new JPanel(new GridLayout(3, 2, 8, 8));
        form.add(new JLabel("Item Name:"));
        form.add(nameField);
        form.add(new JLabel("Price (₹):"));
        form.add(priceField);
        form.add(new JLabel("Initial Stock:"));
        form.add(stockField);

        int result = JOptionPane.showConfirmDialog(this, form,
                "Add New Food Item", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (result != JOptionPane.OK_OPTION)
            return;

        String name = nameField.getText().trim();
        String priceText = priceField.getText().trim();
        String stockText = stockField.getText().trim();

        if (name.isEmpty() || priceText.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Name and price are required.",
                    "Missing fields", JOptionPane.WARNING_MESSAGE);
            return;
        }

        double price;
        int stock;
        try {
            price = Double.parseDouble(priceText);
            stock = Integer.parseInt(stockText);
            if (price <= 0 || stock < 0)
                throw new NumberFormatException();
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this,
                    "Price must be a positive number. Stock must be 0 or more.",
                    "Invalid input", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try (Connection conn = DBConn.getConnection()) {
            conn.setAutoCommit(false);

            // Insert into food_items and get the auto-generated ID
            PreparedStatement foodStmt = conn.prepareStatement(
                    "INSERT INTO food_items (name, price) VALUES (?, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            foodStmt.setString(1, name);
            foodStmt.setDouble(2, price);
            foodStmt.executeUpdate();

            ResultSet keys = foodStmt.getGeneratedKeys();
            if (!keys.next())
                throw new SQLException("Could not retrieve new item ID.");
            int newId = keys.getInt(1);

            // Insert matching inventory row
            PreparedStatement invStmt = conn.prepareStatement(
                    "INSERT INTO inventory (food_item_id, stock) VALUES (?, ?)");
            invStmt.setInt(1, newId);
            invStmt.setInt(2, stock);
            invStmt.executeUpdate();

            conn.commit();

            JOptionPane.showMessageDialog(this,
                    "\"" + name + "\" added successfully!",
                    "Item Added", JOptionPane.INFORMATION_MESSAGE);

            loadInventoryData();

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Failed to add item: " + ex.getMessage(),
                    "DB Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
