package com.stationerytycoon.gui;

import javax.swing.*;
import java.awt.*;

/** Screen 1: Main Menu. */
public class MenuPanel extends JPanel {

    public MenuPanel(MainFrame frame) {
        setLayout(new GridBagLayout());
        setBackground(Ui.BG);

        JPanel box = new JPanel(new GridLayout(0, 1, 0, 12));
        box.setOpaque(false);
        JLabel logo = Ui.title("STATIONERY TYCOON");
        JLabel sub = new JLabel("Run your own book & stationery shop in Dhaka", SwingConstants.CENTER);
        sub.setFont(Ui.NORMAL);
        box.add(logo);
        box.add(sub);
        box.add(Ui.bigButton("New Game", Ui.ACCENT, e -> frame.show(MainFrame.SETUP)));
        box.add(Ui.bigButton("Load Game", Ui.DARK, e -> frame.loadSavedGame()));
        box.add(Ui.bigButton("Leaderboard", Ui.DARK, e -> frame.show(MainFrame.LEADERBOARD)));
        box.add(Ui.bigButton("How to Play", Ui.DARK, e -> frame.show(MainFrame.HOWTO)));
        box.add(Ui.bigButton("Exit", new Color(160, 50, 50), e -> frame.exitGame()));
        add(box);
    }
}