package com.stationerytycoon.gui;

import com.stationerytycoon.exceptions.CorruptSaveException;
import com.stationerytycoon.exceptions.InvalidOrderException;
import com.stationerytycoon.game.Difficulty;
import com.stationerytycoon.game.FileManager;
import com.stationerytycoon.game.GameManager;
import com.stationerytycoon.model.DayReport;

import javax.swing.*;
import java.awt.*;
import java.io.IOException;

/** One JFrame with a CardLayout: only one screen is visible at a time. */
public class MainFrame extends JFrame {

    public static final String MENU = "MENU";
    public static final String SETUP = "SETUP";
    public static final String DASHBOARD = "DASHBOARD";
    public static final String REPORT = "REPORT";
    public static final String GAMEOVER = "GAMEOVER";
    public static final String LEADERBOARD = "LEADERBOARD";
    public static final String HOWTO = "HOWTO";

    private final CardLayout cards = new CardLayout();
    private final JPanel root = new JPanel(cards);

    private GameManager game;

    private final DashboardPanel dashboard;
    private final ReportPanel report;
    private final GameOverPanel gameOver;
    private final LeaderboardPanel leaderboard;

    public MainFrame() {
        super("Stationery Tycoon");
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setSize(1100, 700);
        setMinimumSize(new Dimension(950, 620));
        setLocationRelativeTo(null);

        dashboard = new DashboardPanel(this);
        report = new ReportPanel(this);
        gameOver = new GameOverPanel(this);
        leaderboard = new LeaderboardPanel(this);

        root.add(new MenuPanel(this), MENU);
        root.add(new SetupPanel(this), SETUP);
        root.add(dashboard, DASHBOARD);
        root.add(report, REPORT);
        root.add(gameOver, GAMEOVER);
        root.add(leaderboard, LEADERBOARD);
        root.add(new HowToPanel(this), HOWTO);
        setContentPane(root);

        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                exitGame();
            }
        });
        show(MENU);
    }

    public GameManager getGame() {
        return game;
    }

    public void show(String name) {
        if (name.equals(DASHBOARD)) {
            dashboard.refresh();
        } else if (name.equals(LEADERBOARD)) {
            leaderboard.reload();
        }
        cards.show(root, name);
    }

    public void startNewGame(String player, String business, Difficulty difficulty) {
        game = new GameManager(player, business, difficulty);
        show(DASHBOARD);
        Ui.info(this, "Welcome, " + player + "!\nReach Tk " + (int) game.getGoal() + " within "
                + game.getTotalDays() + " days.\nStart your first morning: check prices and stock, then press OPEN SHOP.");
    }

    public void loadSavedGame() {
        try {
            game = FileManager.loadGame();
            show(DASHBOARD);
        } catch (CorruptSaveException e) {
            Ui.error(this, "The save file cannot be used.\n" + e.getMessage());
        } catch (IOException e) {
            Ui.error(this, e.getMessage());
        }
    }

    /** Called by the dashboard: open the shop and play the whole day. */
    public void openShop() {
        try {
            DayReport r = game.runDay();
            report.showReport(r, game);
            if (!game.isGameOver()) {
                try {
                    FileManager.saveGame(game);        // auto-save every night
                } catch (IOException ignored) {
                    // the player can still save by hand
                }
            }
            show(REPORT);
        } catch (InvalidOrderException e) {
            Ui.error(this, e.getMessage());
        }
    }

    public void afterReport() {
        if (game.isGameOver()) {
            gameOver.showResult(game);
            show(GAMEOVER);
        } else {
            show(DASHBOARD);
        }
    }

    public void exitGame() {
        if (Ui.confirm(this, "Exit the game?\n(Unsaved progress of the current day will be lost.)")) {
            dispose();
            System.exit(0);
        }
    }
}