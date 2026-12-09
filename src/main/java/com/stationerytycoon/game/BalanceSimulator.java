package com.stationerytycoon.game;

import com.stationerytycoon.model.*;

import java.util.Random;

/**
 * Console test (no GUI). Plays many games with a "careless" and a "smart" strategy
 * to prove that the game is balanced: careless players lose, smart players win.
 * Run: java -cp target/classes com.stationerytycoon.game.BalanceSimulator
 */
public class BalanceSimulator {

    private static final double PRICE = Double.parseDouble(System.getProperty("price", "1.0"));

    public static void main(String[] args) throws Exception {
        int runs = args.length > 0 ? Integer.parseInt(args[0]) : 300;
        for (Difficulty d : Difficulty.values()) {
            System.out.println("=== " + d + " ===");
            report("Careless (no restock, 3 staff, high prices)", d, runs, 0);
            report("Lazy     (never changes anything)", d, runs, 1);
            report("Smart    (restock, fair price, 2 staff)", d, runs, 2);
            report("Expert   (smart + club, upgrades, ads)", d, runs, 3);
        }
    }

    private static void report(String name, Difficulty d, int runs, int strategy) throws Exception {
        int wins = 0, bankrupt = 0, timeout = 0;
        double days = 0, money = 0;
        for (int i = 0; i < runs; i++) {
            GameManager g = play(d, strategy, new Random(1000 + i));
            if (g.isWon()) wins++;
            else if (g.getMoney() < 0) bankrupt++;
            else timeout++;
            days += g.getCurrentDay() - 1;
            money += g.getMoney();
        }
        System.out.printf("%-48s win %3d%%  bankrupt %3d%%  time-out %3d%%  avg days %.1f  avg money %.0f%n",
                name, wins * 100 / runs, bankrupt * 100 / runs, timeout * 100 / runs, days / runs, money / runs);
    }

    static GameManager play(Difficulty d, int strategy, Random rnd) throws Exception {
        GameManager g = new GameManager("Bot", "Test Shop", d);
        g.setRandom(rnd);
        if (strategy == 0) {
            g.hireStaff(new Manager("A"));
            g.hireStaff(new SalesAssistant("B"));
            g.hireStaff(new Cashier("C"));
            for (Item it : g.getInventory().getItems()) {
                g.setPrice(it.getItemId(), it.getMarketPrice() * 1.9);
            }
        }
        if (strategy == 2 || strategy == 3) {
            g.hireStaff(new Cashier("Rahim"));
            g.hireStaff(new SalesAssistant("Karim"));
            for (Item it : g.getInventory().getItems()) {
                g.setPrice(it.getItemId(), Math.round(it.getMarketPrice() * PRICE));
            }
        }
        while (!g.isGameOver()) {
            if (strategy >= 2) smartRestock(g);
            if (strategy == 3) expertMoves(g);
            g.runDay();
        }
        return g;
    }

    private static void expertMoves(GameManager g) {
        try {
            if (g.getCurrentDay() == 2) g.launchLoyaltyProgram();
            if (g.getCurrentDay() == 3) g.buyUpgrade(1);              // fast counter
            if (g.getCurrentDay() == 5) g.buyUpgrade(2);              // storage
            if (g.getCurrentDay() == 7) g.buyUpgrade(0);              // shelves
            if (g.getCampaign() == null && g.getMoney() > 4000 && g.getCurrentDay() < 20) g.startCampaign(0);
        } catch (Exception e) {
            // cannot afford yet
        }
    }

    private static void smartRestock(GameManager g) throws Exception {
        for (Item it : g.getInventory().getItems()) {
            int target = it.getMarketPrice() < 20 ? 90 : (it.getMarketPrice() < 70 ? 60 : 25);
            int need = target - it.getStock();
            if (need >= 20) {
                int supplier = need >= 60 ? 3 : (need >= 20 ? 2 : 1);
                try {
                    g.buyStock(supplier, it.getItemId(), need);
                } catch (Exception e) {
                    // not enough money: skip
                }
            }
        }
    }
}