package com.stationerytycoon.game;

import com.stationerytycoon.exceptions.CorruptSaveException;
import com.stationerytycoon.model.*;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Scanner;

/** Saves and loads text files. Reading is always done with Scanner. */
public class FileManager {

    public static final String SAVE_FILE = "savegame.txt";
    public static final String LEADERBOARD_FILE = "leaderboard.txt";
    private static final String HEADER = "STATIONERY_TYCOON_SAVE_V1";

    private FileManager() {
    }

    public static boolean saveExists() {
        return new File(SAVE_FILE).exists();
    }

    // =====================================================================
    //  SAVE GAME
    // =====================================================================
    public static void saveGame(GameManager g) throws IOException {
        try (PrintWriter out = new PrintWriter(new FileWriter(SAVE_FILE))) {
            out.println(HEADER);
            out.println("player=" + g.getPlayerName());
            out.println("business=" + g.getBusinessName());
            out.println("difficulty=" + g.getDifficulty().name());
            out.println("day=" + g.getCurrentDay());
            out.println("totalDays=" + g.getTotalDays());
            out.println("goal=" + g.getGoal());
            out.println("money=" + g.getMoney());
            out.println("reputation=" + g.getReputation());
            out.println("revenue=" + g.getTotalRevenue());
            out.println("profit=" + g.getTotalProfit());
            out.println("marketingToday=" + g.getMarketingToday());

            // The Saveable interface lets us treat items, staff and reports the same way.
            ArrayList<Saveable> lines = new ArrayList<>();
            lines.addAll(g.getInventory().getItems());
            lines.addAll(g.getStaffList());
            lines.addAll(g.getUpgrades());
            if (g.getLoan() != null) {
                lines.add(g.getLoan());
            }
            lines.addAll(g.getHistory());
            for (Saveable s : lines) {
                out.println(s.toSaveLine());
            }
            if (g.getCampaign() != null) {
                out.println("CAMPAIGN|" + g.getCampaign().getKind() + "|" + g.getCampaign().getDaysLeft());
            }
            out.println("LOYALTY|" + g.getLoyalty().isActive() + "|" + g.getLoyalty().getMembers());
            for (String review : g.getReviews()) {
                out.println("REVIEW|" + review);
            }
            if (out.checkError()) {
                throw new IOException("Could not write the save file.");
            }
        }
    }

    // =====================================================================
    //  LOAD GAME
    // =====================================================================
    public static GameManager loadGame() throws IOException, CorruptSaveException {
        File file = new File(SAVE_FILE);
        if (!file.exists()) {
            throw new IOException("No save file found. Start a new game first.");
        }
        GameManager g = new GameManager();   // constructor 2: empty game to fill
        java.util.HashMap<String, String> values = new java.util.HashMap<>();
        int lineNo = 0;

        try (Scanner in = new Scanner(file)) {
            if (!in.hasNextLine() || !in.nextLine().trim().equals(HEADER)) {
                throw new CorruptSaveException("This is not a valid Stationery Tycoon save file.");
            }
            lineNo = 1;
            while (in.hasNextLine()) {
                String line = in.nextLine().trim();
                lineNo++;
                if (line.isEmpty()) {
                    continue;
                }
                try {
                    readLine(g, values, line);
                } catch (IllegalArgumentException | IndexOutOfBoundsException e) {
                    // NumberFormatException, an unknown enum name or an unknown campaign type
                    // are all IllegalArgumentExceptions; a missing column is an IndexOutOfBounds.
                    throw new CorruptSaveException("Save file is damaged at line " + lineNo + ".");
                }
            }
        }

        try {
            g.restore(need(values, "player"), need(values, "business"),
                    Difficulty.valueOf(need(values, "difficulty")),
                    Integer.parseInt(need(values, "day")), Integer.parseInt(need(values, "totalDays")),
                    Double.parseDouble(need(values, "goal")), Double.parseDouble(need(values, "money")),
                    Double.parseDouble(need(values, "reputation")),
                    Double.parseDouble(need(values, "revenue")), Double.parseDouble(need(values, "profit")));
        } catch (IllegalArgumentException e) {
            throw new CorruptSaveException("Save file has a wrong number or difficulty value.");
        }
        if (g.getInventory().getItems().isEmpty()) {
            throw new CorruptSaveException("Save file has no items.");
        }
        String marketing = values.get("marketingToday");     // optional: older saves do not have it
        if (marketing != null) {
            try {
                g.restoreMarketingToday(Double.parseDouble(marketing));
            } catch (NumberFormatException e) {
                throw new CorruptSaveException("Save file has a wrong marketing value.");
            }
        }
        return g;
    }

    private static String need(java.util.HashMap<String, String> values, String key)
            throws CorruptSaveException {
        String v = values.get(key);
        if (v == null) {
            throw new CorruptSaveException("Save file is missing '" + key + "'.");
        }
        return v;
    }

    private static void readLine(GameManager g, java.util.HashMap<String, String> values, String line)
            throws CorruptSaveException {
        // A "key=value" line has its '=' BEFORE any '|' (so a name that contains '|' still works).
        int eq = line.indexOf('=');
        int bar = line.indexOf('|');
        if (eq > 0 && (bar < 0 || eq < bar)) {
            values.put(line.substring(0, eq), line.substring(eq + 1));
            return;
        }
        if (bar < 0) {
            throw new CorruptSaveException("Unknown line in save file: " + line);
        }
        String[] p = line.split("\\|", -1);
        switch (p[0]) {
            case "ITEM":
                int id = Integer.parseInt(p[2]);
                double cost = Double.parseDouble(p[4]);
                double price = Double.parseDouble(p[5]);
                double market = Double.parseDouble(p[6]);
                double list = Double.parseDouble(p[7]);
                int stock = Integer.parseInt(p[8]);
                if (p[1].equals("PackagedItem")) {
                    g.getInventory().addItem(new PackagedItem(id, p[3], cost, price, market, list, stock));
                } else if (p[1].equals("DamageableItem")) {
                    g.getInventory().addItem(new DamageableItem(id, p[3], cost, price, market, list, stock));
                } else {
                    throw new CorruptSaveException("Unknown item type: " + p[1]);
                }
                break;
            case "STAFF":
                int salary = Integer.parseInt(p[3]);
                if (p[1].equals("Cashier")) {
                    g.getStaffList().add(new Cashier(p[2], salary));
                } else if (p[1].equals("SalesAssistant")) {
                    g.getStaffList().add(new SalesAssistant(p[2], salary));
                } else if (p[1].equals("Manager")) {
                    g.getStaffList().add(new Manager(p[2], salary));
                } else {
                    throw new CorruptSaveException("Unknown staff type: " + p[1]);
                }
                break;
            case "UPGRADE":
                g.restoreUpgrade(ShopUpgrade.Type.valueOf(p[1]), Integer.parseInt(p[2]));
                break;
            case "LOAN":
                try {
                    g.restoreLoan(Loan.fromSave(Double.parseDouble(p[1])));
                } catch (com.stationerytycoon.exceptions.LoanException e) {
                    throw new CorruptSaveException("Loan in save file is not valid.");
                }
                break;
            case "CAMPAIGN":
                g.restoreCampaign(new MarketingCampaign(Integer.parseInt(p[1]), Integer.parseInt(p[2])));
                break;
            case "LOYALTY":
                g.restoreLoyalty(new LoyaltyProgram(Boolean.parseBoolean(p[1]), Integer.parseInt(p[2])));
                break;
            case "REVIEW":
                g.getReviews().add(line.substring(7));
                break;
            case "REPORT":
                int[] lost = {Integer.parseInt(p[5]), Integer.parseInt(p[6]),
                        Integer.parseInt(p[7]), Integer.parseInt(p[8])};
                g.getHistory().add(new DayReport(Integer.parseInt(p[1]), p[2],
                        Integer.parseInt(p[3]), Integer.parseInt(p[4]), lost, Integer.parseInt(p[9]),
                        Double.parseDouble(p[10]), Double.parseDouble(p[11]), Double.parseDouble(p[12]),
                        Double.parseDouble(p[13]), Double.parseDouble(p[14]), Double.parseDouble(p[15]),
                        Double.parseDouble(p[16]), Double.parseDouble(p[17])));
                break;
            default:
                throw new CorruptSaveException("Unknown line in save file: " + p[0]);
        }
    }

    // =====================================================================
    //  LEADERBOARD  (file stays after the game is closed)
    // =====================================================================
    public static void saveScore(ScoreEntry entry) throws IOException {
        try (PrintWriter out = new PrintWriter(new FileWriter(LEADERBOARD_FILE, true))) {
            out.println(entry.toSaveLine());
        }
    }

    public static ArrayList<ScoreEntry> loadLeaderboard() throws IOException {
        ArrayList<ScoreEntry> scores = new ArrayList<>();
        File file = new File(LEADERBOARD_FILE);
        if (!file.exists()) {
            return scores;
        }
        try (Scanner in = new Scanner(file)) {
            while (in.hasNextLine()) {
                String[] p = in.nextLine().split("\\|", -1);
                try {
                    scores.add(new ScoreEntry(p[0], p[1], p[2], p[3].equals("WIN"),
                            Integer.parseInt(p[4]), Integer.parseInt(p[5]), Integer.parseInt(p[6])));
                } catch (NumberFormatException | ArrayIndexOutOfBoundsException e) {
                    // a damaged line is skipped, the leaderboard still opens
                }
            }
        }
        Collections.sort(scores);
        return scores;
    }

    // =====================================================================
    //  SALES HISTORY -> CSV (opens in Excel)
    // =====================================================================
    public static void exportHistoryCsv(GameManager g, File file) throws IOException {
        try (PrintWriter out = new PrintWriter(new FileWriter(file))) {
            out.println("Day,Event,Customers,Bought,Lost,Items Sold,Revenue,Total Costs,Profit,Money,Reputation");
            for (DayReport r : g.getHistory()) {
                Object[] row = r.toRow();
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < row.length; i++) {
                    if (i > 0) sb.append(',');
                    String cell = String.valueOf(row[i]).replace("\"", "\"\"");
                    sb.append('"').append(cell).append('"');
                }
                out.println(sb);
            }
            if (out.checkError()) {
                throw new IOException("Could not write the CSV file.");
            }
        }
    }
}