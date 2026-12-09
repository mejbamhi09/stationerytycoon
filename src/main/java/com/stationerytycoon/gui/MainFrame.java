package com.stationerytycoon.gui;

import com.stationerytycoon.exceptions.CorruptSaveException;
import com.stationerytycoon.game.Difficulty;
import com.stationerytycoon.game.FileManager;
import com.stationerytycoon.game.GameManager;
import com.stationerytycoon.model.DayReport;

import javax.swing.*;
import java.awt.*;
import java.io.IOException;

/** One JFrame with a CardLayout: Menu -> Setup -> Spotlight Loading -> All-in-One Live Shop! */
public class MainFrame extends JFrame {

    public static final String MENU = "MENU";
    public static final String SETUP = "SETUP";
    public static final String LOADING = "LOADING";
    public static final String DASHBOARD = "DASHBOARD";
    public static final String SHOP_LIVE = "SHOP_LIVE";
    public static final String REPORT = "REPORT";
    public static final String GAMEOVER = "GAMEOVER";
    public static final String LEADERBOARD = "LEADERBOARD";
    public static final String HOWTO = "HOWTO";

    private final CardLayout cards = new CardLayout();
    private final JPanel root = new JPanel(cards);

    private GameManager game;

    private final LoadingPanel loading;
    private final DashboardPanel dashboard;
    private final ShopLivePanel shopLive;
    private final ReportPanel report;
    private final GameOverPanel gameOver;
    private final LeaderboardPanel leaderboard;

    public MainFrame() {
        super("Stationery Tycoon");
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setSize(1140, 730);
        setMinimumSize(new Dimension(960, 640));
        setLocationRelativeTo(null);

        loading = new LoadingPanel(this);
        dashboard = new DashboardPanel(this);
        shopLive = new ShopLivePanel(this);
        report = new ReportPanel(this);
        gameOver = new GameOverPanel(this);
        leaderboard = new LeaderboardPanel(this);

        root.add(new MenuPanel(this), MENU);
        root.add(new SetupPanel(this), SETUP);
        root.add(loading, LOADING);
        root.add(dashboard, DASHBOARD);
        root.add(shopLive, SHOP_LIVE);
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
        loading.startLoading(business);
        show(LOADING);
    }

    public void loadSavedGame() {
        try {
            game = FileManager.loadGame();
            loading.startLoading(game.getBusinessName());
            show(LOADING);
        } catch (CorruptSaveException e) {
            Ui.error(this, "The save file cannot be used.\n" + e.getMessage());
        } catch (IOException e) {
            Ui.error(this, e.getMessage());
        }
    }

    /** Called automatically when LoadingPanel finishes 100%. */
    public void enterLiveGameAfterLoading() {
        shopLive.startLiveSession(game);
        show(SHOP_LIVE);
    }

    /** Called when player clicks "Close Day" inside ShopLivePanel. */
    public void showReportAfterLive(DayReport r) {
        report.showReport(r, game);
        if (!game.isGameOver()) {
            try {
                FileManager.saveGame(game);
            } catch (IOException ignored) {
            }
        }
        show(REPORT);
    }

    /** After viewing Day Report, jump straight back into the live shop for the next day! */
    public void afterReport() {
        if (game.isGameOver()) {
            gameOver.showResult(game);
            show(GAMEOVER);
        } else {
            shopLive.startLiveSession(game);
            show(SHOP_LIVE);
        }
    }

    public void exitGame() {
        if (Ui.confirm(this, "Exit the game?\n(Unsaved progress of the current day will be lost.)")) {
            dispose();
            System.exit(0);
        }
    }
}