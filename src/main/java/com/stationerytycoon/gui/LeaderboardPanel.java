package com.stationerytycoon.gui;

import com.stationerytycoon.game.FileManager;
import com.stationerytycoon.game.ScoreEntry;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.IOException;
import java.util.ArrayList;

/** Screen 6: Leaderboard (top scores read from leaderboard.txt with Scanner). */
public class LeaderboardPanel extends JPanel {

    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Rank", "Player", "Shop", "Difficulty", "Result", "Days", "Money (Tk)", "Score"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    public LeaderboardPanel(MainFrame frame) {
        setLayout(new BorderLayout());
        JPanel page = Ui.page();
        page.add(Ui.title("Leaderboard - Top 10"), BorderLayout.NORTH);
        JTable table = new JTable(model);
        table.setRowHeight(24);
        table.setFont(Ui.NORMAL);
        page.add(new JScrollPane(table), BorderLayout.CENTER);
        page.add(Ui.button("Back to Menu", e -> frame.show(MainFrame.MENU)), BorderLayout.SOUTH);
        add(page);
    }

    public void reload() {
        model.setRowCount(0);
        try {
            ArrayList<ScoreEntry> scores = FileManager.loadLeaderboard();
            for (int i = 0; i < scores.size() && i < 10; i++) {
                ScoreEntry s = scores.get(i);
                model.addRow(new Object[]{i + 1, s.getPlayerName(), s.getBusinessName(), s.getDifficulty(),
                        s.isWon() ? "WIN" : "LOSE", s.getDaysPlayed(), s.getMoney(), s.getScore()});
            }
        } catch (IOException e) {
            Ui.error(this, "Could not read the leaderboard file: " + e.getMessage());
        }
    }
}