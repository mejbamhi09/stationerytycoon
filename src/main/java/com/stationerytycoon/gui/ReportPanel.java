package com.stationerytycoon.gui;

import com.stationerytycoon.game.GameManager;
import com.stationerytycoon.model.DayReport;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;

/** Screen 4: Day Report (with Visual Summary Cards). */
public class ReportPanel extends JPanel {

    private final MainFrame frame;
    private final JLabel headerTitle = new JLabel();
    private final JLabel servedCardVal = new JLabel();
    private final JLabel revenueCardVal = new JLabel();
    private final JLabel profitCardVal = new JLabel();
    private final JLabel cashCardVal = new JLabel();
    private JPanel profitCardPanel;

    private final JTextArea reportArea = Ui.textArea(true);
    private final JTextArea reviewArea = Ui.textArea(false);
    private final JButton continueButton;

    public ReportPanel(MainFrame frame) {
        this.frame = frame;
        setLayout(new BorderLayout());
        JPanel page = Ui.page();

        // Top Header + 4 Stat Cards
        JPanel top = new JPanel(new BorderLayout(0, 10));
        top.setOpaque(false);

        JPanel banner = new JPanel(new BorderLayout());
        banner.setBackground(new Color(33, 47, 90));
        banner.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        headerTitle.setFont(new Font("SansSerif", Font.BOLD, 21));
        headerTitle.setForeground(Color.WHITE);
        banner.add(headerTitle, BorderLayout.WEST);
        top.add(banner, BorderLayout.NORTH);

        JPanel cardsRow = new JPanel(new GridLayout(1, 4, 10, 0));
        cardsRow.setOpaque(false);
        cardsRow.add(makeCard("CUSTOMERS SERVED", servedCardVal, new Color(232, 240, 254), new Color(25, 103, 210)));
        cardsRow.add(makeCard("TODAY'S REVENUE", revenueCardVal, new Color(230, 244, 234), new Color(24, 128, 56)));
        profitCardPanel = makeCard("NET PROFIT / LOSS", profitCardVal, new Color(230, 244, 234), new Color(24, 128, 56));
        cardsRow.add(profitCardPanel);
        cardsRow.add(makeCard("CASH ON HAND", cashCardVal, new Color(254, 247, 224), new Color(176, 96, 0)));
        top.add(cardsRow, BorderLayout.CENTER);

        page.add(top, BorderLayout.NORTH);

        // Center Split: Financial Breakdown & Customer Reviews
        JPanel center = new JPanel(new GridLayout(1, 2, 12, 0));
        center.setOpaque(false);

        JPanel leftBox = new JPanel(new BorderLayout(0, 6));
        leftBox.setOpaque(false);
        leftBox.add(Ui.heading("Daily Accounting & Costs"), BorderLayout.NORTH);
        leftBox.add(new JScrollPane(reportArea), BorderLayout.CENTER);

        JPanel rightBox = new JPanel(new BorderLayout(0, 6));
        rightBox.setOpaque(false);
        rightBox.add(Ui.heading("Customer Reviews Wall (Latest)"), BorderLayout.NORTH);
        rightBox.add(new JScrollPane(reviewArea), BorderLayout.CENTER);

        center.add(leftBox);
        center.add(rightBox);
        page.add(center, BorderLayout.CENTER);

        continueButton = Ui.bigButton("Next Morning  >>", Ui.ACCENT, e -> frame.afterReport());
        JPanel south = new JPanel(new FlowLayout(FlowLayout.CENTER));
        south.setOpaque(false);
        south.add(continueButton);
        page.add(south, BorderLayout.SOUTH);
        add(page);
    }

    private JPanel makeCard(String title, JLabel valLabel, Color bg, Color accent) {
        JPanel p = new JPanel(new BorderLayout(0, 3));
        p.setBackground(bg);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(accent.brighter(), 1),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)
        ));
        JLabel cap = new JLabel(title);
        cap.setFont(new Font("SansSerif", Font.BOLD, 10));
        cap.setForeground(accent);
        valLabel.setFont(new Font("SansSerif", Font.BOLD, 18));
        valLabel.setForeground(new Color(30, 35, 45));
        p.add(cap, BorderLayout.NORTH);
        p.add(valLabel, BorderLayout.CENTER);
        return p;
    }

    public void showReport(DayReport report, GameManager game) {
        headerTitle.setText("Day " + report.getDay() + " Summary  —  " + game.getBusinessName());
        servedCardVal.setText(report.getServed() + " customers");
        revenueCardVal.setText(String.format("Tk %,.0f", report.getRevenue()));

        double profit = report.getProfit();
        profitCardVal.setText((profit >= 0 ? "+" : "") + String.format("Tk %,.0f", profit));
        if (profit >= 0) {
            profitCardPanel.setBackground(new Color(230, 244, 234));
            profitCardVal.setForeground(new Color(24, 128, 56));
        } else {
            profitCardPanel.setBackground(new Color(252, 232, 230));
            profitCardVal.setForeground(new Color(197, 34, 31));
        }

        cashCardVal.setText(String.format("Tk %,.0f", game.getMoney()));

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
        continueButton.setText(game.isGameOver() ? "See Final Result  >>" : "Next Morning  >>");
    }
}