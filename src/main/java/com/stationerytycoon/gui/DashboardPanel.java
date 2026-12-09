package com.stationerytycoon.gui;

import com.stationerytycoon.exceptions.*;
import com.stationerytycoon.game.FileManager;
import com.stationerytycoon.game.GameConfig;
import com.stationerytycoon.game.GameManager;
import com.stationerytycoon.model.*;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;

/**
 * Screen 3: Classic Game Dashboard (kept fully compatible with MainFrame).
 */
public class DashboardPanel extends JPanel {

    private final MainFrame frame;
    private int lastPopupDay = -1;

    private final JLabel titleLabel = new JLabel();
    private final JButton soundButton = new JButton("🔊 Sound: ON");
    private final JButton dealButton = new JButton("★ Morning Offer!");
    private final JLabel rankBadge = new JLabel();
    private final JLabel dayLabel = new JLabel();
    private final JLabel moneyLabel = new JLabel();
    private final JLabel debtLabel = new JLabel();
    private final JLabel goalLabel = new JLabel();
    private final JProgressBar reputationBar = new JProgressBar(0, 100);
    private final JProgressBar goalBar = new JProgressBar(0, 100);

    private final DefaultTableModel itemModel = new DefaultTableModel(
            new String[]{"ID", "Item", "Type", "Stock", "Avg Cost", "Your Price", "Market", "Profit/unit"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable itemTable = new JTable(itemModel);

    private final DefaultListModel<String> staffModel = new DefaultListModel<>();
    private final JList<String> staffJList = new JList<>(staffModel);
    private final DefaultListModel<String> upgradeModel = new DefaultListModel<>();
    private final JList<String> upgradeJList = new JList<>(upgradeModel);
    private final JLabel loanLabel = new JLabel();
    private final JLabel campaignLabel = new JLabel();
    private final JLabel clubLabel = new JLabel();
    private final JTextArea reviewArea = Ui.textArea(false);

    public DashboardPanel(MainFrame frame) {
        this.frame = frame;
        setLayout(new BorderLayout());
        JPanel page = Ui.page();
        page.add(buildTop(), BorderLayout.NORTH);
        page.add(buildCenter(), BorderLayout.CENTER);
        page.add(buildBottom(), BorderLayout.SOUTH);
        add(page);
    }

    private GameManager game() {
        return frame.getGame();
    }

    private JPanel buildTop() {
        JPanel top = new JPanel(new BorderLayout(0, 10));
        top.setOpaque(false);

        JPanel headerBar = new JPanel(new BorderLayout());
        headerBar.setBackground(new Color(33, 47, 90));
        headerBar.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));

        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 21));
        titleLabel.setForeground(Color.WHITE);

        JPanel rightHeader = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        rightHeader.setOpaque(false);

        soundButton.setFont(new Font("SansSerif", Font.BOLD, 12));
        soundButton.setBackground(new Color(55, 75, 130));
        soundButton.setForeground(Color.WHITE);
        soundButton.setFocusPainted(false);
        soundButton.addActionListener(e -> {
            SoundManager.toggleMute();
            soundButton.setText(SoundManager.isMuted() ? "🔇 Sound: OFF" : "🔊 Sound: ON");
            if (!SoundManager.isMuted()) SoundManager.playCoin();
        });

        dealButton.setFont(new Font("SansSerif", Font.BOLD, 13));
        dealButton.setBackground(new Color(255, 111, 0));
        dealButton.setForeground(Color.WHITE);
        dealButton.setFocusPainted(false);
        dealButton.setVisible(false);
        dealButton.addActionListener(e -> openMorningDealDialog());

        rankBadge.setFont(new Font("SansSerif", Font.BOLD, 13));
        rankBadge.setForeground(new Color(33, 47, 90));
        rankBadge.setBackground(new Color(255, 213, 79));
        rankBadge.setOpaque(true);
        rankBadge.setBorder(BorderFactory.createEmptyBorder(4, 12, 4, 12));

        rightHeader.add(soundButton);
        rightHeader.add(dealButton);
        rightHeader.add(rankBadge);

        headerBar.add(titleLabel, BorderLayout.WEST);
        headerBar.add(rightHeader, BorderLayout.EAST);
        top.add(headerBar, BorderLayout.NORTH);

        JPanel cardsRow = new JPanel(new GridLayout(1, 4, 10, 0));
        cardsRow.setOpaque(false);
        cardsRow.add(statCard("CALENDAR", dayLabel, new Color(232, 240, 254), new Color(25, 103, 210)));
        cardsRow.add(statCard("CASH BALANCE", moneyLabel, new Color(230, 244, 234), new Color(24, 128, 56)));
        cardsRow.add(statCard("BANK LOAN", debtLabel, new Color(252, 232, 230), new Color(197, 34, 31)));
        cardsRow.add(statCard("TARGET GOAL", goalLabel, new Color(254, 247, 224), new Color(176, 96, 0)));
        top.add(cardsRow, BorderLayout.CENTER);

        JPanel barsRow = new JPanel(new GridLayout(1, 2, 14, 0));
        barsRow.setOpaque(false);

        reputationBar.setStringPainted(true);
        reputationBar.setForeground(new Color(25, 118, 210));
        reputationBar.setPreferredSize(new Dimension(200, 22));

        goalBar.setStringPainted(true);
        goalBar.setForeground(new Color(46, 125, 50));
        goalBar.setPreferredSize(new Dimension(200, 22));

        JPanel repBox = new JPanel(new BorderLayout(8, 0));
        repBox.setOpaque(false);
        repBox.add(Ui.heading("Reputation:"), BorderLayout.WEST);
        repBox.add(reputationBar, BorderLayout.CENTER);

        JPanel goalBox = new JPanel(new BorderLayout(8, 0));
        goalBox.setOpaque(false);
        goalBox.add(Ui.heading("Goal Progress:"), BorderLayout.WEST);
        goalBox.add(goalBar, BorderLayout.CENTER);

        barsRow.add(repBox);
        barsRow.add(goalBox);
        top.add(barsRow, BorderLayout.SOUTH);

        return top;
    }

    private JPanel statCard(String caption, JLabel valueLabel, Color bg, Color accent) {
        JPanel card = new JPanel(new BorderLayout(0, 2));
        card.setBackground(bg);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(accent.brighter(), 1),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        JLabel cap = new JLabel(caption);
        cap.setFont(new Font("SansSerif", Font.BOLD, 10));
        cap.setForeground(accent);
        valueLabel.setFont(new Font("SansSerif", Font.BOLD, 17));
        valueLabel.setForeground(new Color(30, 35, 45));
        card.add(cap, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        return card;
    }

    private JComponent buildCenter() {
        itemTable.setRowHeight(28);
        itemTable.setFont(Ui.NORMAL);
        itemTable.getTableHeader().setFont(Ui.HEADING);
        itemTable.getTableHeader().setBackground(new Color(230, 235, 245));
        itemTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        itemTable.getColumnModel().getColumn(0).setPreferredWidth(45);
        itemTable.getColumnModel().getColumn(1).setPreferredWidth(115);
        itemTable.getColumnModel().getColumn(2).setPreferredWidth(100);
        itemTable.getColumnModel().getColumn(3).setCellRenderer(new LowStockRenderer());

        JPanel itemButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        itemButtons.setOpaque(false);
        itemButtons.add(Ui.button("Set Price", e -> setPrice()));
        itemButtons.add(Ui.button("Buy Stock...", e -> buyStock()));
        itemButtons.add(Ui.button("Quick Buy +" + GameConfig.DEFAULT_ORDER, e -> quickBuy()));

        JPanel left = new JPanel(new BorderLayout(0, 4));
        left.setOpaque(false);
        left.add(Ui.heading("Items on your shelves (select a row)"), BorderLayout.NORTH);
        left.add(new JScrollPane(itemTable), BorderLayout.CENTER);
        left.add(itemButtons, BorderLayout.SOUTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(Ui.HEADING);
        tabs.addTab("Staff", buildStaffTab());
        tabs.addTab("Upgrades", buildUpgradeTab());
        tabs.addTab("Bank & Ads", buildBankTab());
        tabs.addTab("Reviews", new JScrollPane(reviewArea));
        tabs.setPreferredSize(new Dimension(390, 300));

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, tabs);
        split.setResizeWeight(0.62);
        split.setBorder(null);
        return split;
    }

    private JPanel buildStaffTab() {
        JPanel p = new JPanel(new BorderLayout(0, 6));
        staffJList.setFont(Ui.NORMAL);
        p.add(new JScrollPane(staffJList), BorderLayout.CENTER);
        JPanel b = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        b.add(Ui.button("Hire...", e -> hireStaff()));
        b.add(Ui.button("Fire selected", e -> fireStaff()));
        p.add(b, BorderLayout.SOUTH);
        p.add(new JLabel("<html>Staff are paid every night. Hiring costs 2 days of salary.</html>"), BorderLayout.NORTH);
        return p;
    }

    private JPanel buildUpgradeTab() {
        JPanel p = new JPanel(new BorderLayout(0, 6));
        upgradeJList.setFont(Ui.NORMAL);
        p.add(new JScrollPane(upgradeJList), BorderLayout.CENTER);
        p.add(Ui.button("Buy next level of selected upgrade", e -> buyUpgrade()), BorderLayout.SOUTH);
        p.add(new JLabel("Equipment has levels 0 to 3. Each level costs more."), BorderLayout.NORTH);
        return p;
    }

    private JPanel buildBankTab() {
        JPanel p = new JPanel(new GridLayout(0, 1, 6, 6));
        p.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        p.add(Ui.heading("Bank Loan"));
        p.add(loanLabel);
        JPanel loanButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        loanButtons.add(Ui.button("Take loan...", e -> takeLoan()));
        loanButtons.add(Ui.button("Repay...", e -> repayLoan()));
        p.add(loanButtons);
        p.add(Ui.heading("Marketing"));
        p.add(campaignLabel);
        JPanel adButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        for (int k = 0; k < MarketingCampaign.kindCount(); k++) {
            final int kind = k;
            adButtons.add(Ui.button(MarketingCampaign.getName(k) + " (Tk " + MarketingCampaign.getCost(k) + ")",
                    e -> startCampaign(kind)));
        }
        p.add(adButtons);
        p.add(Ui.heading("Stationery Club (loyalty card)"));
        p.add(clubLabel);
        p.add(Ui.button("Launch club (Tk " + LoyaltyProgram.LAUNCH_COST + ")", e -> launchClub()));
        return p;
    }

    private JPanel buildBottom() {
        JPanel b = new JPanel(new BorderLayout());
        b.setOpaque(false);
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        left.setOpaque(false);
        left.add(Ui.button("Save Game", e -> saveGame()));
        left.add(Ui.button("Sales History", e -> showHistory()));
        left.add(Ui.button("Main Menu", e -> backToMenu()));
        b.add(left, BorderLayout.WEST);
        b.add(Ui.bigButton("OPEN SHOP  >>", Ui.ACCENT, e -> openShop()), BorderLayout.EAST);
        return b;
    }

    public void refresh() {
        GameManager g = game();
        if (g == null) {
            return;
        }
        titleLabel.setText(g.getBusinessName() + "  •  Owner: " + g.getPlayerName());
        rankBadge.setText("★ " + g.getShopRank().toUpperCase());
        dayLabel.setText("Day " + g.getCurrentDay() + " / " + g.getTotalDays());
        moneyLabel.setText(String.format("Tk %,.0f", g.getMoney()));
        Loan loan = g.getLoan();
        debtLabel.setText(loan == null ? "None" : String.format("Tk %,.0f", loan.getRemaining()));
        goalLabel.setText(String.format("Tk %,.0f", g.getGoal()));

        reputationBar.setValue((int) Math.round(g.getReputation()));
        reputationBar.setString(Math.round(g.getReputation()) + " / 100");
        int pct = (int) Math.max(0, Math.min(100, g.getNetWorth() / g.getGoal() * 100));
        goalBar.setValue(pct);
        goalBar.setString(pct + "%  (Net Worth)");

        itemModel.setRowCount(0);
        for (Item item : g.getInventory().getItems()) {
            itemModel.addRow(new Object[]{item.getItemId(), item.getItemName(), item.getCategory(),
                    item.getStock(), String.format("%.2f", item.getBuyingCost()),
                    String.format("%.2f", item.getSellingPrice()),
                    String.format("%.0f", item.getMarketPrice()),
                    String.format("%.2f", item.getProfitPerUnit())});
        }

        staffModel.clear();
        for (Staff s : g.getStaffList()) {
            staffModel.addElement(s.toString());
        }
        if (g.getStaffList().isEmpty()) {
            staffModel.addElement("(no staff - you work alone)");
        }
        upgradeModel.clear();
        for (ShopUpgrade u : g.getUpgrades()) {
            upgradeModel.addElement(u.toString());
        }

        loanLabel.setText(loan == null ? "No loan. You can borrow Tk 1,000 to 8,000 (1% interest per day)."
                : loan.toString());
        campaignLabel.setText(g.getCampaign() == null ? "No campaign running." : g.getCampaign().toString());
        clubLabel.setText(g.getLoyalty().toString());

        StringBuilder sb = new StringBuilder();
        ArrayList<String> reviews = g.getReviews();
        for (int i = reviews.size() - 1; i >= 0 && i >= reviews.size() - 12; i--) {
            sb.append(reviews.get(i)).append("\n\n");
        }
        reviewArea.setText(sb.length() == 0 ? "No reviews yet. Open the shop first." : sb.toString());
        reviewArea.setCaretPosition(0);

        GameManager.MorningDeal deal = g.getOrCreateMorningDeal();
        boolean hasActiveDeal = (deal != null && !deal.resolved);
        dealButton.setVisible(hasActiveDeal);
        if (hasActiveDeal) {
            dealButton.setText("★ " + deal.title);
            if (lastPopupDay != g.getCurrentDay()) {
                lastPopupDay = g.getCurrentDay();
                SwingUtilities.invokeLater(this::openMorningDealDialog);
            }
        }
    }

    private void openMorningDealDialog() {
        GameManager.MorningDeal deal = game().getOrCreateMorningDeal();
        if (deal == null || deal.resolved) return;

        Object[] options = {"Accept Offer", "Check Stock First", "Decline"};
        int choice = JOptionPane.showOptionDialog(
                this,
                deal.description,
                "Morning Decision — " + deal.title,
                JOptionPane.YES_NO_CANCEL_OPTION,
                JOptionPane.QUESTION_MESSAGE,
                null,
                options,
                options[0]
        );

        if (choice == 0) {
            try {
                String result = game().acceptMorningDeal();
                SoundManager.playCash();
                refresh();
                Ui.info(this, result);
            } catch (InsufficientMoneyException | InvalidOrderException e) {
                Ui.error(this, e.getMessage());
            }
        } else if (choice == 2) {
            game().declineMorningDeal();
            refresh();
        }
    }

    private static class LowStockRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focus, int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, selected, focus, row, column);
            int stock = Integer.parseInt(String.valueOf(value));
            c.setForeground(selected ? table.getSelectionForeground()
                    : (stock <= 10 ? new Color(190, 30, 30) : Color.BLACK));
            return c;
        }
    }

    private Item selectedItem() {
        int row = itemTable.getSelectedRow();
        if (row < 0) {
            Ui.info(this, "Please select an item in the table first.");
            return null;
        }
        int id = (int) itemModel.getValueAt(itemTable.convertRowIndexToModel(row), 0);
        return game().getInventory().searchItem(id);
    }

    private void setPrice() {
        Item item = selectedItem();
        if (item == null) return;
        String input = JOptionPane.showInputDialog(this, "New price for " + item.getItemName()
                + " in Tk\n(market price is Tk " + Math.round(item.getMarketPrice()) + "):", item.getSellingPrice());
        if (input == null) return;
        try {
            game().setPrice(item.getItemId(), Double.parseDouble(input.trim()));
            refresh();
        } catch (NumberFormatException e) {
            Ui.error(this, "Please type a number, for example 12.5");
        } catch (InvalidPriceException | InvalidOrderException e) {
            Ui.error(this, e.getMessage());
        }
    }

    private void buyStock() {
        Item item = selectedItem();
        if (item == null) return;

        JComboBox<Supplier> supplierBox = new JComboBox<>(game().getSuppliers().toArray(new Supplier[0]));
        JTextField quantityField = new JTextField("20");
        JLabel priceLabel = new JLabel();
        Runnable updatePrice = () -> {
            Supplier s = (Supplier) supplierBox.getSelectedItem();
            priceLabel.setText(String.format("Price per unit: Tk %.2f", s.unitPrice(item)));
        };
        supplierBox.addActionListener(e -> updatePrice.run());
        updatePrice.run();

        JPanel panel = new JPanel(new GridLayout(0, 1, 4, 4));
        panel.add(new JLabel("Buy stock of: " + item.getItemName() + " (in stock: " + item.getStock() + ")"));
        panel.add(new JLabel("Supplier:"));
        panel.add(supplierBox);
        panel.add(priceLabel);
        panel.add(new JLabel("Quantity:"));
        panel.add(quantityField);

        if (JOptionPane.showConfirmDialog(this, panel, "Buy stock", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            int quantity = Integer.parseInt(quantityField.getText().trim());
            Supplier s = (Supplier) supplierBox.getSelectedItem();
            double paid = game().buyStock(s.getSupplierId(), item.getItemId(), quantity);
            SoundManager.playCoin();
            refresh();
            Ui.info(this, String.format("Bought %d x %s. Paid Tk %.2f.", quantity, item.getItemName(), paid));
        } catch (NumberFormatException e) {
            Ui.error(this, "Quantity must be a whole number, for example 25");
        } catch (InsufficientMoneyException | InvalidOrderException e) {
            Ui.error(this, e.getMessage());
        }
    }

    private void quickBuy() {
        Item item = selectedItem();
        if (item == null) return;
        try {
            double paid = game().buyStock(1, item.getItemId());
            SoundManager.playCoin();
            refresh();
            Ui.info(this, String.format("Bought %d x %s from ABC Stationery. Paid Tk %.2f.",
                    GameConfig.DEFAULT_ORDER, item.getItemName(), paid));
        } catch (InsufficientMoneyException | InvalidOrderException e) {
            Ui.error(this, e.getMessage());
        }
    }

    private void hireStaff() {
        JComboBox<String> roleBox = new JComboBox<>(new String[]{
                "Cashier - Tk 120/day, serves more customers",
                "Sales Assistant - Tk 150/day, brings more customers",
                "Manager - Tk 250/day, protects stock"});
        JTextField nameField = new JTextField();
        JPanel panel = new JPanel(new GridLayout(0, 1, 4, 4));
        panel.add(new JLabel("Role:"));
        panel.add(roleBox);
        panel.add(new JLabel("Name of the new staff member:"));
        panel.add(nameField);
        if (JOptionPane.showConfirmDialog(this, panel, "Hire staff", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }
        String name = Ui.cleanName(nameField.getText());
        if (name == null) {
            Ui.error(this, "Please type a name (1 to 25 letters or numbers).");
            return;
        }
        Staff staff;
        switch (roleBox.getSelectedIndex()) {
            case 0:  staff = new Cashier(name); break;
            case 1:  staff = new SalesAssistant(name); break;
            default: staff = new Manager(name); break;
        }
        try {
            game().hireStaff(staff);
            SoundManager.playCoin();
            refresh();
        } catch (InsufficientMoneyException | InvalidOrderException e) {
            Ui.error(this, e.getMessage());
        }
    }

    private void fireStaff() {
        int index = staffJList.getSelectedIndex();
        if (index < 0 || game().getStaffList().isEmpty()) {
            Ui.info(this, "Please select a staff member first.");
            return;
        }
        Staff staff = game().getStaffList().get(index);
        if (!Ui.confirm(this, "Fire " + staff.getName() + "? You must pay Tk " + staff.getDailySalary()
                + " severance.")) {
            return;
        }
        try {
            game().fireStaff(index);
            refresh();
        } catch (InsufficientMoneyException | InvalidOrderException e) {
            Ui.error(this, e.getMessage());
        }
    }

    private void buyUpgrade() {
        int index = upgradeJList.getSelectedIndex();
        if (index < 0) {
            Ui.info(this, "Please select an upgrade first.");
            return;
        }
        ShopUpgrade up = game().getUpgrades().get(index);
        if (up.isMaxed()) {
            Ui.info(this, up.getTitle() + " is already at the maximum level.");
            return;
        }
        if (!Ui.confirm(this, "Buy level " + (up.getLevel() + 1) + " of " + up.getTitle()
                + " for Tk " + up.getNextCost() + "?")) {
            return;
        }
        try {
            game().buyUpgrade(index);
            SoundManager.playCoin();
            refresh();
        } catch (InsufficientMoneyException | InvalidOrderException e) {
            Ui.error(this, e.getMessage());
        }
    }

    private void takeLoan() {
        String input = JOptionPane.showInputDialog(this, "How much do you want to borrow?\n"
                + "(Tk 1000 to 8000, interest 1% of the loan every night)", "3000");
        if (input == null) return;
        try {
            game().takeLoan(Double.parseDouble(input.trim()));
            SoundManager.playCash();
            refresh();
        } catch (NumberFormatException e) {
            Ui.error(this, "Please type a number, for example 3000");
        } catch (LoanException | InvalidOrderException e) {
            Ui.error(this, e.getMessage());
        }
    }

    private void repayLoan() {
        Loan loan = game().getLoan();
        if (loan == null) {
            Ui.info(this, "You have no loan.");
            return;
        }
        String input = JOptionPane.showInputDialog(this, "How much do you want to repay?\nYou owe Tk "
                + Math.round(loan.getRemaining()) + ".", Math.round(loan.getRemaining()));
        if (input == null) return;
        try {
            game().repayLoan(Double.parseDouble(input.trim()));
            SoundManager.playCoin();
            refresh();
        } catch (NumberFormatException e) {
            Ui.error(this, "Please type a number, for example 1000");
        } catch (LoanException | InsufficientMoneyException | InvalidOrderException e) {
            Ui.error(this, e.getMessage());
        }
    }

    private void startCampaign(int kind) {
        if (!Ui.confirm(this, "Start " + MarketingCampaign.getName(kind) + " for Tk "
                + MarketingCampaign.getCost(kind) + "?\n+" + (int) (MarketingCampaign.getBoost(kind) * 100)
                + "% customers for " + MarketingCampaign.getDays(kind) + " days.")) {
            return;
        }
        try {
            game().startCampaign(kind);
            SoundManager.playCoin();
            refresh();
        } catch (InsufficientMoneyException | InvalidOrderException e) {
            Ui.error(this, e.getMessage());
        }
    }

    private void launchClub() {
        if (!Ui.confirm(this, "Launch the Stationery Club for Tk " + LoyaltyProgram.LAUNCH_COST
                + "?\nHappy customers become members. Members come back often and get 5% discount.")) {
            return;
        }
        try {
            game().launchLoyaltyProgram();
            SoundManager.playCoin();
            refresh();
        } catch (InsufficientMoneyException | InvalidOrderException e) {
            Ui.error(this, e.getMessage());
        }
    }

    private void saveGame() {
        try {
            FileManager.saveGame(game());
            Ui.info(this, "Game saved to " + FileManager.SAVE_FILE);
        } catch (IOException e) {
            Ui.error(this, "Could not save the game: " + e.getMessage());
        }
    }

    private void showHistory() {
        GameManager g = game();
        DefaultTableModel model = new DefaultTableModel(new String[]{"Day", "Event", "Customers", "Bought",
                "Lost", "Items", "Revenue", "Costs", "Profit", "Money", "Rep"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        for (DayReport r : g.getHistory()) {
            model.addRow(r.toRow());
        }
        JTable table = new JTable(model);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setPreferredSize(new Dimension(820, 300));

        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.add(scroll, BorderLayout.CENTER);
        panel.add(Ui.button("Export to CSV (Excel)...", e -> exportCsv()), BorderLayout.SOUTH);
        JOptionPane.showMessageDialog(this, panel, "Sales History", JOptionPane.PLAIN_MESSAGE);
    }

    private void exportCsv() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("sales_history.csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith(".csv")) {
            file = new File(file.getParentFile(), file.getName() + ".csv");
        }
        try {
            FileManager.exportHistoryCsv(game(), file);
            Ui.info(this, "Saved " + file.getName() + ". You can open it in Excel.");
        } catch (IOException e) {
            Ui.error(this, "Could not write the CSV file: " + e.getMessage());
        }
    }

    private void backToMenu() {
        if (Ui.confirm(this, "Go back to the main menu?\nSave first if you want to continue later.")) {
            frame.show(MainFrame.MENU);
        }
    }

    private void openShop() {
        StringBuilder empty = new StringBuilder();
        for (Item item : game().getInventory().getItems()) {
            if (item.getStock() == 0) {
                empty.append("\n - ").append(item.getItemName());
            }
        }
        String message = "Open the shop for Day " + game().getCurrentDay() + "?";
        if (empty.length() > 0) {
            message += "\n\nWarning: these items are OUT OF STOCK:" + empty;
        }
        if (Ui.confirm(this, message)) {
            frame.enterLiveGameAfterLoading();
        }
    }
}