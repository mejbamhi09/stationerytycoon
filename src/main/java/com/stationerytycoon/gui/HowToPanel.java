package com.stationerytycoon.gui;

import javax.swing.*;
import java.awt.*;

/** Screen 7: How to Play. */
public class HowToPanel extends JPanel {

    public HowToPanel(MainFrame frame) {
        setLayout(new BorderLayout());
        JPanel page = Ui.page();
        page.add(Ui.title("How to Play"), BorderLayout.NORTH);

        JTextArea text = Ui.textArea(false);
        text.setText(
                "GOAL\n"
              + "Reach the money goal before the last day. If your money goes below Tk 0 you are bankrupt and you lose.\n\n"
              + "EVERY DAY\n"
              + "1. MORNING - buy stock, set prices, hire or fire staff, take a loan, run ads, buy upgrades.\n"
              + "2. OPEN SHOP - customers arrive. Students, Office workers and Art lovers behave differently.\n"
              + "3. NIGHT - rent, electricity, salaries and loan interest are paid. Damageable items can get damaged.\n"
              + "4. DAY REPORT - see income, every cost, profit or loss and why customers left.\n\n"
              + "PRICES MATTER\n"
              + "A price near the market price sells to everyone. A higher price gives more profit per item but customers "
              + "(especially students) leave. A very low price sells a little more but earns less.\n\n"
              + "REPUTATION (0 to 100)\n"
              + "Happy customers raise it, customers who leave unhappy (empty shelf, too crowded, price too high) lower it. "
              + "Higher reputation brings more customers.\n\n"
              + "STAFF\n"
              + "Cashier: serves more customers. Sales Assistant: brings more customers. Manager: protects stock from damage.\n\n"
              + "SPECIAL FEATURES\n"
              + "Random Daily Events (rain, festival, power cut, inspection), Bank Loan (1% interest per day, one loan at a time), "
              + "Shop Upgrades (levels 1 to 3), Stationery Club loyalty card, Marketing campaigns, Customer Reviews and a "
              + "Sales History you can export to CSV.\n\n"
              + "Tip: a careless player goes bankrupt. Keep shelves full, price fairly and watch your costs!");
        text.setCaretPosition(0);
        page.add(new JScrollPane(text), BorderLayout.CENTER);
        page.add(Ui.button("Back", e -> frame.show(MainFrame.MENU)), BorderLayout.SOUTH);
        add(page);
    }
}