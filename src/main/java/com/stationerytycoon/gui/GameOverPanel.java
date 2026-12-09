package com.stationerytycoon.gui;

import com.stationerytycoon.game.FileManager;
import com.stationerytycoon.game.GameManager;
import com.stationerytycoon.game.ScoreEntry;

import javax.swing.*;
import java.awt.*;
import java.io.IOException;

/** Screen 5: Game Over (WIN or LOSE) with Executive Summary Card. */
public class GameOverPanel extends JPanel {

    private final JPanel bannerPanel = new JPanel(new BorderLayout(0, 4));
    private final JLabel resultLabel = new JLabel("", SwingConstants.CENTER);
    private final JLabel reasonLabel = new JLabel("", SwingConstants.CENTER);
    private final JLabel scoreBigLabel = new JLabel("", SwingConstants.CENTER);
    private final JLabel rankBigLabel = new JLabel("", SwingConstants.CENTER);
    private final JTextArea summary = Ui.textArea(true);

    public GameOverPanel(MainFrame frame) {
        setLayout(new BorderLayout());
        JPanel page = Ui.page();

        // Top Victory / Defeat Banner
        bannerPanel.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
        resultLabel.setFont(new Font("SansSerif", Font.BOLD, 38));
        resultLabel.setForeground(Color.WHITE);
        reasonLabel.setFont(new Font("SansSerif", Font.PLAIN, 16));
        reasonLabel.setForeground(new Color(240, 245, 255));
        bannerPanel.add(resultLabel, BorderLayout.CENTER);
        bannerPanel.add(reasonLabel, BorderLayout.SOUTH);
        page.add(bannerPanel, BorderLayout.NORTH);

        // Center Score Highlight + Stats
        JPanel center = new JPanel(new BorderLayout(0, 12));
        center.setOpaque(false);

        JPanel highlightRow = new JPanel(new GridLayout(1, 2, 12, 0));
        highlightRow.setOpaque(false);

        JPanel scoreCard = new JPanel(new BorderLayout());
        scoreCard.setBackground(new Color(254, 247, 224));
        scoreCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(255, 193, 7), 2),
                BorderFactory.createEmptyBorder(10, 14, 10, 14)));
        scoreBigLabel.setFont(new Font("SansSerif", Font.BOLD, 24));
        scoreBigLabel.setForeground(new Color(176, 96, 0));
        scoreCard.add(scoreBigLabel, BorderLayout.CENTER);

        JPanel rankCard = new JPanel(new BorderLayout());
        rankCard.setBackground(new Color(232, 240, 254));
        rankCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(66, 133, 244), 2),
                BorderFactory.createEmptyBorder(10, 14, 10, 14)));
        rankBigLabel.setFont(new Font("SansSerif", Font.BOLD, 20));
        rankBigLabel.setForeground(new Color(25, 103, 210));
        rankCard.add(rankBigLabel, BorderLayout.CENTER);

        highlightRow.add(scoreCard);
        highlightRow.add(rankCard);
        center.add(highlightRow, BorderLayout.NORTH);
        center.add(new JScrollPane(summary), BorderLayout.CENTER);

        page.add(center, BorderLayout.CENTER);

        JPanel south = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 0));
        south.setOpaque(false);
        south.add(Ui.bigButton("🏆  Leaderboard", Ui.DARK, e -> frame.show(MainFrame.LEADERBOARD)));
        south.add(Ui.bigButton("🏠  Main Menu", Ui.ACCENT, e -> frame.show(MainFrame.MENU)));
        page.add(south, BorderLayout.SOUTH);
        add(page);
    }

    public void showResult(GameManager g) {
        boolean win = g.isWon();
        bannerPanel.setBackground(win ? new Color(34, 139, 58) : new Color(175, 42, 42));
        resultLabel.setText(win ? "★ TYCOON VICTORY! ★" : "BUSINESS CLOSED");
        reasonLabel.setText(g.getEndReason());

        int score = g.calculateScore();
        scoreBigLabel.setText("FINAL SCORE: " + score + " pts");
        rankBigLabel.setText("RANK: " + g.getShopRank().toUpperCase());

        StringBuilder sb = new StringBuilder();
        sb.append("Player        : ").append(g.getPlayerName()).append("\n");
        sb.append("Shop          : ").append(g.getBusinessName()).append("\n");
        sb.append("Difficulty    : ").append(g.getDifficulty()).append("\n");
        sb.append("Days played   : ").append(g.getCurrentDay() - 1).append(" of ").append(g.getTotalDays()).append("\n");
        sb.append(String.format("Final cash    : Tk %.2f%n", g.getMoney()));
        sb.append(String.format("Net worth     : Tk %.2f%n", g.getNetWorth()));
        sb.append(String.format("Money goal    : Tk %.2f%n", g.getGoal()));
        sb.append(String.format("Total revenue : Tk %.2f%n", g.getTotalRevenue()));
        sb.append(String.format("Total profit  : Tk %.2f%n", g.getTotalProfit()));
        sb.append("Reputation    : ").append(Math.round(g.getReputation())).append("/100\n\n");

        try {
            FileManager.saveScore(ScoreEntry.fromGame(g));
            sb.append("✔ Your score was saved to the leaderboard.");
        } catch (IOException e) {
            sb.append("Could not save your score: ").append(e.getMessage());
        }
        summary.setText(sb.toString());
        summary.setCaretPosition(0);
        if (win) SoundManager.playFanfare();
    }
}