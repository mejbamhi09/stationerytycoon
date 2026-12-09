package com.stationerytycoon.gui;

import com.stationerytycoon.exceptions.*;
import com.stationerytycoon.game.FileManager;
import com.stationerytycoon.game.GameConfig;
import com.stationerytycoon.game.GameManager;
import com.stationerytycoon.model.*;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * All-in-One Live 2D Tycoon Shop Screen with Live Tycoon Clock (Morning -> Night)!
 */
public class ShopLivePanel extends JPanel {

    private final MainFrame frame;
    private GameManager game;
    private int lastDealPopupDay = -1;

    private final Timer timer;
    private int spawnCooldown = 25;
    private int speedMultiplier = 1;
    private boolean paused = false;
    private int animTick = 0;

    // Live Tycoon Clock (starts at 08:00 AM = 480 mins, ends at 10:00 PM = 1320 mins)
    private double clockMinutes = 480.0;

    // Live daily counters
    private int liveServed = 0;
    private int liveItemsSold = 0;
    private int liveLost = 0;
    private double liveSalesToday = 0;

    // Weather & Event flags
    private DailyEvent todaysEvent;
    private boolean isRainy = false;
    private boolean isPowerCut = false;
    private boolean isFestival = false;

    private final List<AnimatedCustomer> activeCustomers = new ArrayList<>();
    private final List<FloatingText> floatingTexts = new ArrayList<>();
    private final List<RainDrop> rainDrops = new ArrayList<>();
    private final Random random = new Random();

    // Top HUD Widgets
    private final JLabel shopHeaderLabel = new JLabel();
    private final JLabel rankBadge = new JLabel();
    private final JLabel clockBadge = new JLabel();
    private final JLabel weatherBadge = new JLabel();
    private final JLabel dayCardVal = new JLabel();
    private final JLabel cashCardVal = new JLabel();
    private final JLabel repCardVal = new JLabel();
    private final JLabel goalCardVal = new JLabel();
    private final JButton dealBtn = new JButton("★ Special Offer!");
    private final JButton soundBtn = new JButton("🔊 Sound: ON");
    private final JButton pauseBtn = new JButton("⏸ Pause");
    private final JButton speedBtn = new JButton("⏩ 1x");

    private final ShopCanvas canvas = new ShopCanvas();

    public ShopLivePanel(MainFrame frame) {
        this.frame = frame;
        setLayout(new BorderLayout(0, 6));
        setBackground(new Color(28, 34, 48));
        setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));

        add(buildTopHud(), BorderLayout.NORTH);
        add(canvas, BorderLayout.CENTER);
        add(buildBottomActionDock(), BorderLayout.SOUTH);

        timer = new Timer(33, e -> updateSimulation());
    }

    // =====================================================================
    //  TYCOON CLOCK HELPERS
    // =====================================================================
    private String getTimePeriod() {
        int hour = (int) (clockMinutes / 60);
        if (hour < 12) return "MORNING";
        if (hour < 15) return "NOON";
        if (hour < 18) return "AFTERNOON";
        if (hour < 20) return "EVENING";
        return "NIGHT";
    }

    private String getFormattedClock() {
        int totalMins = (int) clockMinutes;
        int hour24 = (totalMins / 60) % 24;
        int mins = totalMins % 60;
        String ampm = (hour24 >= 12) ? "PM" : "AM";
        int hour12 = hour24 % 12;
        if (hour12 == 0) hour12 = 12;
        return String.format("%02d:%02d %s (%s)", hour12, mins, ampm, getTimePeriod());
    }

    private void updateClockBadge() {
        String period = getTimePeriod();
        String icon = period.equals("MORNING") ? "🌅"
                : (period.equals("NOON") ? "☀"
                : (period.equals("AFTERNOON") ? "🌤"
                : (period.equals("EVENING") ? "🌇" : "🌙")));
        clockBadge.setText(icon + " " + getFormattedClock());

        if (period.equals("EVENING")) {
            clockBadge.setBackground(new Color(230, 81, 0));
            clockBadge.setForeground(Color.WHITE);
        } else if (period.equals("NIGHT")) {
            clockBadge.setBackground(new Color(49, 27, 146));
            clockBadge.setForeground(new Color(255, 235, 59));
        } else {
            clockBadge.setBackground(new Color(255, 248, 225));
            clockBadge.setForeground(new Color(33, 47, 90));
        }
    }

    // =====================================================================
    //  TOP TYCOON HUD
    // =====================================================================
    private JPanel buildTopHud() {
        JPanel top = new JPanel(new BorderLayout(0, 6));
        top.setOpaque(false);

        JPanel bar = new JPanel(new BorderLayout(10, 0));
        bar.setBackground(new Color(38, 46, 68));
        bar.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);
        shopHeaderLabel.setFont(new Font("SansSerif", Font.BOLD, 18));
        shopHeaderLabel.setForeground(Color.WHITE);

        rankBadge.setFont(new Font("SansSerif", Font.BOLD, 11));
        rankBadge.setBackground(new Color(255, 213, 79));
        rankBadge.setForeground(new Color(33, 47, 90));
        rankBadge.setOpaque(true);
        rankBadge.setBorder(BorderFactory.createEmptyBorder(4, 9, 4, 9));

        clockBadge.setFont(new Font("SansSerif", Font.BOLD, 12));
        clockBadge.setOpaque(true);
        clockBadge.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));

        weatherBadge.setFont(new Font("SansSerif", Font.BOLD, 11));
        weatherBadge.setOpaque(true);
        weatherBadge.setBorder(BorderFactory.createEmptyBorder(4, 9, 4, 9));

        left.add(shopHeaderLabel);
        left.add(rankBadge);
        left.add(clockBadge);
        left.add(weatherBadge);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        right.setOpaque(false);

        styleTopBtn(dealBtn, new Color(255, 111, 0));
        dealBtn.setVisible(false);
        dealBtn.addActionListener(e -> openMorningDealDialog());

        styleTopBtn(soundBtn, new Color(55, 75, 130));
        soundBtn.addActionListener(e -> {
            SoundManager.toggleMute();
            soundBtn.setText(SoundManager.isMuted() ? "🔇 Sound: OFF" : "🔊 Sound: ON");
            if (!SoundManager.isMuted()) SoundManager.playCoin();
        });

        styleTopBtn(pauseBtn, new Color(65, 85, 130));
        pauseBtn.addActionListener(e -> togglePause());

        styleTopBtn(speedBtn, new Color(65, 85, 130));
        speedBtn.addActionListener(e -> toggleSpeed());

        right.add(dealBtn);
        right.add(soundBtn);
        right.add(pauseBtn);
        right.add(speedBtn);

        bar.add(left, BorderLayout.WEST);
        bar.add(right, BorderLayout.EAST);
        top.add(bar, BorderLayout.NORTH);

        // 4 Live Stat Cards
        JPanel cards = new JPanel(new GridLayout(1, 4, 10, 0));
        cards.setOpaque(false);
        cards.add(hudCard("DAY & SERVED", dayCardVal, new Color(45, 58, 88), new Color(129, 212, 250)));
        cards.add(hudCard("LIVE CASH", cashCardVal, new Color(36, 68, 52), new Color(129, 230, 145)));
        cards.add(hudCard("REPUTATION", repCardVal, new Color(62, 52, 88), new Color(206, 147, 216)));
        cards.add(hudCard("GOAL PROGRESS", goalCardVal, new Color(78, 60, 38), new Color(255, 213, 79)));
        top.add(cards, BorderLayout.CENTER);

        return top;
    }

    private void styleTopBtn(JButton b, Color bg) {
        b.setFont(new Font("SansSerif", Font.BOLD, 11));
        b.setBackground(bg);
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
    }

    private JPanel hudCard(String title, JLabel val, Color bg, Color accent) {
        JPanel p = new JPanel(new BorderLayout(0, 2));
        p.setBackground(bg);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(accent, 1),
                BorderFactory.createEmptyBorder(6, 12, 6, 12)));
        JLabel cap = new JLabel(title);
        cap.setFont(new Font("SansSerif", Font.BOLD, 10));
        cap.setForeground(accent);
        val.setFont(new Font("SansSerif", Font.BOLD, 16));
        val.setForeground(Color.WHITE);
        p.add(cap, BorderLayout.NORTH);
        p.add(val, BorderLayout.CENTER);
        return p;
    }

    // =====================================================================
    //  BOTTOM IN-GAME TYCOON ACTION DOCK
    // =====================================================================
    private JPanel buildBottomActionDock() {
        JPanel dock = new JPanel(new BorderLayout(10, 0));
        dock.setBackground(new Color(38, 46, 68));
        dock.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);

        actions.add(dockBtn("📦 Stock & Prices", new Color(25, 118, 210), e -> openStockAndPriceDialog()));
        actions.add(dockBtn("⬆ Shop Upgrades", new Color(142, 36, 170), e -> openUpgradesDialog()));
        actions.add(dockBtn("👥 Staff & Bank", new Color(0, 137, 123), e -> openStaffAndBankDialog()));
        actions.add(dockBtn("💾 Save", new Color(84, 110, 122), e -> saveGame()));
        actions.add(dockBtn("🏠 Menu", new Color(90, 70, 70), e -> {
            if (Ui.confirm(this, "Return to Main Menu? Save your game first!")) {
                timer.stop();
                frame.show(MainFrame.MENU);
            }
        }));

        JButton closeDayBtn = Ui.bigButton("🌙 Close Day & View Report >>", new Color(230, 81, 0), e -> closeCurrentDay(false));
        closeDayBtn.setPreferredSize(new Dimension(265, 40));

        dock.add(actions, BorderLayout.WEST);
        dock.add(closeDayBtn, BorderLayout.EAST);
        return dock;
    }

    private JButton dockBtn(String text, Color bg, java.awt.event.ActionListener action) {
        JButton b = new JButton(text);
        b.setFont(new Font("SansSerif", Font.BOLD, 13));
        b.setBackground(bg);
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        b.setPreferredSize(new Dimension(148, 40));
        b.addActionListener(action);
        return b;
    }

    // =====================================================================
    //  START / RESUME LIVE DAY
    // =====================================================================
    public void startLiveSession(GameManager game) {
        this.game = game;
        this.paused = false;
        this.pauseBtn.setText("⏸ Pause");
        this.speedMultiplier = 1;
        this.speedBtn.setText("⏩ 1x");
        this.clockMinutes = 480.0; // 08:00 AM Morning
        this.liveServed = 0;
        this.liveItemsSold = 0;
        this.liveLost = 0;
        this.liveSalesToday = 0;
        this.spawnCooldown = 16;
        this.activeCustomers.clear();
        this.floatingTexts.clear();
        this.rainDrops.clear();

        this.todaysEvent = DailyEvent.random(random);
        String evText = todaysEvent.getName().toLowerCase();
        isRainy = evText.contains("rain");
        isPowerCut = evText.contains("power") || evText.contains("cut") || evText.contains("blackout");
        isFestival = evText.contains("festival") || evText.contains("exam") || evText.contains("fair");

        if (isRainy) {
            weatherBadge.setText("🌧 RAINY");
            weatherBadge.setBackground(new Color(66, 165, 245));
            weatherBadge.setForeground(Color.WHITE);
            for (int i = 0; i < 65; i++) {
                rainDrops.add(new RainDrop(random.nextInt(1100), random.nextInt(600), 6 + random.nextInt(5)));
            }
        } else if (isPowerCut) {
            weatherBadge.setText("⚡ POWER CUT");
            weatherBadge.setBackground(new Color(239, 83, 80));
            weatherBadge.setForeground(Color.WHITE);
        } else if (isFestival) {
            weatherBadge.setText("🎉 " + todaysEvent.getName().toUpperCase());
            weatherBadge.setBackground(new Color(255, 202, 40));
            weatherBadge.setForeground(new Color(33, 47, 90));
        } else {
            weatherBadge.setText("☀ " + todaysEvent.getName().toUpperCase());
            weatherBadge.setBackground(new Color(102, 187, 106));
            weatherBadge.setForeground(Color.WHITE);
        }

        updateClockBadge();
        refreshHud();
        SoundManager.playOpenBell();
        timer.start();

        GameManager.MorningDeal deal = game.getOrCreateMorningDeal();
        boolean hasDeal = (deal != null && !deal.resolved);
        dealBtn.setVisible(hasDeal);
        if (hasDeal && lastDealPopupDay != game.getCurrentDay()) {
            lastDealPopupDay = game.getCurrentDay();
            SwingUtilities.invokeLater(this::openMorningDealDialog);
        }
    }

    public void refreshHud() {
        if (game == null) return;
        shopHeaderLabel.setText(game.getBusinessName());
        rankBadge.setText("★ " + game.getShopRank().toUpperCase());
        dayCardVal.setText("Day " + game.getCurrentDay() + "/" + game.getTotalDays()
                + "  •  Served: " + liveServed);
        cashCardVal.setText(String.format("Tk %,.0f", game.getMoney()));
        repCardVal.setText(Math.round(game.getReputation()) + " / 100");
        int pct = (int) Math.max(0, Math.min(100, (game.getNetWorth() / game.getGoal()) * 100));
        goalCardVal.setText(pct + "%  (Goal: Tk " + String.format("%,.0f", game.getGoal()) + ")");

        GameManager.MorningDeal deal = game.getOrCreateMorningDeal();
        dealBtn.setVisible(deal != null && !deal.resolved);
    }

    private void togglePause() {
        paused = !paused;
        pauseBtn.setText(paused ? "▶ Resume" : "⏸ Pause");
    }

    private void toggleSpeed() {
        speedMultiplier = (speedMultiplier == 1) ? 2 : (speedMultiplier == 2 ? 4 : 1);
        speedBtn.setText("⏩ " + speedMultiplier + "x");
    }

    // =====================================================================
    //  CONTINUOUS REAL-TIME SIMULATION LOOP WITH TYCOON CLOCK
    // =====================================================================
    private void updateSimulation() {
        if (game == null || paused) return;

        for (int step = 0; step < speedMultiplier; step++) {
            animTick++;

            clockMinutes += 0.45;
            if (animTick % 5 == 0) {
                updateClockBadge();
            }

            if (clockMinutes >= 1320.0) {
                clockMinutes = 1320.0;
                updateClockBadge();
                closeCurrentDay(true);
                return;
            }

            if (isRainy) {
                int w = Math.max(900, canvas.getWidth());
                int h = Math.max(480, canvas.getHeight());
                for (RainDrop rd : rainDrops) {
                    rd.x -= 2.5;
                    rd.y += rd.speed;
                    if (rd.y > h) {
                        rd.y = 58;
                        rd.x = random.nextInt(w);
                    }
                    if (rd.x < 0) rd.x += w;
                }
            }

            spawnCooldown--;
            if (spawnCooldown <= 0 && activeCustomers.size() < 15) {
                activeCustomers.add(new AnimatedCustomer(random));
                String period = getTimePeriod();
                int rushBonus = (period.equals("NOON") || period.equals("AFTERNOON")) ? 10 : 0;
                double repBonus = game.getReputation() / 100.0;
                int baseDelay = (int) (52 - repBonus * 20 - rushBonus - Math.min(14, game.getStaffList().size() * 4));
                if (isFestival) baseDelay -= 10;
                spawnCooldown = Math.max(14, baseDelay + random.nextInt(12));
            }

            Iterator<AnimatedCustomer> it = activeCustomers.iterator();
            while (it.hasNext()) {
                AnimatedCustomer c = it.next();
                c.update();
                if (c.justArrivedAtShelf) {
                    c.justArrivedAtShelf = false;
                    evaluateShelfDecision(c);
                }
                if (c.justReachedCounter) {
                    c.justReachedCounter = false;
                    completePurchaseAtCounter(c);
                }
                if (c.done) {
                    it.remove();
                }
            }

            Iterator<FloatingText> ftIt = floatingTexts.iterator();
            while (ftIt.hasNext()) {
                FloatingText ft = ftIt.next();
                ft.y -= 1.0;
                ft.alpha -= 0.022f;
                if (ft.alpha <= 0) ftIt.remove();
            }
        }
        canvas.repaint();
    }

    private void evaluateShelfDecision(AnimatedCustomer c) {
        ArrayList<Item> items = game.getInventory().getItems();
        if (items.isEmpty()) {
            c.willBuy = false;
            return;
        }
        Item chosen = items.get(random.nextInt(items.size()));
        c.chosenItem = chosen;

        if (chosen.getStock() <= 0) {
            c.willBuy = false;
            liveLost++;
            floatingTexts.add(new FloatingText("Out of Stock!", c.x, c.y - 36, new Color(225, 65, 65)));
            SoundManager.playNegative();
            return;
        }

        double ratio = chosen.getSellingPrice() / chosen.getMarketPrice();
        if (ratio > c.maxTolerance) {
            c.willBuy = false;
            liveLost++;
            floatingTexts.add(new FloatingText("Too Expensive!", c.x, c.y - 36, new Color(230, 81, 0)));
            SoundManager.playNegative();
            return;
        }

        c.willBuy = true;
        c.desiredQty = Math.min(chosen.getStock(), (ratio < 0.92 ? 2 : 1) + random.nextInt(2));
    }

    private void completePurchaseAtCounter(AnimatedCustomer c) {
        if (c.chosenItem == null) return;
        int qty = Math.min(c.desiredQty, c.chosenItem.getStock());
        if (qty <= 0) {
            liveLost++;
            floatingTexts.add(new FloatingText("Sold Out!", c.x, c.y - 36, new Color(225, 65, 65)));
            SoundManager.playNegative();
            return;
        }
        double total = qty * c.chosenItem.getSellingPrice();
        if (game.processLiveSale(c.chosenItem, qty, total)) {
            liveServed++;
            liveItemsSold += qty;
            liveSalesToday += total;
            floatingTexts.add(new FloatingText("+Tk " + Math.round(total), c.x, c.y - 36, new Color(34, 180, 75)));
            SoundManager.playCash();
            refreshHud();
        }
    }

    // =====================================================================
    //  IN-GAME POP-UP MANAGEMENT DIALOGS
    // =====================================================================
    private void openStockAndPriceDialog() {
        boolean wasPaused = paused;
        paused = true;

        DefaultTableModel model = new DefaultTableModel(
                new String[]{"ID", "Item", "Category", "Stock", "Buy Cost", "Your Price", "Market"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
        };
        Runnable reloadTable = () -> {
            model.setRowCount(0);
            for (Item it : game.getInventory().getItems()) {
                model.addRow(new Object[]{it.getItemId(), it.getItemName(), it.getCategory(),
                        it.getStock(), String.format("Tk %.1f", it.getBuyingCost()),
                        String.format("Tk %.1f", it.getSellingPrice()),
                        String.format("Tk %.0f", it.getMarketPrice())});
            }
        };
        reloadTable.run();

        JTable table = new JTable(model);
        table.setRowHeight(26);
        table.setFont(Ui.NORMAL);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setPreferredSize(new Dimension(640, 260));

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        btns.add(Ui.button("Set Selling Price...", e -> {
            int row = table.getSelectedRow();
            if (row < 0) { Ui.info(this, "Select an item row first."); return; }
            int id = (int) model.getValueAt(row, 0);
            Item it = game.getInventory().searchItem(id);
            String in = JOptionPane.showInputDialog(this, "New selling price for " + it.getItemName()
                    + " (Market: Tk " + Math.round(it.getMarketPrice()) + "):", it.getSellingPrice());
            if (in == null) return;
            try {
                game.setPrice(id, Double.parseDouble(in.trim()));
                reloadTable.run();
                refreshHud();
            } catch (Exception ex) { Ui.error(this, ex.getMessage()); }
        }));

        btns.add(Ui.button("Quick Buy +20 Stock", e -> {
            int row = table.getSelectedRow();
            if (row < 0) { Ui.info(this, "Select an item row first."); return; }
            int id = (int) model.getValueAt(row, 0);
            try {
                double paid = game.buyStock(1, id, 20);
                SoundManager.playCoin();
                reloadTable.run();
                refreshHud();
                Ui.info(this, String.format("Restocked +20 units! Paid Tk %.0f.", paid));
            } catch (Exception ex) { Ui.error(this, ex.getMessage()); }
        }));

        btns.add(Ui.button("Bulk Order (+50 @ 10% Off)", e -> {
            int row = table.getSelectedRow();
            if (row < 0) { Ui.info(this, "Select an item row first."); return; }
            int id = (int) model.getValueAt(row, 0);
            try {
                double paid = game.buyStock(2, id, 50);
                SoundManager.playCoin();
                reloadTable.run();
                refreshHud();
                Ui.info(this, String.format("Bulk restocked +50 units! Paid Tk %.0f.", paid));
            } catch (Exception ex) { Ui.error(this, ex.getMessage()); }
        }));

        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.add(scroll, BorderLayout.CENTER);
        panel.add(btns, BorderLayout.SOUTH);

        JOptionPane.showMessageDialog(this, panel, "In-Game Stock & Price Manager", JOptionPane.PLAIN_MESSAGE);
        paused = wasPaused;
    }

    private void openUpgradesDialog() {
        boolean wasPaused = paused;
        paused = true;

        DefaultListModel<String> listModel = new DefaultListModel<>();
        Runnable reload = () -> {
            listModel.clear();
            for (ShopUpgrade u : game.getUpgrades()) listModel.addElement(u.toString());
        };
        reload.run();

        JList<String> list = new JList<>(listModel);
        list.setFont(Ui.NORMAL);
        JScrollPane scroll = new JScrollPane(list);
        scroll.setPreferredSize(new Dimension(520, 200));

        JButton buyBtn = Ui.bigButton("Upgrade Selected (Live Visual Change!)", Ui.ACCENT, e -> {
            int idx = list.getSelectedIndex();
            if (idx < 0) { Ui.info(this, "Select an upgrade first."); return; }
            try {
                game.buyUpgrade(idx);
                SoundManager.playCoin();
                reload.run();
                refreshHud();
                canvas.repaint();
            } catch (Exception ex) { Ui.error(this, ex.getMessage()); }
        });

        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.add(new JLabel("Upgrades immediately transform your shop floor, shelves & counter!"), BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        panel.add(buyBtn, BorderLayout.SOUTH);

        JOptionPane.showMessageDialog(this, panel, "Shop Upgrades", JOptionPane.PLAIN_MESSAGE);
        paused = wasPaused;
    }

    private void openStaffAndBankDialog() {
        boolean wasPaused = paused;
        paused = true;

        JPanel panel = new JPanel(new GridLayout(0, 1, 6, 6));
        panel.setPreferredSize(new Dimension(460, 260));
        panel.add(Ui.heading("Hire Staff (Appears behind counter immediately)"));

        JPanel staffBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        staffBtns.add(Ui.button("Hire Cashier (Tk 240)", e -> {
            try {
                game.hireStaff(new Cashier("Rafi " + (game.getStaffList().size() + 1)));
                SoundManager.playCoin();
                refreshHud();
                canvas.repaint();
                Ui.info(this, "Cashier hired!");
            } catch (Exception ex) { Ui.error(this, ex.getMessage()); }
        }));
        staffBtns.add(Ui.button("Hire Sales Asst (Tk 300)", e -> {
            try {
                game.hireStaff(new SalesAssistant("Nila " + (game.getStaffList().size() + 1)));
                SoundManager.playCoin();
                refreshHud();
                canvas.repaint();
                Ui.info(this, "Sales Assistant hired!");
            } catch (Exception ex) { Ui.error(this, ex.getMessage()); }
        }));
        panel.add(staffBtns);

        panel.add(Ui.heading("Marketing & Loyalty"));
        JPanel mktBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        mktBtns.add(Ui.button("Flyers Ad (Tk 200)", e -> {
            try {
                game.startCampaign(0);
                SoundManager.playCoin();
                refreshHud();
                Ui.info(this, "Flyers campaign active!");
            } catch (Exception ex) { Ui.error(this, ex.getMessage()); }
        }));
        mktBtns.add(Ui.button("Stationery Club (Tk " + LoyaltyProgram.LAUNCH_COST + ")", e -> {
            try {
                game.launchLoyaltyProgram();
                SoundManager.playCoin();
                refreshHud();
                Ui.info(this, "Stationery Club launched!");
            } catch (Exception ex) { Ui.error(this, ex.getMessage()); }
        }));
        panel.add(mktBtns);

        panel.add(Ui.heading("Bank Loan"));
        JPanel loanBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        loanBtns.add(Ui.button("Borrow Tk 3,000", e -> {
            try {
                game.takeLoan(3000);
                SoundManager.playCash();
                refreshHud();
                Ui.info(this, "Borrowed Tk 3,000.");
            } catch (Exception ex) { Ui.error(this, ex.getMessage()); }
        }));
        loanBtns.add(Ui.button("Repay Full Loan", e -> {
            try {
                if (game.getLoan() == null) { Ui.info(this, "No active loan."); return; }
                game.repayLoan(game.getLoan().getRemaining());
                SoundManager.playCoin();
                refreshHud();
                Ui.info(this, "Loan repaid!");
            } catch (Exception ex) { Ui.error(this, ex.getMessage()); }
        }));
        panel.add(loanBtns);

        JOptionPane.showMessageDialog(this, panel, "Staff, Marketing & Bank", JOptionPane.PLAIN_MESSAGE);
        paused = wasPaused;
    }

    private void openMorningDealDialog() {
        GameManager.MorningDeal deal = game.getOrCreateMorningDeal();
        if (deal == null || deal.resolved) return;

        boolean wasPaused = paused;
        paused = true;
        Object[] options = {"Accept Offer", "Check Stock First", "Decline"};
        int choice = JOptionPane.showOptionDialog(this, deal.description,
                "Special Offer — " + deal.title, JOptionPane.YES_NO_CANCEL_OPTION,
                JOptionPane.QUESTION_MESSAGE, null, options, options[0]);

        if (choice == 0) {
            try {
                String res = game.acceptMorningDeal();
                SoundManager.playCash();
                refreshHud();
                Ui.info(this, res);
            } catch (Exception ex) { Ui.error(this, ex.getMessage()); }
        } else if (choice == 2) {
            game.declineMorningDeal();
            refreshHud();
        }
        paused = wasPaused;
    }

    private void saveGame() {
        try {
            FileManager.saveGame(game);
            Ui.info(this, "Game saved!");
        } catch (IOException e) {
            Ui.error(this, "Save failed: " + e.getMessage());
        }
    }

    private void closeCurrentDay(boolean autoClosedAtNight) {
        if (!autoClosedAtNight) {
            if (!Ui.confirm(this, "Close the shop at " + getFormattedClock()
                    + "?\nCustomers served so far: " + liveServed + " (" + liveItemsSold + " items)"
                    + "\nNightly rent, salaries & bills will be settled now.")) {
                return;
            }
        }
        timer.stop();
        if (autoClosedAtNight) {
            Ui.info(this, "10:00 PM Night Closing! Closing shop for Day " + game.getCurrentDay() + ".");
        }
        DayReport report = game.closeLiveDay(todaysEvent, liveServed, liveItemsSold, liveLost, liveSalesToday, getFormattedClock());
        frame.showReportAfterLive(report);
    }

    // =====================================================================
    //  2D SHOP FLOOR CANVAS WITH DYNAMIC SKY & CHIBI CHARACTERS
    // =====================================================================
    private class ShopCanvas extends JPanel {
        ShopCanvas() {
            setBackground(new Color(242, 236, 225));
            setBorder(BorderFactory.createLineBorder(new Color(70, 82, 110), 3));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (game == null) return;

            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            String period = getTimePeriod();

            int shelfLv = 0, counterLv = 0, comfortLv = 0;
            for (ShopUpgrade u : game.getUpgrades()) {
                String t = u.getTitle().toLowerCase();
                if (t.contains("storage") || t.contains("shelf") || t.contains("cabinet")) shelfLv = u.getLevel();
                else if (t.contains("counter")) counterLv = u.getLevel();
                else comfortLv = u.getLevel();
            }

            // 1. Floor Tiles
            Color tileLight = (comfortLv >= 2) ? new Color(252, 250, 245) : new Color(244, 238, 226);
            Color tileDark  = (comfortLv >= 2) ? new Color(232, 238, 246) : new Color(230, 222, 206);
            g2.setColor(tileLight);
            g2.fillRect(0, 0, w, h);
            g2.setColor(tileDark);
            for (int x = 0; x < w; x += 48) {
                for (int y = 0; y < h; y += 48) {
                    if (((x / 48) + (y / 48)) % 2 == 0) g2.fillRect(x, y, 48, 48);
                }
            }

            if (comfortLv >= 1) {
                g2.setColor(new Color(183, 28, 28, 190));
                g2.fillRoundRect(42, h / 2 - 45, 65, 90, 10, 10);
                g2.setColor(new Color(255, 213, 79));
                g2.drawRoundRect(46, h / 2 - 41, 57, 82, 8, 8);
            }
            if (comfortLv >= 2) {
                drawPlant(g2, 55, 82);
                drawPlant(g2, 55, h - 38);
            }

            // 2. Top Wall & Dynamic Time-of-Day Windows
            g2.setColor(new Color(45, 56, 82));
            g2.fillRect(0, 0, w, 62);
            g2.setColor(new Color(255, 213, 79));
            g2.setFont(new Font("SansSerif", Font.BOLD, 18));
            g2.drawString("★ " + game.getBusinessName().toUpperCase() + " ★", 22, 38);

            drawWallWindow(g2, w / 2 - 190, 12, 95, 38, period);
            drawWallWindow(g2, w / 2 + 120, 12, 95, 38, period);

            if (comfortLv >= 1) {
                g2.setColor(new Color(240, 244, 248));
                g2.fillRoundRect(w - 190, 12, 110, 28, 8, 8);
                g2.setColor(new Color(100, 115, 135));
                g2.setFont(new Font("SansSerif", Font.BOLD, 10));
                g2.drawString("AC Lv." + comfortLv, w - 165, 26);
                if (!isPowerCut || comfortLv >= 3) {
                    g2.setColor(new Color(129, 212, 250, 170));
                    int wave = (animTick / 4) % 10;
                    g2.drawArc(w - 170, 40 + wave, 30, 10, 180, 180);
                    g2.drawArc(w - 130, 40 + wave, 30, 10, 180, 180);
                }
            }

            if (isFestival) {
                Color[] cols = {Color.RED, Color.YELLOW, Color.CYAN, Color.GREEN, Color.MAGENTA};
                for (int fx = 240; fx < w - 220; fx += 24) {
                    g2.setColor(cols[(fx / 24) % cols.length]);
                    g2.fillPolygon(new int[]{fx, fx + 20, fx + 10}, new int[]{62, 62, 78}, 3);
                }
            }

            // 3. Entrance Door
            g2.setColor(new Color(67, 160, 71));
            g2.fillRoundRect(12, h / 2 - 55, 24, 110, 8, 8);
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("SansSerif", Font.BOLD, 11));
            g2.drawString("IN", 18, h / 2 + 4);

            // 4. Upgraded Shelves
            drawUpgradedShelf(g2, w / 2 - 150, 95, "PENS & PENCILS", new Color(66, 133, 244), shelfLv);
            drawUpgradedShelf(g2, w / 2 + 40, 95, "NOTEBOOKS & FILES", new Color(251, 140, 0), shelfLv);
            drawUpgradedShelf(g2, w / 2 - 150, h - 155, "ART SUPPLIES", new Color(156, 39, 176), shelfLv);
            drawUpgradedShelf(g2, w / 2 + 40, h - 155, "OFFICE & BAGS", new Color(0, 150, 136), shelfLv);
            if (shelfLv >= 2) {
                drawUpgradedShelf(g2, w / 2 - 55, h / 2 - 28, "VIP DISPLAY", new Color(216, 27, 96), shelfLv);
            }

            // 5. Cash Counter
            int counterX = w - 168;
            int counterY = h / 2 - 75;
            int counterH = 150 + counterLv * 12;
            Color counterWood = (counterLv == 0) ? new Color(121, 85, 72)
                    : (counterLv == 1 ? new Color(78, 52, 46) : new Color(38, 50, 56));
            g2.setColor(counterWood);
            g2.fillRoundRect(counterX, counterY - (counterLv * 6), 46, counterH, 12, 12);
            if (counterLv >= 2) {
                g2.setColor(new Color(255, 213, 79));
                g2.drawRoundRect(counterX + 2, counterY - (counterLv * 6) + 2, 42, counterH - 4, 10, 10);
            }
            g2.setColor(new Color(255, 235, 59));
            g2.fillRect(counterX + 9, counterY + 22, 28, 22);
            if (counterLv >= 1) {
                g2.setColor(new Color(129, 212, 250));
                g2.fillRect(counterX + 9, counterY + 95, 28, 22);
            }

            // 6. Cute Chibi Staff
            List<Staff> staff = game.getStaffList();
            if (staff.isEmpty()) {
                drawChibiCharacter(g2, counterX + 72, h / 2, new Color(46, 125, 50), new Color(255, 255, 255), "You", false, 0);
            } else {
                for (int i = 0; i < staff.size(); i++) {
                    drawChibiCharacter(g2, counterX + 72, (h / 2 - 44) + i * 48,
                            new Color(25, 118, 210), new Color(255, 213, 79), staff.get(i).getName(), false, i * 3);
                }
            }

            // 7. Cute Chibi Customers
            for (AnimatedCustomer c : activeCustomers) {
                drawChibiCustomer(g2, c);
            }

            // 8. Evening / Night / Rain / Power-cut Ambient Lighting
            if (isRainy) {
                g2.setColor(new Color(100, 181, 246, 110));
                for (RainDrop rd : rainDrops) {
                    g2.drawLine((int) rd.x, (int) rd.y, (int) rd.x - 4, (int) rd.y + 10);
                }
            }
            if (period.equals("EVENING")) {
                g2.setColor(new Color(255, 143, 0, 28));
                g2.fillRect(0, 62, w, h - 62);
            } else if (period.equals("NIGHT")) {
                g2.setColor(new Color(18, 24, 58, 55));
                g2.fillRect(0, 62, w, h - 62);
            }
            if (isPowerCut) {
                int darkness = (comfortLv >= 2) ? 55 : 120;
                g2.setColor(new Color(15, 20, 35, darkness));
                g2.fillRect(0, 62, w, h - 62);
            }

            // 9. Floating Texts
            for (FloatingText ft : floatingTexts) {
                g2.setFont(new Font("SansSerif", Font.BOLD, 15));
                g2.setColor(new Color(ft.color.getRed(), ft.color.getGreen(), ft.color.getBlue(),
                        Math.max(0, Math.min(255, (int) (ft.alpha * 255)))));
                g2.drawString(ft.text, (int) ft.x - 24, (int) ft.y);
            }
        }

        private void drawWallWindow(Graphics2D g2, int x, int y, int w, int h, String period) {
            Color sky;
            if (isRainy) sky = new Color(84, 110, 122);
            else if (period.equals("EVENING")) sky = new Color(255, 138, 101);
            else if (period.equals("NIGHT")) sky = new Color(26, 35, 126);
            else sky = new Color(129, 212, 250);

            g2.setColor(sky);
            g2.fillRect(x, y, w, h);
            if (period.equals("NIGHT") && !isRainy) {
                g2.setColor(new Color(255, 245, 157));
                g2.fillOval(x + w - 22, y + 6, 10, 10);
            }
            g2.setColor(Color.WHITE);
            g2.drawRect(x, y, w, h);
            g2.drawLine(x + w / 2, y, x + w / 2, y + h);
        }

        private void drawPlant(Graphics2D g2, int x, int y) {
            g2.setColor(new Color(161, 102, 47));
            g2.fillRect(x - 10, y, 20, 16);
            g2.setColor(new Color(56, 142, 60));
            g2.fillOval(x - 14, y - 14, 16, 16);
            g2.fillOval(x - 2, y - 14, 16, 16);
            g2.fillOval(x - 8, y - 20, 16, 16);
        }

        private void drawUpgradedShelf(Graphics2D g2, int x, int y, String label, Color accent, int level) {
            int shelfW = 148 + level * 8;
            int shelfH = 56 + level * 3;
            g2.setColor(level >= 2 ? new Color(93, 64, 55) : new Color(141, 110, 99));
            g2.fillRoundRect(x, y, shelfW, shelfH, 10, 10);
            if (level >= 1) {
                g2.setColor(new Color(255, 213, 79));
                g2.drawRoundRect(x, y, shelfW, shelfH, 10, 10);
            }
            g2.setColor(accent);
            g2.fillRect(x + 8, y + 7, shelfW - 16, 10);
            int itemCount = 4 + level * 3;
            for (int i = 0; i < itemCount; i++) {
                int ix = x + 12 + (i * ((shelfW - 24) / itemCount));
                g2.setColor((i % 2 == 0) ? new Color(255, 245, 157) : new Color(179, 229, 252));
                g2.fillRect(ix, y + 20, 8, 10);
            }
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("SansSerif", Font.BOLD, 10));
            g2.drawString(label, x + 12, y + shelfH - 9);
        }

        private void drawChibiCharacter(Graphics2D g2, int x, int y, Color shirt, Color hat,
                                        String tag, boolean loyal, int walkPhase) {
            int bob = (int) (Math.sin((animTick + walkPhase) * 0.35) * 3);
            int drawY = y + bob;

            g2.setColor(new Color(0, 0, 0, 45));
            g2.fillOval(x - 14, y + 12, 28, 9);

            if (loyal) {
                g2.setColor(new Color(255, 193, 7));
                g2.setStroke(new BasicStroke(2f));
                g2.drawOval(x - 18, y + 8, 36, 14);
            }

            int footSwing = (int) (Math.sin((animTick + walkPhase) * 0.4) * 3);
            g2.setColor(new Color(55, 40, 35));
            g2.fillOval(x - 10, y + 8 + footSwing, 8, 6);
            g2.fillOval(x + 2, y + 8 - footSwing, 8, 6);

            g2.setColor(shirt);
            g2.fillRoundRect(x - 11, drawY - 4, 22, 16, 8, 8);
            g2.setColor(new Color(35, 30, 45));
            g2.setStroke(new BasicStroke(1.3f));
            g2.drawRoundRect(x - 11, drawY - 4, 22, 16, 8, 8);

            g2.setColor(new Color(255, 224, 189));
            g2.fillOval(x - 15, drawY - 28, 30, 27);
            g2.setColor(new Color(35, 30, 45));
            g2.drawOval(x - 15, drawY - 28, 30, 27);

            g2.setColor(hat);
            g2.fillArc(x - 16, drawY - 30, 32, 17, 0, 180);
            g2.setColor(new Color(35, 30, 45));
            g2.drawArc(x - 16, drawY - 30, 32, 17, 0, 180);

            g2.setColor(new Color(25, 25, 35));
            g2.fillOval(x - 8, drawY - 17, 5, 6);
            g2.fillOval(x + 3, drawY - 17, 5, 6);
            g2.setColor(Color.WHITE);
            g2.fillOval(x - 7, drawY - 16, 2, 2);
            g2.fillOval(x + 4, drawY - 16, 2, 2);

            g2.setColor(new Color(255, 138, 128, 180));
            g2.fillOval(x - 12, drawY - 11, 5, 3);
            g2.fillOval(x + 7, drawY - 11, 5, 3);

            g2.setColor(new Color(30, 35, 50));
            g2.setFont(new Font("SansSerif", Font.BOLD, 10));
            g2.drawString(tag, x - g2.getFontMetrics().stringWidth(tag) / 2, y + 26);
        }

        private void drawChibiCustomer(Graphics2D g2, AnimatedCustomer c) {
            Color shirt, hat;
            switch (c.type) {
                case "Student":
                    shirt = new Color(30, 136, 229);
                    hat = new Color(255, 213, 79);
                    break;
                case "Office":
                    shirt = new Color(67, 160, 71);
                    hat = new Color(69, 90, 100);
                    break;
                default:
                    shirt = new Color(156, 39, 176);
                    hat = new Color(255, 112, 67);
                    break;
            }
            drawChibiCharacter(g2, (int) c.x, (int) c.y, shirt, hat, c.name, c.loyal, c.phase);

            if (c.state == 1 && c.chosenItem != null) {
                String label = c.chosenItem.getItemName();
                int bw = Math.max(68, label.length() * 6 + 14);
                g2.setColor(Color.WHITE);
                g2.fillRoundRect((int) c.x - bw / 2, (int) c.y - 52, bw, 19, 8, 8);
                g2.setColor(new Color(60, 70, 90));
                g2.drawRoundRect((int) c.x - bw / 2, (int) c.y - 52, bw, 19, 8, 8);
                g2.setFont(new Font("SansSerif", Font.BOLD, 10));
                g2.drawString(label, (int) c.x - bw / 2 + 7, (int) c.y - 39);
            }
        }
    }

    // =====================================================================
    //  ANIMATED CUSTOMER ENTITY
    // =====================================================================
    private class AnimatedCustomer {
        final String name;
        final String type;
        final boolean loyal;
        final double maxTolerance;
        final int phase;

        double x = 35;
        double y;
        double targetX, targetY;
        int state = 0;
        int waitTimer = 0;

        Item chosenItem;
        int desiredQty = 1;
        boolean willBuy = false;

        boolean justArrivedAtShelf = false;
        boolean justReachedCounter = false;
        boolean done = false;

        AnimatedCustomer(Random rnd) {
            this.name = GameConfig.CUSTOMER_NAMES.get(rnd.nextInt(GameConfig.CUSTOMER_NAMES.size()));
            int r = rnd.nextInt(100);
            if (r < 40) { this.type = "Student"; this.maxTolerance = 1.25; }
            else if (r < 72) { this.type = "Office"; this.maxTolerance = 1.40; }
            else { this.type = "Artist"; this.maxTolerance = 1.50; }
            this.loyal = game.getLoyalty().isActive() && rnd.nextDouble() < 0.30;
            this.phase = rnd.nextInt(20);

            int h = Math.max(420, canvas.getHeight());
            int w = Math.max(800, canvas.getWidth());
            this.y = h / 2.0 + rnd.nextInt(40) - 20;

            int shelfChoice = rnd.nextInt(4);
            this.targetX = (w / 2.0 - 70) + (shelfChoice % 2) * 180 + rnd.nextInt(36) - 18;
            this.targetY = (shelfChoice < 2) ? 175 : (h - 180);
        }

        void update() {
            int w = Math.max(800, canvas.getWidth());
            int h = Math.max(420, canvas.getHeight());
            double speed = 4.5;

            if (state == 0) {
                if (moveTowards(targetX, targetY, speed)) {
                    state = 1;
                    waitTimer = 24;
                    justArrivedAtShelf = true;
                }
            } else if (state == 1) {
                waitTimer--;
                if (waitTimer <= 0) {
                    if (willBuy) {
                        state = 2;
                        targetX = w - 188;
                        targetY = h / 2.0 + (random.nextInt(60) - 30);
                    } else {
                        state = 3;
                        targetX = 20;
                        targetY = h / 2.0;
                    }
                }
            } else if (state == 2) {
                if (moveTowards(targetX, targetY, speed)) {
                    justReachedCounter = true;
                    state = 3;
                    targetX = 20;
                    targetY = h / 2.0;
                }
            } else if (state == 3) {
                if (moveTowards(targetX, targetY, speed + 0.8)) {
                    done = true;
                }
            }
        }

        private boolean moveTowards(double tx, double ty, double speed) {
            double dx = tx - x;
            double dy = ty - y;
            double dist = Math.hypot(dx, dy);
            if (dist <= speed) {
                x = tx;
                y = ty;
                return true;
            }
            x += (dx / dist) * speed;
            y += (dy / dist) * speed;
            return false;
        }
    }

    private static class FloatingText {
        final String text;
        double x, y;
        float alpha = 1.0f;
        final Color color;

        FloatingText(String text, double x, double y, Color color) {
            this.text = text;
            this.x = x;
            this.y = y;
            this.color = color;
        }
    }

    private static class RainDrop {
        double x, y, speed;
        RainDrop(double x, double y, double speed) {
            this.x = x; this.y = y; this.speed = speed;
        }
    }
}