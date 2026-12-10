package com.stationerytycoon.gui;

import com.stationerytycoon.exceptions.*;
import com.stationerytycoon.game.FileManager;
import com.stationerytycoon.game.GameConfig;
import com.stationerytycoon.game.GameManager;
import com.stationerytycoon.model.*;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Rich 2D Tycoon Shop Screen with Installable Electronics Corner
 * AND Wholesale Godown Catalog to shop & unlock new products!
 */
public class ShopLivePanel extends JPanel {

    private final MainFrame frame;
    private GameManager game;
    private int lastDealPopupDay = -1;

    private final Timer timer;
    private int spawnCooldown = 25;
    private int passerbyCooldown = 18;
    private int carCooldown = 65;
    private int thiefCooldown = 360;
    private int speedMultiplier = 1;
    private boolean paused = false;
    private int animTick = 0;

    // Live Tycoon Clock (08:00 AM = 480 mins to 10:00 PM = 1320 mins)
    private double clockMinutes = 480.0;

    // Live daily counters
    private int liveServed = 0;
    private int liveItemsSold = 0;
    private int liveLost = 0;
    private double liveSalesToday = 0;

    // Milestone flags
    private boolean m5Reached = false;
    private boolean m15Reached = false;
    private boolean m30Reached = false;
    private boolean goalConfettiShown = false;

    // Weather & Event flags
    private DailyEvent todaysEvent;
    private boolean isRainy = false;
    private boolean isPowerCut = false;
    private boolean isFestival = false;

    private final List<AnimatedCustomer> activeCustomers = new ArrayList<>();
    private final List<Passerby> passersby = new ArrayList<>();
    private final List<StreetCar> streetCars = new ArrayList<>();
    private Shoplifter activeThief = null;
    private final List<FloatingText> floatingTexts = new ArrayList<>();
    private final List<RainDrop> rainDrops = new ArrayList<>();
    private final List<ConfettiPiece> confetti = new ArrayList<>();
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

    private int getElectronicsLevel() {
        if (game == null) return 0;
        for (ShopUpgrade u : game.getUpgrades()) {
            if (u.getType() == ShopUpgrade.Type.ELECTRONICS) {
                return u.getLevel();
            }
        }
        return 0;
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
        JPanel dock = new JPanel(new BorderLayout(8, 0));
        dock.setBackground(new Color(38, 46, 68));
        dock.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        actions.setOpaque(false);

        actions.add(dockBtn("📦 Stock & Prices", new Color(25, 118, 210), 146, e -> openStockAndPriceDialog()));
        actions.add(dockBtn("🏭 Wholesale Godown", new Color(216, 67, 21), 166, e -> openGodownDialog()));
        actions.add(dockBtn("🖨 Upgrades & Tech", new Color(142, 36, 170), 152, e -> openUpgradesDialog()));
        actions.add(dockBtn("👥 Staff & Bank", new Color(0, 137, 123), 134, e -> openStaffAndBankDialog()));
        actions.add(dockBtn("💾 Save", new Color(84, 110, 122), 82, e -> saveGame()));
        actions.add(dockBtn("🏠 Menu", new Color(90, 70, 70), 84, e -> {
            if (Ui.confirm(this, "Return to Main Menu? Save your game first!")) {
                timer.stop();
                frame.show(MainFrame.MENU);
            }
        }));

        JButton closeDayBtn = Ui.bigButton("🌙 Close Day >>", new Color(230, 81, 0), e -> closeCurrentDay(false));
        closeDayBtn.setPreferredSize(new Dimension(175, 40));

        dock.add(actions, BorderLayout.WEST);
        dock.add(closeDayBtn, BorderLayout.EAST);
        return dock;
    }

    private JButton dockBtn(String text, Color bg, int width, java.awt.event.ActionListener action) {
        JButton b = new JButton(text);
        b.setFont(new Font("SansSerif", Font.BOLD, 12));
        b.setBackground(bg);
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        b.setPreferredSize(new Dimension(width, 40));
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
        this.clockMinutes = 480.0;
        this.liveServed = 0;
        this.liveItemsSold = 0;
        this.liveLost = 0;
        this.liveSalesToday = 0;
        this.m5Reached = false;
        this.m15Reached = false;
        this.m30Reached = false;
        this.goalConfettiShown = (game.getNetWorth() >= game.getGoal());
        this.spawnCooldown = 16;
        this.passerbyCooldown = 10;
        this.carCooldown = 40;
        this.thiefCooldown = 340 + random.nextInt(160);
        this.activeCustomers.clear();
        this.passersby.clear();
        this.streetCars.clear();
        this.activeThief = null;
        this.floatingTexts.clear();
        this.rainDrops.clear();
        this.confetti.clear();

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

        if (!goalConfettiShown && game.getNetWorth() >= game.getGoal()) {
            goalConfettiShown = true;
            triggerConfetti("🌟 GOAL REACHED! STATIONERY TYCOON!");
        }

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

    private void triggerConfetti(String bannerMessage) {
        int w = Math.max(850, canvas.getWidth());
        int h = Math.max(450, canvas.getHeight());
        Color[] palette = {
            new Color(255, 213, 79), new Color(239, 83, 80),
            new Color(66, 165, 245), new Color(102, 187, 106),
            new Color(171, 71, 188), new Color(255, 112, 67)
        };
        for (int i = 0; i < 85; i++) {
            confetti.add(new ConfettiPiece(
                    120 + random.nextInt(Math.max(200, w - 220)),
                    75 + random.nextInt(40),
                    (random.nextDouble() - 0.5) * 4.5,
                    1.8 + random.nextDouble() * 3.2,
                    palette[random.nextInt(palette.length)]
            ));
        }
        floatingTexts.add(new FloatingText(bannerMessage, w / 2.0 - 90, h / 2.0 - 40, new Color(255, 193, 7)));
        SoundManager.playCash();
    }

    // =====================================================================
    //  CONTINUOUS REAL-TIME SIMULATION LOOP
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
                        rd.y = 70;
                        rd.x = random.nextInt(w);
                    }
                    if (rd.x < 0) rd.x += w;
                }
            }

            Iterator<ConfettiPiece> confIt = confetti.iterator();
            while (confIt.hasNext()) {
                ConfettiPiece cp = confIt.next();
                cp.x += cp.vx;
                cp.y += cp.vy;
                cp.life -= 0.012f;
                if (cp.life <= 0 || cp.y > canvas.getHeight()) confIt.remove();
            }

            carCooldown--;
            if (carCooldown <= 0 && streetCars.size() < 2) {
                boolean down = random.nextBoolean();
                int h = Math.max(460, canvas.getHeight());
                streetCars.add(new StreetCar(random, down ? 45 : h + 30, down ? 5.2 : -5.2));
                carCooldown = 95 + random.nextInt(90);
            }
            Iterator<StreetCar> carIt = streetCars.iterator();
            while (carIt.hasNext()) {
                StreetCar sc = carIt.next();
                sc.y += sc.vy;
                if (sc.y < 30 || sc.y > canvas.getHeight() + 50) carIt.remove();
            }

            passerbyCooldown--;
            if (passerbyCooldown <= 0 && passersby.size() < 6) {
                boolean fromTop = random.nextBoolean();
                int h = Math.max(450, canvas.getHeight());
                boolean wantsToShop = (activeCustomers.size() < 12) && (random.nextInt(100) < 42);
                passersby.add(new Passerby(random, fromTop ? 80 : h - 10, fromTop ? 2.4 : -2.4, wantsToShop));
                passerbyCooldown = 26 + random.nextInt(28);
            }

            Iterator<Passerby> pbIt = passersby.iterator();
            while (pbIt.hasNext()) {
                Passerby pb = pbIt.next();
                pb.y += pb.vy;
                int doorY = Math.max(220, canvas.getHeight() / 2);
                if (pb.wantsToEnter && Math.abs(pb.y - doorY) < 8) {
                    activeCustomers.add(new AnimatedCustomer(random, pb.name, pb.type));
                    pbIt.remove();
                    continue;
                }
                if (pb.y < 68 || pb.y > canvas.getHeight() + 15) {
                    pbIt.remove();
                }
            }

            spawnCooldown--;
            if (spawnCooldown <= 0 && activeCustomers.size() < 14) {
                activeCustomers.add(new AnimatedCustomer(random, null, null));
                String period = getTimePeriod();
                int rushBonus = (period.equals("NOON") || period.equals("AFTERNOON")) ? 10 : 0;
                double repBonus = game.getReputation() / 100.0;
                int baseDelay = (int) (56 - repBonus * 20 - rushBonus - Math.min(14, game.getStaffList().size() * 4));
                if (isFestival) baseDelay -= 10;
                spawnCooldown = Math.max(16, baseDelay + random.nextInt(14));
            }

            if (activeThief == null) {
                thiefCooldown--;
                if (thiefCooldown <= 0) {
                    activeThief = new Shoplifter(random);
                    thiefCooldown = 480 + random.nextInt(260);
                    floatingTexts.add(new FloatingText("⚠ Shoplifter Spotted! Click to Catch!", 260, 115, new Color(239, 83, 80)));
                    SoundManager.playNegative();
                }
            } else {
                activeThief.update();
                if (activeThief.reachedShelf) {
                    activeThief.reachedShelf = false;
                    if (game.hasManager()) {
                        game.applyLiveEventAdjustment(100, 1.5);
                        floatingTexts.add(new FloatingText("🛡 Manager Caught Thief! +Tk 100", activeThief.x, activeThief.y - 35, new Color(46, 125, 50)));
                        SoundManager.playCash();
                        refreshHud();
                        activeThief = null;
                    }
                } else if (activeThief.escaped) {
                    game.applyLiveEventAdjustment(-120, -1.5);
                    floatingTexts.add(new FloatingText("💸 Thief Escaped! -Tk 120", 160, canvas.getHeight() / 2.0 - 30, new Color(211, 47, 47)));
                    SoundManager.playNegative();
                    refreshHud();
                    activeThief = null;
                }
            }

            int queueSlot = 0;
            for (AnimatedCustomer c : activeCustomers) {
                if (c.state == 2) {
                    c.queueIndex = queueSlot++;
                }
            }

            Iterator<AnimatedCustomer> it = activeCustomers.iterator();
            while (it.hasNext()) {
                AnimatedCustomer c = it.next();
                c.update();
                if (c.justArrivedAtShelf) {
                    c.justArrivedAtShelf = false;
                    if (c.isElectronicsVisitor) {
                        completeElectronicsService(c);
                    } else {
                        evaluateShelfDecision(c);
                    }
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
                ft.alpha -= 0.020f;
                if (ft.alpha <= 0) ftIt.remove();
            }
        }
        canvas.repaint();
    }

    private void completeElectronicsService(AnimatedCustomer c) {
        int eLv = getElectronicsLevel();
        if (eLv <= 0 || isPowerCut) {
            c.willBuy = false;
            return;
        }
        double fee;
        String serviceLabel;
        if (eLv == 1) {
            fee = 20 + random.nextInt(16);
            serviceLabel = "Photocopy +Tk " + Math.round(fee);
        } else if (eLv == 2) {
            fee = 45 + random.nextInt(31);
            serviceLabel = (random.nextBoolean() ? "Color Print +Tk " : "Scan +Tk ") + Math.round(fee);
        } else {
            fee = 85 + random.nextInt(46);
            String[] services = {"Laminate +Tk ", "Spiral Bind +Tk ", "PC Print +Tk "};
            serviceLabel = services[random.nextInt(services.length)] + Math.round(fee);
        }

        game.applyLiveEventAdjustment(fee, 0.15);
        liveServed++;
        liveItemsSold++;
        liveSalesToday += fee;
        c.hasShoppingBag = true;
        c.willBuy = false;
        floatingTexts.add(new FloatingText("🖨 " + serviceLabel, c.x, c.y - 38, new Color(0, 150, 136)));
        SoundManager.playCash();
        checkMilestones();
        refreshHud();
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
            c.hasShoppingBag = true;
            floatingTexts.add(new FloatingText("+Tk " + Math.round(total), c.x, c.y - 36, new Color(34, 180, 75)));
            SoundManager.playCash();
            checkMilestones();
            refreshHud();
        }
    }

    private void checkMilestones() {
        if (liveServed == 5 && !m5Reached) {
            m5Reached = true;
            game.applyLiveEventAdjustment(200, 1.0);
            triggerConfetti("🎉 MILESTONE: 5 Served! +Tk 200");
        } else if (liveServed == 15 && !m15Reached) {
            m15Reached = true;
            game.applyLiveEventAdjustment(500, 2.0);
            triggerConfetti("🏆 MILESTONE: 15 Served! +Tk 500");
        } else if (liveServed == 30 && !m30Reached) {
            m30Reached = true;
            game.applyLiveEventAdjustment(1000, 3.0);
            triggerConfetti("👑 SUPERSTAR SHOP: 30 Served! +Tk 1,000");
        }
    }

    // =====================================================================
    //  WHOLESALE GODOWN DIALOG (SHOP & ADD NEW PRODUCTS TO YOUR STORE!)
    // =====================================================================
    private void openGodownDialog() {
        boolean wasPaused = paused;
        paused = true;

        DefaultTableModel godownModel = new DefaultTableModel(
                new String[]{"ID", "Product Name", "Category", "Wholesale Cost", "Market Price", "Initial Bundle", "Bundle Cost", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
        };

        Runnable reloadGodown = () -> {
            godownModel.setRowCount(0);
            for (GameManager.GodownProduct gp : game.getGodownCatalog()) {
                boolean owned = game.getInventory().hasItem(gp.itemId);
                godownModel.addRow(new Object[]{
                    gp.itemId,
                    gp.name,
                    gp.category,
                    String.format("Tk %.0f / unit", gp.unitCost),
                    String.format("Tk %.0f", gp.marketPrice),
                    gp.initialBundleQty + " units",
                    String.format("Tk %.0f", gp.getBundleTotalCost()),
                    owned ? "✅ IN YOUR SHOP" : "🆕 AVAILABLE TO ADD"
                });
            }
        };
        reloadGodown.run();

        JTable godownTable = new JTable(godownModel);
        godownTable.setRowHeight(28);
        godownTable.setFont(Ui.NORMAL);
        JScrollPane scroll = new JScrollPane(godownTable);
        scroll.setPreferredSize(new Dimension(760, 270));

        JLabel banner = new JLabel("🏭 WHOLESALE GODOWN: Buy initial stock of new stationery products to add them permanently to your shop!");
        banner.setFont(new Font("SansSerif", Font.BOLD, 13));
        banner.setForeground(new Color(33, 47, 90));

        JButton addBtn = Ui.bigButton("🛒 Buy Initial Bundle & Add to My Shop", new Color(216, 67, 21), e -> {
            int row = godownTable.getSelectedRow();
            if (row < 0) {
                Ui.info(this, "Select an item from the Wholesale Godown list first!");
                return;
            }
            int id = (int) godownModel.getValueAt(row, 0);
            try {
                String msg = game.addProductFromGodown(id);
                SoundManager.playCash();
                reloadGodown.run();
                refreshHud();
                canvas.repaint();
                Ui.info(this, msg);
            } catch (Exception ex) {
                Ui.error(this, ex.getMessage());
            }
        });

        JButton openStockBtn = Ui.button("📦 Go to My Shop Stock & Prices >>", e -> {
            Window w = SwingUtilities.getWindowAncestor(godownTable);
            if (w != null) w.dispose();
            openStockAndPriceDialog();
        });

        JPanel south = new JPanel(new BorderLayout(10, 0));
        south.add(addBtn, BorderLayout.CENTER);
        south.add(openStockBtn, BorderLayout.EAST);

        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.add(banner, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        panel.add(south, BorderLayout.SOUTH);

        JOptionPane.showMessageDialog(this, panel, "Wholesale Godown — Expand Your Shop Catalog", JOptionPane.PLAIN_MESSAGE);
        paused = wasPaused;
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
        scroll.setPreferredSize(new Dimension(680, 270));

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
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

        btns.add(Ui.button("🏭 Add More Items from Godown...", e -> {
            Window w = SwingUtilities.getWindowAncestor(table);
            if (w != null) w.dispose();
            openGodownDialog();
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
        scroll.setPreferredSize(new Dimension(640, 210));

        JButton buyBtn = Ui.bigButton("Install / Upgrade Selected (Appears Live in Shop!)", Ui.ACCENT, e -> {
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
        panel.add(new JLabel("Install Photocopy, Color Printer, Laminator & PC in your Electronics Corner!"), BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        panel.add(buyBtn, BorderLayout.SOUTH);

        JOptionPane.showMessageDialog(this, panel, "Shop Upgrades & Electronics Installation", JOptionPane.PLAIN_MESSAGE);
        paused = wasPaused;
    }

    private void openStaffAndBankDialog() {
        boolean wasPaused = paused;
        paused = true;

        JPanel panel = new JPanel(new GridLayout(0, 1, 6, 6));
        panel.setPreferredSize(new Dimension(500, 280));
        panel.add(Ui.heading("Hire Staff (Manager auto-catches shoplifters!)"));

        JPanel staffBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        staffBtns.add(Ui.button("Cashier (Tk 240)", e -> {
            try {
                game.hireStaff(new Cashier("Rafi " + (game.getStaffList().size() + 1)));
                SoundManager.playCoin();
                refreshHud();
                canvas.repaint();
                Ui.info(this, "Cashier hired!");
            } catch (Exception ex) { Ui.error(this, ex.getMessage()); }
        }));
        staffBtns.add(Ui.button("Sales Asst (Tk 300)", e -> {
            try {
                game.hireStaff(new SalesAssistant("Nila " + (game.getStaffList().size() + 1)));
                SoundManager.playCoin();
                refreshHud();
                canvas.repaint();
                Ui.info(this, "Sales Assistant hired!");
            } catch (Exception ex) { Ui.error(this, ex.getMessage()); }
        }));
        staffBtns.add(Ui.button("Manager (Tk 500)", e -> {
            try {
                game.hireStaff(new Manager("Tariq " + (game.getStaffList().size() + 1)));
                SoundManager.playCoin();
                refreshHud();
                canvas.repaint();
                Ui.info(this, "Manager hired! Shoplifters will now be caught automatically!");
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
    //  RICH 2D SHOP FLOOR CANVAS WITH ELECTRONICS & PRINT CORNER
    // =====================================================================
    private class ShopCanvas extends JPanel {
        ShopCanvas() {
            setBackground(new Color(242, 236, 225));
            setBorder(BorderFactory.createLineBorder(new Color(55, 65, 90), 3));

            addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    int mx = e.getX();
                    int my = e.getY();

                    if (activeThief != null && !paused) {
                        double dist = Math.hypot(mx - activeThief.x, my - activeThief.y);
                        if (dist <= 38) {
                            game.applyLiveEventAdjustment(150, 2.0);
                            floatingTexts.add(new FloatingText("🚨 CAUGHT THIEF! +Tk 150 & +2 Rep",
                                    activeThief.x, activeThief.y - 35, new Color(46, 125, 50)));
                            SoundManager.playCash();
                            activeThief = null;
                            refreshHud();
                            repaint();
                            return;
                        }
                    }

                    int ex = 140;
                    int ey = getHeight() - 165;
                    if (mx >= ex && mx <= ex + 175 && my >= ey && my <= ey + 96) {
                        openUpgradesDialog();
                    }
                }
            });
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
            boolean isEveningOrNight = period.equals("EVENING") || period.equals("NIGHT");

            int shelfLv = 0, counterLv = 0, comfortLv = 0, electronicsLv = 0;
            for (ShopUpgrade u : game.getUpgrades()) {
                if (u.getType() == ShopUpgrade.Type.STORAGE) shelfLv = u.getLevel();
                else if (u.getType() == ShopUpgrade.Type.COUNTER) counterLv = u.getLevel();
                else if (u.getType() == ShopUpgrade.Type.COMFORT) comfortLv = u.getLevel();
                else if (u.getType() == ShopUpgrade.Type.ELECTRONICS) electronicsLv = u.getLevel();
            }

            // 1. Outside Street, Zebra Crossing, Cars & Sidewalk
            g2.setColor(new Color(52, 58, 70));
            g2.fillRect(0, 74, 62, h - 74);
            g2.setColor(new Color(255, 213, 79, 210));
            for (int ry = 84; ry < h; ry += 42) {
                g2.fillRect(29, ry, 4, 20);
            }
            g2.setColor(new Color(235, 240, 245, 190));
            for (int zx = 6; zx <= 50; zx += 11) {
                g2.fillRect(zx, h / 2 - 22, 6, 44);
            }
            for (StreetCar sc : streetCars) {
                drawStreetCar(g2, sc, isEveningOrNight);
            }

            g2.setColor(new Color(198, 204, 212));
            g2.fillRect(62, 74, 42, h - 74);
            g2.setColor(new Color(145, 155, 168));
            for (int sy = 74; sy < h; sy += 32) {
                g2.drawLine(62, sy, 104, sy);
            }
            g2.setColor(new Color(95, 105, 118));
            g2.fillRect(62, 74, 4, h - 74);

            drawTree(g2, 78, 112);
            drawTree(g2, 78, h - 55);
            drawStreetLamp(g2, 72, h / 2 - 82, isEveningOrNight);
            drawStreetLamp(g2, 72, h / 2 + 82, isEveningOrNight);

            // 2. Indoor Polished Floor Tiles
            Color tileLight = (comfortLv >= 2) ? new Color(252, 249, 242) : new Color(243, 232, 214);
            Color tileDark  = (comfortLv >= 2) ? new Color(235, 241, 248) : new Color(230, 215, 192);
            g2.setColor(tileLight);
            g2.fillRect(104, 74, w - 104, h - 74);
            g2.setColor(tileDark);
            int tileSize = 44;
            for (int x = 104; x < w; x += tileSize) {
                for (int y = 74; y < h; y += tileSize) {
                    if (((x / tileSize) + (y / tileSize)) % 2 == 0) {
                        g2.fillRect(x, y, tileSize, tileSize);
                    }
                }
            }
            GradientPaint floorShadow = new GradientPaint(104, 74, new Color(30, 25, 20, 45), 104, 102, new Color(30, 25, 20, 0));
            g2.setPaint(floorShadow);
            g2.fillRect(104, 74, w - 104, 28);

            g2.setColor(new Color(183, 28, 28, 210));
            g2.fillRoundRect(118, h / 2 - 48, 68, 96, 12, 12);
            g2.setColor(new Color(255, 213, 79));
            g2.setStroke(new BasicStroke(2f));
            g2.drawRoundRect(123, h / 2 - 43, 58, 86, 8, 8);
            g2.setFont(new Font("SansSerif", Font.BOLD, 9));
            g2.drawString("WELCOME", 130, h / 2 + 3);

            drawPlant(g2, 124, 96);
            if (comfortLv >= 1) {
                drawPlant(g2, w - 45, 96);
                drawPlant(g2, w - 45, h - 38);
            }

            // 3. Shop Front Wall, Glass Entrance & Striped Awning
            g2.setColor(new Color(55, 71, 79));
            g2.fillRect(100, 74, 10, h - 74);
            g2.setColor(new Color(179, 229, 252, 170));
            g2.fillRect(102, 120, 6, h / 2 - 185);
            g2.fillRect(102, h / 2 + 65, 6, h / 2 - 135);

            int doorY = h / 2 - 54;
            g2.setColor(new Color(46, 125, 50));
            g2.fillRoundRect(96, doorY, 16, 108, 6, 6);
            g2.setColor(new Color(200, 238, 255, 190));
            g2.fillRect(99, doorY + 8, 10, 92);

            for (int sy = doorY - 4; sy < doorY + 112; sy += 14) {
                g2.setColor(((sy / 14) % 2 == 0) ? new Color(211, 47, 47) : new Color(255, 248, 225));
                g2.fillRoundRect(82, sy, 20, 14, 4, 4);
            }

            // 4. Top Back Wall
            GradientPaint wallGrad = new GradientPaint(0, 0, new Color(42, 54, 82), 0, 74, new Color(62, 78, 114));
            g2.setPaint(wallGrad);
            g2.fillRect(0, 0, w, 74);
            g2.setColor(new Color(109, 76, 65));
            g2.fillRect(0, 64, w, 10);
            g2.setColor(new Color(255, 213, 79));
            g2.drawLine(0, 64, w, 64);

            g2.setColor(new Color(28, 36, 56));
            g2.fillRoundRect(16, 12, 255, 44, 12, 12);
            g2.setColor(new Color(255, 213, 79));
            g2.setStroke(new BasicStroke(2f));
            g2.drawRoundRect(16, 12, 255, 44, 12, 12);
            g2.setFont(new Font("SansSerif", Font.BOLD, 16));
            g2.drawString("★ " + game.getBusinessName().toUpperCase(), 28, 40);

            drawWallWindow(g2, w / 2 - 150, 14, 100, 42, period);
            drawWallWindow(g2, w / 2 + 125, 14, 100, 42, period);
            drawWallPoster(g2, w / 2 - 22, 14);
            drawWallClock(g2, w / 2 + 52, 34);

            if (comfortLv >= 1) {
                g2.setColor(new Color(245, 247, 250));
                g2.fillRoundRect(w - 195, 14, 115, 30, 8, 8);
                g2.setColor(new Color(110, 125, 145));
                g2.drawRoundRect(w - 195, 14, 115, 30, 8, 8);
                g2.setFont(new Font("SansSerif", Font.BOLD, 10));
                g2.drawString("❄ AC Lv." + comfortLv, w - 168, 30);
                if (!isPowerCut || comfortLv >= 3) {
                    g2.setColor(new Color(129, 212, 250, 180));
                    int wave = (animTick / 4) % 10;
                    g2.drawArc(w - 175, 45 + wave, 30, 10, 180, 180);
                    g2.drawArc(w - 135, 45 + wave, 30, 10, 180, 180);
                }
            }

            int[] lampXs = {w / 2 - 90, w / 2 + 95, w - 165};
            for (int lx : lampXs) {
                g2.setColor(new Color(40, 45, 55));
                g2.fillRect(lx - 1, 64, 3, 14);
                g2.setColor(new Color(255, 193, 7));
                g2.fillArc(lx - 11, 74, 22, 14, 0, 180);
                if (isEveningOrNight && !isPowerCut) {
                    g2.setColor(new Color(255, 245, 157));
                    g2.fillOval(lx - 5, 80, 10, 6);
                }
            }

            if (isFestival) {
                Color[] cols = {Color.RED, Color.YELLOW, Color.CYAN, Color.GREEN, Color.MAGENTA};
                for (int fx = 280; fx < w - 210; fx += 24) {
                    g2.setColor(cols[(fx / 24) % cols.length]);
                    g2.fillPolygon(new int[]{fx, fx + 20, fx + 10}, new int[]{74, 74, 90}, 3);
                }
            }

            // 5. 3D Display Racks (shows extra VIP rack automatically when Godown items are added!)
            int totalItems = game.getInventory().getItems().size();
            draw3DDisplayRack(g2, w / 2 - 110, 108, "PENS & PENCILS", new Color(41, 121, 255), shelfLv, 0);
            draw3DDisplayRack(g2, w / 2 + 75, 108, "NOTEBOOKS & FILES", new Color(255, 145, 0), shelfLv, 1);
            draw3DDisplayRack(g2, w / 2 - 110, h - 162, "ART & COLORS", new Color(170, 0, 255), shelfLv, 2);
            draw3DDisplayRack(g2, w / 2 + 75, h - 162, "OFFICE & BAGS", new Color(0, 168, 150), shelfLv, 3);
            if (shelfLv >= 2 || totalItems > 6) {
                draw3DDisplayRack(g2, w / 2 - 15, h / 2 - 32,
                        "GODOWN SPECIALS (" + Math.max(0, totalItems - 6) + ")",
                        new Color(216, 27, 96), Math.max(shelfLv, 1), 4);
            }

            // 6. Installable Electronics & Print Corner
            drawElectronicsCorner(g2, 140, h - 165, electronicsLv);

            // 7. Cash Counter & Queue Line
            int counterX = w - 155;
            int counterY = h / 2 - 80;
            int counterH = 160 + counterLv * 12;

            g2.setColor(new Color(255, 193, 7, 150));
            g2.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 0, new float[]{8, 6}, 0));
            g2.drawLine(counterX - 18, h / 2, counterX - 155, h / 2);
            g2.setStroke(new BasicStroke(1.5f));

            g2.setColor(new Color(0, 0, 0, 45));
            g2.fillRoundRect(counterX + 6, counterY - (counterLv * 6) + 6, 50, counterH, 14, 14);

            Color counterWood = (counterLv == 0) ? new Color(121, 85, 72)
                    : (counterLv == 1 ? new Color(78, 52, 46) : new Color(38, 50, 56));
            g2.setColor(counterWood);
            g2.fillRoundRect(counterX, counterY - (counterLv * 6), 50, counterH, 14, 14);
            g2.setColor(counterLv >= 2 ? new Color(255, 213, 79) : new Color(215, 204, 200));
            g2.setStroke(new BasicStroke(2f));
            g2.drawRoundRect(counterX + 2, counterY - (counterLv * 6) + 2, 46, counterH - 4, 12, 12);

            g2.setColor(new Color(33, 33, 33));
            g2.fillRoundRect(counterX + 12, counterY + 20, 26, 20, 4, 4);
            g2.setColor(new Color(100, 221, 23));
            g2.fillRect(counterX + 15, counterY + 23, 20, 14);

            g2.setColor(new Color(255, 213, 79));
            g2.fillRoundRect(counterX + 10, counterY + 52, 30, 22, 4, 4);
            g2.setColor(new Color(60, 60, 60));
            g2.drawString("POS", counterX + 14, counterY + 67);

            if (counterLv >= 1) {
                g2.setColor(new Color(129, 212, 250));
                g2.fillRoundRect(counterX + 12, counterY + 95, 26, 22, 4, 4);
            }

            // 8. Passersby, Staff, Customers & Shoplifter
            for (Passerby pb : passersby) {
                drawChibiCharacter(g2, 84, (int) pb.y, pb.shirt, pb.hat, "", false, false, pb.phase, false);
            }

            List<Staff> staff = game.getStaffList();
            if (staff.isEmpty()) {
                drawChibiCharacter(g2, counterX + 74, h / 2, new Color(46, 125, 50), new Color(255, 255, 255), "You", false, false, 0, false);
            } else {
                for (int i = 0; i < staff.size(); i++) {
                    drawChibiCharacter(g2, counterX + 74, (h / 2 - 44) + i * 48,
                            new Color(25, 118, 210), new Color(255, 213, 79), staff.get(i).getName(), false, false, i * 3, false);
                }
            }

            for (AnimatedCustomer c : activeCustomers) {
                drawChibiCustomer(g2, c);
            }

            if (activeThief != null) {
                drawChibiCharacter(g2, (int) activeThief.x, (int) activeThief.y,
                        new Color(33, 33, 33), new Color(20, 20, 20), "🦹 THIEF!", false, false, animTick, true);
            }

            // 9. Rain, Day/Night Tint & Warm Lamp Glows
            if (isRainy) {
                g2.setColor(new Color(100, 181, 246, 115));
                for (RainDrop rd : rainDrops) {
                    g2.drawLine((int) rd.x, (int) rd.y, (int) rd.x - 4, (int) rd.y + 10);
                }
            }
            if (period.equals("EVENING")) {
                g2.setColor(new Color(255, 143, 0, 32));
                g2.fillRect(0, 74, w, h - 74);
            } else if (period.equals("NIGHT")) {
                g2.setColor(new Color(15, 22, 54, 68));
                g2.fillRect(0, 74, w, h - 74);
            }
            if (isEveningOrNight && !isPowerCut) {
                for (int lx : lampXs) {
                    drawWarmGlow(g2, lx, 125, 110);
                }
                drawWarmGlow(g2, 72, h / 2 - 82, 75);
                drawWarmGlow(g2, 72, h / 2 + 82, 75);
            }
            if (isPowerCut) {
                int darkness = (comfortLv >= 2) ? 55 : 120;
                g2.setColor(new Color(15, 20, 35, darkness));
                g2.fillRect(0, 74, w, h - 74);
            }

            // 10. Confetti & Floating Texts
            for (ConfettiPiece cp : confetti) {
                g2.setColor(new Color(cp.color.getRed(), cp.color.getGreen(), cp.color.getBlue(),
                        Math.max(0, Math.min(255, (int) (cp.life * 255)))));
                g2.fillRect((int) cp.x, (int) cp.y, 8, 5);
            }
            for (FloatingText ft : floatingTexts) {
                g2.setFont(new Font("SansSerif", Font.BOLD, 15));
                g2.setColor(new Color(ft.color.getRed(), ft.color.getGreen(), ft.color.getBlue(),
                        Math.max(0, Math.min(255, (int) (ft.alpha * 255)))));
                g2.drawString(ft.text, (int) ft.x - 24, (int) ft.y);
            }
        }

        private void drawElectronicsCorner(Graphics2D g2, int x, int y, int level) {
            int boxW = 175;
            int boxH = 96;

            if (level == 0) {
                g2.setColor(new Color(255, 255, 255, 90));
                g2.fillRoundRect(x, y, boxW, boxH, 12, 12);
                g2.setColor(new Color(110, 120, 140));
                g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 0, new float[]{6, 5}, 0));
                g2.drawRoundRect(x, y, boxW, boxH, 12, 12);
                g2.setStroke(new BasicStroke(1.5f));

                g2.setFont(new Font("SansSerif", Font.BOLD, 10));
                g2.setColor(new Color(70, 80, 100));
                g2.drawString("🖨 ELECTRONICS CORNER", x + 16, y + 34);
                g2.setFont(new Font("SansSerif", Font.PLAIN, 10));
                g2.drawString("Empty Space (Not Installed)", x + 22, y + 52);
                g2.setColor(new Color(142, 36, 170));
                g2.setFont(new Font("SansSerif", Font.BOLD, 10));
                g2.drawString("Click to Install (Tk 1,500)", x + 22, y + 70);
                return;
            }

            g2.setColor(new Color(0, 0, 0, 40));
            g2.fillRoundRect(x + 4, y + 5, boxW, boxH, 12, 12);
            g2.setColor(new Color(55, 71, 79));
            g2.fillRoundRect(x, y, boxW, boxH, 12, 12);
            g2.setColor(new Color(0, 229, 255));
            g2.setStroke(new BasicStroke(1.8f));
            g2.drawRoundRect(x, y, boxW, boxH, 12, 12);

            g2.setColor(new Color(0, 150, 136));
            g2.fillRoundRect(x + 6, y + 5, boxW - 12, 15, 6, 6);
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("SansSerif", Font.BOLD, 9));
            g2.drawString("PRINT & TECH ZONE (Lv." + level + ")", x + 14, y + 16);

            boolean inUse = false;
            for (AnimatedCustomer c : activeCustomers) {
                if (c.isElectronicsVisitor && c.state == 1) {
                    inUse = true;
                    break;
                }
            }

            g2.setColor(new Color(236, 239, 241));
            g2.fillRoundRect(x + 12, y + 26, 46, 56, 6, 6);
            g2.setColor(new Color(144, 164, 174));
            g2.drawRoundRect(x + 12, y + 26, 46, 56, 6, 6);
            g2.setColor(new Color(38, 50, 56));
            g2.fillRect(x + 16, y + 30, 38, 14);
            if (inUse && !isPowerCut) {
                int scanX = x + 18 + (animTick * 3) % 32;
                g2.setColor(new Color(118, 255, 3));
                g2.fillRect(scanX, y + 31, 3, 12);
            }
            g2.setColor(Color.WHITE);
            g2.fillRect(x + 56, y + 48, 10, 14);

            if (level >= 2) {
                g2.setColor(new Color(255, 248, 225));
                g2.fillRoundRect(x + 70, y + 30, 42, 46, 6, 6);
                g2.setColor(new Color(255, 112, 67));
                g2.fillRect(x + 74, y + 34, 34, 8);
                g2.setColor(Color.WHITE);
                g2.fillRect(x + 78, y + 66, 24, 14);
                g2.setColor(new Color(66, 165, 245));
                g2.fillRect(x + 81, y + 69, 18, 4);
                g2.setColor(new Color(239, 83, 80));
                g2.fillRect(x + 81, y + 74, 12, 3);
            }

            if (level >= 3) {
                g2.setColor(new Color(25, 25, 30));
                g2.fillRoundRect(x + 120, y + 26, 42, 26, 4, 4);
                g2.setColor(new Color(64, 196, 255));
                g2.fillRect(x + 123, y + 29, 36, 18);
                g2.setColor(new Color(171, 71, 188));
                g2.fillRoundRect(x + 120, y + 58, 42, 22, 5, 5);
                g2.setColor(Color.WHITE);
                g2.setFont(new Font("SansSerif", Font.BOLD, 8));
                g2.drawString("BIND/LAM", x + 123, y + 72);
            }
        }

        private void drawWarmGlow(Graphics2D g2, int cx, int cy, int radius) {
            RadialGradientPaint glow = new RadialGradientPaint(
                    new Point2D.Float(cx, cy), radius,
                    new float[]{0f, 1f},
                    new Color[]{new Color(255, 238, 140, 58), new Color(255, 238, 140, 0)}
            );
            g2.setPaint(glow);
            g2.fillOval(cx - radius, cy - radius, radius * 2, radius * 2);
        }

        private void drawStreetCar(Graphics2D g2, StreetCar sc, boolean headlightsOn) {
            int cx = 14;
            int cy = (int) sc.y;
            g2.setColor(new Color(0, 0, 0, 70));
            g2.fillRoundRect(cx + 3, cy + 3, 32, 54, 10, 10);
            g2.setColor(sc.color);
            g2.fillRoundRect(cx, cy, 32, 54, 10, 10);
            g2.setColor(new Color(200, 235, 255));
            g2.fillRoundRect(cx + 4, cy + 10, 24, 12, 4, 4);
            g2.fillRoundRect(cx + 4, cy + 32, 24, 10, 4, 4);
            if (headlightsOn) {
                g2.setColor(new Color(255, 249, 196, 170));
                int beamY = (sc.vy > 0) ? cy + 54 : cy - 22;
                g2.fillOval(cx + 2, beamY, 10, 22);
                g2.fillOval(cx + 20, beamY, 10, 22);
            }
        }

        private void drawTree(Graphics2D g2, int x, int y) {
            g2.setColor(new Color(0, 0, 0, 40));
            g2.fillOval(x - 16, y - 12, 34, 34);
            g2.setColor(new Color(56, 142, 60));
            g2.fillOval(x - 16, y - 16, 32, 32);
            g2.setColor(new Color(102, 187, 106));
            g2.fillOval(x - 11, y - 12, 20, 20);
        }

        private void drawStreetLamp(Graphics2D g2, int x, int y, boolean lit) {
            g2.setColor(new Color(55, 71, 79));
            g2.fillOval(x - 4, y - 4, 8, 8);
            g2.setColor(lit ? new Color(255, 238, 88) : new Color(224, 224, 224));
            g2.fillOval(x - 6, y - 6, 12, 12);
        }

        private void drawWallWindow(Graphics2D g2, int x, int y, int w, int h, String period) {
            Color sky;
            if (isRainy) sky = new Color(84, 110, 122);
            else if (period.equals("EVENING")) sky = new Color(255, 138, 101);
            else if (period.equals("NIGHT")) sky = new Color(26, 35, 126);
            else sky = new Color(129, 212, 250);

            g2.setColor(sky);
            g2.fillRoundRect(x, y, w, h, 6, 6);
            if (!isRainy && !period.equals("NIGHT")) {
                g2.setColor(new Color(255, 255, 255, 180));
                g2.fillOval(x + 12, y + 8, 22, 10);
                g2.fillOval(x + 55, y + 14, 26, 10);
            } else if (period.equals("NIGHT") && !isRainy) {
                g2.setColor(new Color(255, 245, 157));
                g2.fillOval(x + w - 22, y + 6, 10, 10);
            }
            g2.setColor(new Color(235, 240, 245));
            g2.setStroke(new BasicStroke(2f));
            g2.drawRoundRect(x, y, w, h, 6, 6);
            g2.drawLine(x + w / 2, y, x + w / 2, y + h);
        }

        private void drawWallPoster(Graphics2D g2, int x, int y) {
            g2.setColor(new Color(255, 248, 225));
            g2.fillRect(x, y, 36, 42);
            g2.setColor(new Color(141, 110, 99));
            g2.drawRect(x, y, 36, 42);
            g2.setColor(new Color(239, 83, 80));
            g2.fillOval(x + 10, y + 8, 16, 16);
            g2.setColor(new Color(66, 165, 245));
            g2.fillRect(x + 8, y + 28, 20, 6);
        }

        private void drawWallClock(Graphics2D g2, int cx, int cy) {
            g2.setColor(Color.WHITE);
            g2.fillOval(cx - 16, cy - 16, 32, 32);
            g2.setColor(new Color(45, 56, 82));
            g2.setStroke(new BasicStroke(2f));
            g2.drawOval(cx - 16, cy - 16, 32, 32);
            double angle = (clockMinutes / 60.0) * Math.PI / 6.0;
            g2.drawLine(cx, cy, cx + (int) (Math.sin(angle) * 10), cy - (int) (Math.cos(angle) * 10));
            g2.drawLine(cx, cy, cx + 8, cy);
        }

        private void drawPlant(Graphics2D g2, int x, int y) {
            g2.setColor(new Color(0, 0, 0, 35));
            g2.fillOval(x - 12, y + 8, 24, 10);
            g2.setColor(new Color(183, 110, 52));
            g2.fillRoundRect(x - 10, y, 20, 16, 4, 4);
            g2.setColor(new Color(46, 125, 50));
            g2.fillOval(x - 15, y - 14, 16, 16);
            g2.fillOval(x - 1, y - 14, 16, 16);
            g2.setColor(new Color(102, 187, 106));
            g2.fillOval(x - 8, y - 21, 16, 16);
        }

        private void draw3DDisplayRack(Graphics2D g2, int x, int y, String label, Color accent, int level, int style) {
            int shelfW = 156 + level * 8;
            int shelfH = 62 + level * 3;

            g2.setColor(new Color(0, 0, 0, 42));
            g2.fillRoundRect(x + 5, y + 6, shelfW, shelfH, 12, 12);

            g2.setColor(level >= 2 ? new Color(78, 52, 46) : new Color(121, 85, 72));
            g2.fillRoundRect(x, y, shelfW, shelfH, 12, 12);
            g2.setColor(level >= 1 ? new Color(255, 213, 79) : new Color(161, 136, 127));
            g2.setStroke(new BasicStroke(1.8f));
            g2.drawRoundRect(x, y, shelfW, shelfH, 12, 12);

            g2.setColor(accent);
            g2.fillRoundRect(x + 6, y + 5, shelfW - 12, 13, 6, 6);
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("SansSerif", Font.BOLD, 9));
            g2.drawString(label, x + 12, y + 15);

            g2.setColor(new Color(62, 39, 35));
            g2.fillRect(x + 8, y + 21, shelfW - 16, shelfH - 27);

            int cols = 5 + level * 2;
            Color[] itemColors = {
                new Color(255, 238, 88), new Color(79, 195, 247),
                new Color(255, 138, 101), new Color(129, 199, 132),
                new Color(206, 147, 216)
            };
            for (int i = 0; i < cols; i++) {
                int ix = x + 13 + (i * ((shelfW - 26) / cols));
                g2.setColor(itemColors[(i + style) % itemColors.length]);
                if (style == 0) {
                    g2.fillRect(ix, y + 32, 10, 14);
                    g2.setColor(Color.WHITE);
                    g2.drawLine(ix + 3, y + 32, ix + 2, y + 25);
                    g2.drawLine(ix + 7, y + 32, ix + 8, y + 25);
                } else if (style == 1) {
                    g2.fillRoundRect(ix, y + 27, 13, 18, 3, 3);
                    g2.setColor(Color.WHITE);
                    g2.fillRect(ix + 3, y + 30, 7, 4);
                } else {
                    g2.fillRoundRect(ix, y + 26, 14, 19, 5, 5);
                    g2.setColor(new Color(255, 255, 255, 160));
                    g2.drawArc(ix + 3, y + 23, 8, 6, 0, 180);
                }
            }
        }

        private void drawChibiCharacter(Graphics2D g2, int x, int y, Color shirt, Color hat,
                                        String tag, boolean loyal, boolean hasBag, int walkPhase, boolean isThief) {
            int bob = (int) (Math.sin((animTick + walkPhase) * 0.35) * 3);
            int drawY = y + bob;

            g2.setColor(new Color(0, 0, 0, 48));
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

            if (hasBag) {
                g2.setColor(new Color(255, 112, 67));
                g2.fillRect(x - 20, drawY + 1, 9, 11);
                g2.setColor(new Color(255, 213, 79));
                g2.drawArc(x - 19, drawY - 3, 7, 6, 0, 180);
            }

            g2.setColor(new Color(255, 224, 189));
            g2.fillOval(x - 15, drawY - 28, 30, 27);
            g2.setColor(new Color(35, 30, 45));
            g2.drawOval(x - 15, drawY - 28, 30, 27);

            g2.setColor(hat);
            g2.fillArc(x - 16, drawY - 30, 32, 17, 0, 180);
            g2.setColor(new Color(35, 30, 45));
            g2.drawArc(x - 16, drawY - 30, 32, 17, 0, 180);

            if (isThief) {
                g2.setColor(new Color(25, 25, 25));
                g2.fillRect(x - 13, drawY - 19, 26, 7);
            }

            g2.setColor(isThief ? Color.WHITE : new Color(25, 25, 35));
            g2.fillOval(x - 8, drawY - 17, 5, 6);
            g2.fillOval(x + 3, drawY - 17, 5, 6);
            if (!isThief) {
                g2.setColor(Color.WHITE);
                g2.fillOval(x - 7, drawY - 16, 2, 2);
                g2.fillOval(x + 4, drawY - 16, 2, 2);
                g2.setColor(new Color(255, 138, 128, 180));
                g2.fillOval(x - 12, drawY - 11, 5, 3);
                g2.fillOval(x + 7, drawY - 11, 5, 3);
            }

            if (tag != null && !tag.isEmpty()) {
                g2.setColor(isThief ? new Color(211, 47, 47) : new Color(30, 35, 50));
                g2.setFont(new Font("SansSerif", Font.BOLD, 10));
                g2.drawString(tag, x - g2.getFontMetrics().stringWidth(tag) / 2, y + 26);
            }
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
            drawChibiCharacter(g2, (int) c.x, (int) c.y, shirt, hat, c.name, c.loyal, c.hasShoppingBag, c.phase, false);

            if (c.state == 1) {
                String label = c.isElectronicsVisitor ? "Printing..." : (c.chosenItem != null ? c.chosenItem.getItemName() : "");
                if (!label.isEmpty()) {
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
    }

    // =====================================================================
    //  ANIMATED ENTITIES
    // =====================================================================
    private class AnimatedCustomer {
        final String name;
        final String type;
        final boolean loyal;
        final double maxTolerance;
        final int phase;
        final boolean isElectronicsVisitor;

        double x = 114;
        double y;
        double targetX, targetY;
        int state = 0;
        int waitTimer = 0;
        int serviceTimer = 18;
        int queueIndex = 0;

        Item chosenItem;
        int desiredQty = 1;
        boolean willBuy = false;
        boolean hasShoppingBag = false;

        boolean justArrivedAtShelf = false;
        boolean justReachedCounter = false;
        boolean done = false;

        AnimatedCustomer(Random rnd, String presetName, String presetType) {
            this.name = (presetName != null) ? presetName
                    : GameConfig.CUSTOMER_NAMES.get(rnd.nextInt(GameConfig.CUSTOMER_NAMES.size()));
            if (presetType != null) {
                this.type = presetType;
                this.maxTolerance = presetType.equals("Student") ? 1.25 : (presetType.equals("Office") ? 1.40 : 1.50);
            } else {
                int r = rnd.nextInt(100);
                if (r < 40) { this.type = "Student"; this.maxTolerance = 1.25; }
                else if (r < 72) { this.type = "Office"; this.maxTolerance = 1.40; }
                else { this.type = "Artist"; this.maxTolerance = 1.50; }
            }
            this.loyal = game.getLoyalty().isActive() && rnd.nextDouble() < 0.30;
            this.phase = rnd.nextInt(20);

            int h = Math.max(420, canvas.getHeight());
            int w = Math.max(800, canvas.getWidth());
            this.y = h / 2.0 + rnd.nextInt(30) - 15;

            int eLv = getElectronicsLevel();
            if (eLv > 0 && rnd.nextInt(100) < (22 + eLv * 8)) {
                this.isElectronicsVisitor = true;
                this.targetX = 165 + rnd.nextInt(125);
                this.targetY = h - 185;
            } else {
                this.isElectronicsVisitor = false;
                int shelfChoice = rnd.nextInt(4);
                this.targetX = (w / 2.0 - 30) + (shelfChoice % 2) * 185 + rnd.nextInt(36) - 18;
                this.targetY = (shelfChoice < 2) ? 190 : (h - 185);
            }
        }

        void update() {
            int w = Math.max(800, canvas.getWidth());
            int h = Math.max(420, canvas.getHeight());
            double speed = 4.4;

            if (state == 0) {
                if (moveTowards(targetX, targetY, speed)) {
                    state = 1;
                    waitTimer = isElectronicsVisitor ? Math.max(14, 34 - getElectronicsLevel() * 6) : 22;
                    justArrivedAtShelf = true;
                }
            } else if (state == 1) {
                waitTimer--;
                if (waitTimer <= 0) {
                    if (willBuy) {
                        state = 2;
                        serviceTimer = 14;
                    } else {
                        state = 3;
                        targetX = 104;
                        targetY = h / 2.0;
                    }
                }
            } else if (state == 2) {
                double qx = (w - 176) - (queueIndex * 32);
                double qy = (h / 2.0) + ((queueIndex % 2 == 0) ? -6 : 6);
                if (moveTowards(qx, qy, speed) && queueIndex == 0) {
                    serviceTimer--;
                    if (serviceTimer <= 0) {
                        justReachedCounter = true;
                        state = 3;
                        targetX = 104;
                        targetY = h / 2.0;
                    }
                }
            } else if (state == 3) {
                if (moveTowards(targetX, targetY, speed + 0.7)) {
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

    private static class StreetCar {
        double y;
        final double vy;
        final Color color;

        StreetCar(Random rnd, double startY, double vy) {
            this.y = startY;
            this.vy = vy;
            Color[] colors = {
                new Color(229, 57, 53), new Color(30, 136, 229),
                new Color(255, 179, 0), new Color(67, 160, 71),
                new Color(236, 239, 241)
            };
            this.color = colors[rnd.nextInt(colors.length)];
        }
    }

    private static class Passerby {
        final String name;
        final String type;
        final Color shirt;
        final Color hat;
        final int phase;
        final boolean wantsToEnter;
        double y;
        final double vy;

        Passerby(Random rnd, double startY, double vy, boolean wantsToEnter) {
            this.name = GameConfig.CUSTOMER_NAMES.get(rnd.nextInt(GameConfig.CUSTOMER_NAMES.size()));
            int r = rnd.nextInt(3);
            if (r == 0) {
                this.type = "Student";
                this.shirt = new Color(30, 136, 229);
                this.hat = new Color(255, 213, 79);
            } else if (r == 1) {
                this.type = "Office";
                this.shirt = new Color(67, 160, 71);
                this.hat = new Color(69, 90, 100);
            } else {
                this.type = "Artist";
                this.shirt = new Color(156, 39, 176);
                this.hat = new Color(255, 112, 67);
            }
            this.phase = rnd.nextInt(20);
            this.y = startY;
            this.vy = vy;
            this.wantsToEnter = wantsToEnter;
        }
    }

    private class Shoplifter {
        double x = 114;
        double y;
        double targetX, targetY;
        int phase = 0;
        int stealTimer = 25;
        boolean reachedShelf = false;
        boolean escaped = false;

        Shoplifter(Random rnd) {
            int w = Math.max(800, canvas.getWidth());
            int h = Math.max(420, canvas.getHeight());
            this.y = h / 2.0;
            int shelf = rnd.nextInt(4);
            this.targetX = (w / 2.0 - 30) + (shelf % 2) * 185;
            this.targetY = (shelf < 2) ? 185 : (h - 180);
        }

        void update() {
            int h = Math.max(420, canvas.getHeight());
            double speed = 3.2;
            if (phase == 0) {
                if (moveTowards(targetX, targetY, speed)) {
                    phase = 1;
                    reachedShelf = true;
                }
            } else if (phase == 1) {
                stealTimer--;
                if (stealTimer <= 0) {
                    phase = 2;
                    targetX = 104;
                    targetY = h / 2.0;
                }
            } else if (phase == 2) {
                if (moveTowards(targetX, targetY, speed + 1.0)) {
                    escaped = true;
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

    private static class ConfettiPiece {
        double x, y, vx, vy;
        float life = 1.0f;
        final Color color;

        ConfettiPiece(double x, double y, double vx, double vy, Color color) {
            this.x = x; this.y = y; this.vx = vx; this.vy = vy; this.color = color;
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