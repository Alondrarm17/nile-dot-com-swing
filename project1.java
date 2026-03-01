/*
 Name: Alondra Rodriguez
 Course: CNT 4714 – Spring 2026
 Assignment title: Project 1 – An Event-driven Enterprise Simulation
 Date: Sunday February 1, 2026
*/

import javax.swing.*;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.text.DecimalFormat;
import java.time.ZonedDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;

public class project1 extends JFrame implements ActionListener {

    // ===== Assignment constants =====
    private static final int MAX_ITEMS = 5;
    private static final double TAX_RATE = 0.06;
    private static final ZoneId ZONE = ZoneId.of("America/New_York");

    private final DecimalFormat money = new DecimalFormat("$#,##0.00");
    private final DateTimeFormatter invoiceFmt = DateTimeFormatter.ofPattern("MM/dd/yyyy  h:mm:ss a z");
    private final DateTimeFormatter txIdFmt = DateTimeFormatter.ofPattern("MMddyyyyHHmmss");

    // ===== GUI components (match the “look”/sections) =====
    private JTextField idField;
    private JTextField qtyField;

    private JTextField detailsField;     // “Details for Item #X”
    private JTextField subtotalField;    // “Current Subtotal for N item(s)”

    private JTextArea cartArea;

    private JButton searchBtn;
    private JButton addBtn;
    private JButton deleteBtn;
    private JButton checkoutBtn;
    private JButton newOrderBtn;
    private JButton exitBtn;

    // ===== State =====
    private int itemIndex = 1;                 // 1..5
    private boolean checkedOut = false;

    // Current searched item (waiting to add)
    private InventoryRow current = null;
    private int currentQty = 0;
    private double currentDiscount = 0.0;
    private double currentLineTotal = 0.0;

    // Cart
    private final ArrayList<CartLine> cart = new ArrayList<>();
    private double subtotal = 0.0;

    // ===== Data models =====
    private static class InventoryRow {
        String id;
        String desc;
        String inStockRaw;
        int qtyOnHand;
        double unitPrice;
    }

    private static class CartLine {
        int lineNum;            // item # in cart (1..5)
        String id;
        String desc;
        double unitPrice;
        int qty;
        int discountPct;
        double lineTotal;
    }

    public project1() {
        super("Nile Dot Com");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(980, 650);
        setLocationRelativeTo(null);

        buildUI();
        setInitialState();

        setVisible(true);
    }

    private void buildUI() {
        setLayout(new BorderLayout());

        // ===== TOP: “User entry areas” + output lines =====
        JPanel top = new JPanel(new GridBagLayout());
        top.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(6, 6, 6, 6);
        g.fill = GridBagConstraints.HORIZONTAL;

        JLabel idLabel = new JLabel();
        JLabel qtyLabel = new JLabel();
        JLabel detailsLabel = new JLabel();
        JLabel subtotalLabel = new JLabel();

        idField = new JTextField(18);
        qtyField = new JTextField(18);

        detailsField = new JTextField();
        detailsField.setEditable(false);

        subtotalField = new JTextField();
        subtotalField.setEditable(false);

        // Row 0: Enter item ID
        g.gridx = 0; g.gridy = 0; g.weightx = 0;
        top.add(idLabel, g);
        g.gridx = 1; g.gridy = 0; g.weightx = 1;
        top.add(idField, g);

        // Row 1: Enter quantity
        g.gridx = 0; g.gridy = 1; g.weightx = 0;
        top.add(qtyLabel, g);
        g.gridx = 1; g.gridy = 1; g.weightx = 1;
        top.add(qtyField, g);

        // Row 2: Details
        g.gridx = 0; g.gridy = 2; g.weightx = 0;
        top.add(detailsLabel, g);
        g.gridx = 1; g.gridy = 2; g.weightx = 1;
        top.add(detailsField, g);

        // Row 3: Subtotal
        g.gridx = 0; g.gridy = 3; g.weightx = 0;
        top.add(subtotalLabel, g);
        g.gridx = 1; g.gridy = 3; g.weightx = 1;
        top.add(subtotalField, g);

        // Search button on the right (aligned-ish with top)
        searchBtn = new JButton();
        searchBtn.addActionListener(this);
        g.gridx = 2; g.gridy = 0; g.gridheight = 2; g.weightx = 0;
        top.add(searchBtn, g);
        g.gridheight = 1;

        add(top, BorderLayout.NORTH);

        // We update label text dynamically (Item #1, #2, etc.)
        // so we store labels as client properties for easy updates:
        idLabel.putClientProperty("key", "idLabel");
        qtyLabel.putClientProperty("key", "qtyLabel");
        detailsLabel.putClientProperty("key", "detailsLabel");
        subtotalLabel.putClientProperty("key", "subtotalLabel");

        // ===== CENTER: Shopping cart area =====
        JPanel center = new JPanel(new BorderLayout());
        center.setBorder(BorderFactory.createEmptyBorder(0, 10, 10, 10));

        cartArea = new JTextArea(14, 60);
        cartArea.setEditable(false);
        cartArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JScrollPane scroll = new JScrollPane(cartArea);

        TitledBorder cartBorder = BorderFactory.createTitledBorder("Your Shopping Cart");
        cartBorder.setTitleFont(cartArea.getFont().deriveFont(Font.BOLD, 14f));
        scroll.setBorder(cartBorder);

        center.add(scroll, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        // ===== BOTTOM: “USER CONTROLS” buttons =====
        JPanel bottom = new JPanel(new GridBagLayout());
        bottom.setBorder(BorderFactory.createTitledBorder("USER CONTROLS"));

        GridBagConstraints b = new GridBagConstraints();
        b.insets = new Insets(6, 10, 6, 10);
        b.fill = GridBagConstraints.HORIZONTAL;
        b.weightx = 1;

        addBtn = new JButton();
        deleteBtn = new JButton("Delete Last Item From Cart");
        checkoutBtn = new JButton("Check Out");
        newOrderBtn = new JButton("Empty Cart – Start A New Order");
        exitBtn = new JButton("Exit (Close App)");

        addBtn.addActionListener(this);
        deleteBtn.addActionListener(this);
        checkoutBtn.addActionListener(this);
        newOrderBtn.addActionListener(this);
        exitBtn.addActionListener(this);

        // Layout 2 columns like the sample
        b.gridx = 0; b.gridy = 0;
        bottom.add(searchBtn, b);

        b.gridx = 1; b.gridy = 0;
        bottom.add(addBtn, b);

        b.gridx = 0; b.gridy = 1;
        bottom.add(deleteBtn, b);

        b.gridx = 1; b.gridy = 1;
        bottom.add(checkoutBtn, b);

        b.gridx = 0; b.gridy = 2;
        bottom.add(newOrderBtn, b);

        b.gridx = 1; b.gridy = 2;
        bottom.add(exitBtn, b);

        add(bottom, BorderLayout.SOUTH);
    }

    private void setInitialState() {
        itemIndex = 1;
        checkedOut = false;

        current = null;
        currentQty = 0;
        currentDiscount = 0.0;
        currentLineTotal = 0.0;

        cart.clear();
        subtotal = 0.0;

        idField.setText("");
        qtyField.setText("");
        detailsField.setText("");
        updateSubtotalField();
        updateCartArea();

        // enable/disable per assignment initial GUI
        searchBtn.setEnabled(true);
        addBtn.setEnabled(false);
        deleteBtn.setEnabled(false);
        checkoutBtn.setEnabled(false);

        idField.setEditable(true);
        qtyField.setEditable(true);

        refreshDynamicLabels();
    }

    private void refreshDynamicLabels() {
        // Update top labels
        JPanel top = (JPanel) getContentPane().getComponent(0);
        JLabel idLabel = (JLabel) top.getComponent(0);
        JLabel qtyLabel = (JLabel) top.getComponent(2);
        JLabel detailsLabel = (JLabel) top.getComponent(4);
        JLabel subtotalLabel = (JLabel) top.getComponent(6);

        idLabel.setText("Enter item ID for Item #" + itemIndex + ":");
        qtyLabel.setText("Enter quantity for Item #" + itemIndex + ":");
        detailsLabel.setText("Details for Item #" + itemIndex + ":");
        subtotalLabel.setText("Current Subtotal for " + cart.size() + " item(s):");

        searchBtn.setText("Search For Item #" + itemIndex);
        addBtn.setText("Add Item #" + itemIndex + " To Cart");
    }

    // ===== CSV reading helpers =====

    private InventoryRow findInInventory(String wantedId) throws IOException {
        File f = new File("inventory.csv");

        // If Eclipse working dir is wrong, show helpful info
        if (!f.exists()) {
            // Try also user.dir explicitly (same thing usually)
            String wd = System.getProperty("user.dir");
            throw new FileNotFoundException("inventory.csv not found. Working dir = " + wd);
        }

        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String line;
            while ((line = br.readLine()) != null) {
                // Split CSV but keep commas inside quotes
                String[] parts = line.split(",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)", -1);
                if (parts.length < 5) continue;

                String id = parts[0].trim();
                if (!id.equals(wantedId.trim())) continue;

                InventoryRow row = new InventoryRow();
                row.id = id;

                String desc = parts[1].trim();
                if (desc.startsWith("\"") && desc.endsWith("\"") && desc.length() >= 2) {
                    desc = desc.substring(1, desc.length() - 1);
                }
                row.desc = desc;

                row.inStockRaw = parts[2].trim();

                row.qtyOnHand = Integer.parseInt(parts[3].trim());
                row.unitPrice = Double.parseDouble(parts[4].trim());

                return row;
            }
        }
        return null;
    }

    private boolean isInStock(InventoryRow row) {
        String s = row.inStockRaw.trim().toLowerCase();
        // Accept "true"/"false" or "in stock"/"out of stock" style
        boolean statusSaysInStock = s.equals("true") || s.equals("yes") || s.equals("in stock");
        return statusSaysInStock && row.qtyOnHand > 0;
    }

    private int discountPercent(int qty) {
        if (qty >= 15) return 20;
        if (qty >= 10) return 15;
        if (qty >= 5)  return 10;
        return 0;
    }

    // ===== Button logic =====

    private void doSearch() {
        if (checkedOut) return;

        // Cart full?
        if (cart.size() >= MAX_ITEMS) {
            JOptionPane.showMessageDialog(this,
                    "Cart is full (max 5 items). Delete last item or check out.");
            return;
        }

        String id = idField.getText().trim();
        String qtyText = qtyField.getText().trim();

        if (id.isEmpty() || qtyText.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter an Item ID and Quantity.");
            return;
        }

        int qty;
        try {
            qty = Integer.parseInt(qtyText);
            if (qty <= 0) throw new NumberFormatException();
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Quantity must be a positive whole number.");
            return;
        }

        try {
            InventoryRow row = findInInventory(id);

            // Not found
            if (row == null) {
                JOptionPane.showMessageDialog(this,
                        "Item ID " + id + " was not found in inventory.");
                idField.setText("");
                qtyField.setText("");
                return; // itemIndex does not increment
            }

            // Out of stock
            if (!isInStock(row)) {
                JOptionPane.showMessageDialog(this,
                        "Item ID " + id + " is out of stock.");
                idField.setText("");
                qtyField.setText("");
                return; // itemIndex does not increment
            }

            // Insufficient quantity
            if (qty > row.qtyOnHand) {
                JOptionPane.showMessageDialog(this,
                        "Insufficient quantity in stock.\n" +
                                "Available: " + row.qtyOnHand + "\n" +
                                "Requested: " + qty);
                // Spec: clear quantity only, keep ID
                qtyField.setText("");
                return;
            }

            int discPct = discountPercent(qty);
            double lineTotal = qty * row.unitPrice * (1.0 - (discPct / 100.0));

            current = row;
            currentQty = qty;
            currentDiscount = discPct / 100.0;
            currentLineTotal = lineTotal;

            // “Details for Item #X” line (like sample)
            detailsField.setText(
                    row.id + "  |  " + row.desc + "  |  " +
                    "Price: " + money.format(row.unitPrice) + "  |  " +
                    "Qty: " + qty + "  |  " +
                    "Disc: " + discPct + "%  |  " +
                    "Total: " + money.format(lineTotal)
            );

            // Button states after a successful search:
            searchBtn.setEnabled(false);
            addBtn.setEnabled(true);

            // Lock user entry fields until item added
            idField.setEditable(false);
            qtyField.setEditable(false);

        } catch (FileNotFoundException fnf) {
            JOptionPane.showMessageDialog(this,
                    "Cannot find inventory.csv.\n\n" + fnf.getMessage() +
                    "\n\nFix: Run Configurations → Arguments → Working directory → select your project folder.");
        } catch (IOException io) {
            JOptionPane.showMessageDialog(this, "Error reading inventory.csv.");
        }
    }

    private void doAddToCart() {
        if (checkedOut) return;
        if (current == null) return;

        CartLine line = new CartLine();
        line.lineNum = cart.size() + 1;
        line.id = current.id;
        line.desc = current.desc;
        line.unitPrice = current.unitPrice;
        line.qty = currentQty;
        line.discountPct = (int) (currentDiscount * 100);
        line.lineTotal = currentLineTotal;

        cart.add(line);
        subtotal += line.lineTotal;

        updateSubtotalField();
        updateCartArea();

        // Prepare next item #
        itemIndex = cart.size() + 1;
        if (itemIndex > MAX_ITEMS) itemIndex = MAX_ITEMS;

        // Reset “current item”
        current = null;
        currentQty = 0;
        currentDiscount = 0.0;
        currentLineTotal = 0.0;

        // Clear entry fields for next search
        idField.setText("");
        qtyField.setText("");
        idField.setEditable(true);
        qtyField.setEditable(true);

        // Enable/disable buttons like sample flow
        addBtn.setEnabled(false);
        searchBtn.setEnabled(cart.size() < MAX_ITEMS);

        deleteBtn.setEnabled(!cart.isEmpty());
        checkoutBtn.setEnabled(!cart.isEmpty());

        refreshDynamicLabels();
    }

    private void doDeleteLast() {
        if (checkedOut) return;

        if (cart.isEmpty()) return;

        CartLine removed = cart.remove(cart.size() - 1);
        subtotal -= removed.lineTotal;
        if (subtotal < 0) subtotal = 0;

        // Reset current “searched but not added” item
        current = null;
        detailsField.setText("");

        // Reset itemIndex to next slot
        itemIndex = cart.size() + 1;
        if (itemIndex < 1) itemIndex = 1;

        // Clear entry fields and allow search again
        idField.setText("");
        qtyField.setText("");
        idField.setEditable(true);
        qtyField.setEditable(true);

        updateSubtotalField();
        updateCartArea();

        searchBtn.setEnabled(true);
        addBtn.setEnabled(false);

        deleteBtn.setEnabled(!cart.isEmpty());
        checkoutBtn.setEnabled(!cart.isEmpty());

        refreshDynamicLabels();
    }

    private void doCheckout() {
        if (checkedOut) return;
        if (cart.isEmpty()) return;

        ZonedDateTime now = ZonedDateTime.now(ZONE);
        String invoiceTime = now.format(invoiceFmt);
        String txId = now.format(txIdFmt);

        double tax = subtotal * TAX_RATE;
        double total = subtotal + tax;

        // Invoice popup text (matches requirements: totals + item lines)
        StringBuilder inv = new StringBuilder();
        inv.append("Nile Dot Com - Invoice\n");
        inv.append("Date/Time: ").append(invoiceTime).append("\n");
        inv.append("Transaction ID: ").append(txId).append("\n\n");

        inv.append(String.format("%-6s %-10s %-30s %10s %6s %7s %12s%n",
                "#", "Item ID", "Description", "Unit", "Qty", "Disc", "Line Total"));
        inv.append("--------------------------------------------------------------------------------\n");

        for (CartLine cl : cart) {
            String d = cl.desc.length() > 28 ? cl.desc.substring(0, 28) + "…" : cl.desc;
            inv.append(String.format("%-6s %-10s %-30s %10s %6d %6s %12s%n",
                    ("Item" + cl.lineNum),
                    cl.id,
                    d,
                    money.format(cl.unitPrice),
                    cl.qty,
                    cl.discountPct + "%",
                    money.format(cl.lineTotal)
            ));
        }

        inv.append("\n");
        inv.append("Subtotal: ").append(money.format(subtotal)).append("\n");
        inv.append("Tax (6%): ").append(money.format(tax)).append("\n");
        inv.append("Total:    ").append(money.format(total)).append("\n");

        JOptionPane.showMessageDialog(this, inv.toString());

        // Append to transactions.csv (append-only)
        try {
            appendTransaction(txId, invoiceTime);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Could not write transactions.csv");
            return;
        }

        // Lock down after checkout (like sample)
        checkedOut = true;
        idField.setEditable(false);
        qtyField.setEditable(false);

        searchBtn.setEnabled(false);
        addBtn.setEnabled(false);
        deleteBtn.setEnabled(false);
        checkoutBtn.setEnabled(false);

        detailsField.setText("Order completed. Click “Empty Cart – Start A New Order” to begin again.");
    }

    private void appendTransaction(String txId, String invoiceTime) throws IOException {
        // One line per item in the transaction
        // txId, "invoiceTime", itemId, "desc", unitPrice, qty, discountPct, lineTotal
        try (FileWriter fw = new FileWriter("transactions.csv", true);
             BufferedWriter bw = new BufferedWriter(fw);
             PrintWriter out = new PrintWriter(bw)) {

            for (CartLine cl : cart) {
                String safeDesc = cl.desc.replace("\"", "\"\"");
                
                out.println(
                        txId + ",  " + 
                        cl.id + ",  " +
                        "\"" + safeDesc + ",  " +
                        money.format(cl.unitPrice) + ",  " +
                        cl.qty + ", " +
                        cl.discountPct + ", " +
                        money.format(cl.lineTotal) + ", " + "\""
                        + invoiceTime + "\""
                );
            }
            
            out.println();
        }
    }

    private void updateSubtotalField() {
        subtotalField.setText(money.format(subtotal));
        refreshDynamicLabels();
    }

    private void updateCartArea() {
        if (cart.isEmpty()) {
            cartArea.setText("Your Shopping Cart Is Currently Empty\n");
            return;
        }

        StringBuilder sb = new StringBuilder();
        for (CartLine cl : cart) {
            sb.append(String.format(
                    "Item %-2d | %-10s | %-30s | Unit %8s | Qty %3d | Disc %3d%% | Line %10s%n",
                    cl.lineNum,
                    cl.id,
                    (cl.desc.length() > 30 ? cl.desc.substring(0, 30) : cl.desc),
                    money.format(cl.unitPrice),
                    cl.qty,
                    cl.discountPct,
                    money.format(cl.lineTotal)
            ));
        }
        cartArea.setText(sb.toString());
    }

    private void doNewOrder() {
        // Spec says: if checkout already occurred, restart app.
        // We can simulate restart by resetting full state (same outcome).
        setInitialState();
    }

    // ===== Events =====
    @Override
    public void actionPerformed(ActionEvent e) {
        Object src = e.getSource();

        if (src == searchBtn) doSearch();
        else if (src == addBtn) doAddToCart();
        else if (src == deleteBtn) doDeleteLast();
        else if (src == checkoutBtn) doCheckout();
        else if (src == newOrderBtn) doNewOrder();
        else if (src == exitBtn) System.exit(0);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(project1::new);
    }
}