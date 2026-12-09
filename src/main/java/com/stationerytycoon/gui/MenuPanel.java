package com.stationerytycoon.gui;

import javax.swing.*;
import java.awt.*;

/** Screen 1: Main Menu (Modern Tycoon Card Design). */
public class MenuPanel extends JPanel {

    public MenuPanel(MainFrame frame) {
        setLayout(new GridBagLayout());
        setBackground(new Color(28, 38, 68));

        // Center Elevated Card
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(255, 213, 79), 3),
                BorderFactory.createEmptyBorder(32, 48, 32, 48)
        ));

        JLabel badge = new JLabel("  ★ BUSINESS SIMULATION GAME ★  ");
        badge.setFont(new Font("SansSerif", Font.BOLD, 12));
        badge.setForeground(new Color(33, 47, 90));
        badge.setBackground(new Color(255, 213, 79));
        badge.setOpaque(true);
        badge.setAlignmentX(Component.CENTER_ALIGNMENT);
        badge.setBorder(BorderFactory.createEmptyBorder(5, 12, 5, 12));

        JLabel logo = new JLabel("STATIONERY TYCOON");
        logo.setFont(new Font("SansSerif", Font.BOLD, 34));
        logo.setForeground(new Color(33, 47, 90));
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel sub = new JLabel("Build your book & stationery empire in Dhaka");
        sub.setFont(new Font("SansSerif", Font.PLAIN, 15));
        sub.setForeground(new Color(100, 110, 130));
        sub.setAlignmentX(Component.CENTER_ALIGNMENT);

        card.add(badge);
        card.add(Box.createVerticalStrut(12));
        card.add(logo);
        card.add(Box.createVerticalStrut(6));
        card.add(sub);
        card.add(Box.createVerticalStrut(26));

        JButton newBtn = menuBtn("▶  New Game", new Color(46, 125, 50), e -> frame.show(MainFrame.SETUP));
        JButton loadBtn = menuBtn("📂  Load Saved Game", new Color(33, 47, 90), e -> frame.loadSavedGame());
        JButton lbBtn = menuBtn("🏆  Leaderboard", new Color(45, 65, 115), e -> frame.show(MainFrame.LEADERBOARD));
        JButton howBtn = menuBtn("📘  How to Play", new Color(60, 80, 130), e -> frame.show(MainFrame.HOWTO));
        JButton exitBtn = menuBtn("✖  Exit", new Color(180, 50, 50), e -> frame.exitGame());

        card.add(newBtn);
        card.add(Box.createVerticalStrut(10));
        card.add(loadBtn);
        card.add(Box.createVerticalStrut(10));
        card.add(lbBtn);
        card.add(Box.createVerticalStrut(10));
        card.add(howBtn);
        card.add(Box.createVerticalStrut(16));
        card.add(exitBtn);

        add(card);
    }

    private JButton menuBtn(String text, Color bg, java.awt.event.ActionListener action) {
        JButton b = Ui.bigButton(text, bg, action);
        b.setMaximumSize(new Dimension(280, 44));
        b.setPreferredSize(new Dimension(280, 44));
        b.setAlignmentX(Component.CENTER_ALIGNMENT);
        return b;
    }
}