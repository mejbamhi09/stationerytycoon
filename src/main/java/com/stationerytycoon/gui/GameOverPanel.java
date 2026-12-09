package com.stationerytycoon.gui;

import com.stationerytycoon.game.FileManager;
import com.stationerytycoon.game.GameManager;
import com.stationerytycoon.game.ScoreEntry;

import javax.swing.*;
import java.awt.*;
import java.io.IOException;

/** Screen 5: Game Over (WIN or LOSE). The score is saved to the leaderboard file here. */
public class GameOverPanel extends JPanel {

    private final JLabel resultLabel = new JLabel("", SwingConstants.CENTER);
    private final JTextArea summary = Ui.textArea(true);

    public GameOverPanel(MainFrame frame) {
        setLayout(new BorderLayout());
        JPanel page = Ui.page();
        resultLabel.setFont(new Font("SansSerif", Font.BOLD, 42));
        page.add(resultLabel, BorderLayout.NORTH);
        page.add(new JScrollPane(summary), BorderLayout.CENTER);

        JPanel south = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 0));
        south.setOpaque(false);
        south.add(Ui.bigButton("Leaderboard", Ui.DARK, e -> frame.show(MainFrame.LEADERBOARD)));
        south.add(Ui.bigButton("Main Menu", Ui.ACCENT, e -> frame.show(MainFrame.MENU)));
        page.add(south, BorderLayout.SOUTH);
        add(page);
    }

    public void showResult(GameManager g) {
        boolean win = g.isWon();
        resultLabel.setText(win ? "YOU WIN!" : "YOU LOSE");
        resultLabel.setForeground(win ? Ui.ACCENT : new Color(180, 40, 40));

        int score = g.calculateScore();
        StringBuilder sb = new StringBuilder();
        sb.append(g.getEndReason()).append("\n\n");
        sb.append("Player        : ").append(g.getPlayerName()).append("\n");
        sb.append("Shop          : ").append(g.getBusinessName()).append("\n");
        sb.append("Difficulty    : ").append(g.getDifficulty()).append("\n");
        sb.append("Days played   : ").append(g.getCurrentDay() - 1).append(" of ").append(g.getTotalDays()).append("\n");
        sb.append(String.format("Final money   : Tk %.2f%n", g.getMoney()));
        sb.append(String.format("Money goal    : Tk %.2f%n", g.getGoal()));
        sb.append(String.format("Total revenue : Tk %.2f%n", g.getTotalRevenue()));
        sb.append(String.format("Total profit  : Tk %.2f%n", g.getTotalProfit()));
        sb.append("Reputation    : ").append(Math.round(g.getReputation())).append("/100\n");
        sb.append("SCORE         : ").append(score).append("\n\n");

        try {
            FileManager.saveScore(ScoreEntry.fromGame(g));
            sb.append("Your score was saved to the leaderboard.");
        } catch (IOException e) {
            sb.append("Could not save your score: ").append(e.getMessage());
        }
        summary.setText(sb.toString());
        summary.setCaretPosition(0);
    }
}