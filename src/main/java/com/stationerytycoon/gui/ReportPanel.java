package com.stationerytycoon.gui;

import com.stationerytycoon.game.GameManager;
import com.stationerytycoon.model.DayReport;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;

/** Screen 4: Day Report. */
public class ReportPanel extends JPanel {

    private final MainFrame frame;
    private final JTextArea reportArea = Ui.textArea(true);
    private final JTextArea reviewArea = Ui.textArea(false);
    private final JButton continueButton;

    public ReportPanel(MainFrame frame) {
        this.frame = frame;
        setLayout(new BorderLayout());
        JPanel page = Ui.page();
        page.add(Ui.title("Day Report"), BorderLayout.NORTH);

        JPanel center = new JPanel(new GridLayout(1, 2, 12, 0));
        center.setOpaque(false);
        center.add(new JScrollPane(reportArea));

        JPanel right = new JPanel(new BorderLayout(0, 6));
        right.setOpaque(false);
        right.add(Ui.heading("Customer Reviews Wall (latest)"), BorderLayout.NORTH);
        right.add(new JScrollPane(reviewArea), BorderLayout.CENTER);
        center.add(right);
        page.add(center, BorderLayout.CENTER);

        continueButton = Ui.bigButton("Continue", Ui.ACCENT, e -> frame.afterReport());
        JPanel south = new JPanel(new FlowLayout(FlowLayout.CENTER));
        south.setOpaque(false);
        south.add(continueButton);
        page.add(south, BorderLayout.SOUTH);
        add(page);
    }

    public void showReport(DayReport report, GameManager game) {
        reportArea.setText(report.toString());
        reportArea.setCaretPosition(0);

        ArrayList<String> reviews = game.getReviews();
        StringBuilder sb = new StringBuilder();
        int shown = 0;
        for (int i = reviews.size() - 1; i >= 0 && shown < 10; i--, shown++) {
            sb.append(reviews.get(i)).append("\n\n");
        }
        reviewArea.setText(sb.length() == 0 ? "No reviews yet." : sb.toString());
        reviewArea.setCaretPosition(0);
        continueButton.setText(game.isGameOver() ? "See Result" : "Next Morning");
    }
}