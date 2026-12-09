package com.stationerytycoon.gui;

import com.stationerytycoon.game.Difficulty;

import javax.swing.*;
import java.awt.*;

/** Screen 2: New Game Setup. */
public class SetupPanel extends JPanel {

    private final JTextField playerField = new JTextField(20);
    private final JTextField businessField = new JTextField(20);
    private final JComboBox<Difficulty> difficultyBox = new JComboBox<>(Difficulty.values());

    public SetupPanel(MainFrame frame) {
        setLayout(new GridBagLayout());
        setBackground(Ui.BG);

        JPanel form = new JPanel(new GridLayout(0, 2, 10, 14));
        form.setOpaque(false);
        form.add(Ui.heading("Your name:"));
        form.add(playerField);
        form.add(Ui.heading("Shop name:"));
        form.add(businessField);
        form.add(Ui.heading("Difficulty:"));
        difficultyBox.setSelectedItem(Difficulty.NORMAL);
        form.add(difficultyBox);

        businessField.setText("My Stationery Shop");

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 0));
        buttons.setOpaque(false);
        buttons.add(Ui.button("Back", e -> frame.show(MainFrame.MENU)));
        buttons.add(Ui.bigButton("Start Game", Ui.ACCENT, e -> start(frame)));

        JPanel box = new JPanel(new BorderLayout(0, 20));
        box.setOpaque(false);
        box.add(Ui.title("New Game"), BorderLayout.NORTH);
        box.add(form, BorderLayout.CENTER);
        box.add(buttons, BorderLayout.SOUTH);
        add(box);
    }

    private void start(MainFrame frame) {
        String player = Ui.cleanName(playerField.getText());
        String business = Ui.cleanName(businessField.getText());
        if (player == null) {
            Ui.error(this, "Please type your name (1 to 25 letters or numbers).");
            return;
        }
        if (business == null) {
            Ui.error(this, "Please type a shop name (1 to 25 letters or numbers).");
            return;
        }
        frame.startNewGame(player, business, (Difficulty) difficultyBox.getSelectedItem());
    }
}