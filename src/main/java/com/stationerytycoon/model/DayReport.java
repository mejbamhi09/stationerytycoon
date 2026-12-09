package com.stationerytycoon.model;

import java.util.ArrayList;

/** Everything that happened in one business day. Also one line of the history/save file. */
public class DayReport implements Saveable {

    private final int day;
    private final String eventName;

    private int customers;
    private int served;
    private int itemsSold;
    private final int[] lost = new int[LostReason.values().length];

    private double revenue;
    private double cogs;          // cost of the goods that were sold
    private double spoiledValue;  // cost of damaged stock
    private int spoiledUnits;
    private double operatingCosts; // rent + electricity + salaries + interest + event
    private double marketing;
    private double profit;
    private double moneyAfter;
    private double reputationAfter;

    private final ArrayList<String> costLines = new ArrayList<>();
    private String tip = "";

    /** Constructor 1: a new report for a day that is being played. */
    public DayReport(int day, String eventName) {
        this.day = day;
        this.eventName = eventName;
    }

    /** Constructor 2: a report loaded from the save file. */
    public DayReport(int day, String eventName, int customers, int served, int[] lostCounts,
                     int itemsSold, double revenue, double cogs, double spoiledValue,
                     double operatingCosts, double marketing, double profit,
                     double moneyAfter, double reputationAfter) {
        this(day, eventName);
        this.customers = customers;
        this.served = served;
        for (int i = 0; i < lost.length && i < lostCounts.length; i++) {
            lost[i] = lostCounts[i];
        }
        this.itemsSold = itemsSold;
        this.revenue = revenue;
        this.cogs = cogs;
        this.spoiledValue = spoiledValue;
        this.operatingCosts = operatingCosts;
        this.marketing = marketing;
        this.profit = profit;
        this.moneyAfter = moneyAfter;
        this.reputationAfter = reputationAfter;
    }

    // ---- recording ----
    public void setCustomers(int customers) { this.customers = customers; }

    public void recordSale(int quantity, double income, double costOfGoods) {
        served++;
        itemsSold += quantity;
        revenue += income;
        cogs += costOfGoods;
    }

    public void recordLost(LostReason reason) {
        lost[reason.ordinal()]++;
    }

    public void recordSpoiled(int units, double value) {
        spoiledUnits += units;
        spoiledValue += value;
    }

    public void addCost(String label, double amount) {
        operatingCosts += amount;
        costLines.add(String.format("%-38s Tk %9.2f", label, amount));
    }

    public void setMarketing(double marketing) { this.marketing = marketing; }
    public void setTip(String tip) { this.tip = tip; }

    /** Closes the day and calculates profit. */
    public void finish(double moneyAfter, double reputationAfter) {
        this.profit = revenue - cogs - spoiledValue - operatingCosts - marketing;
        this.moneyAfter = moneyAfter;
        this.reputationAfter = reputationAfter;
    }

    // ---- getters ----
    public int getDay() { return day; }
    public String getEventName() { return eventName; }
    public int getCustomers() { return customers; }
    public int getServed() { return served; }
    public int getItemsSold() { return itemsSold; }
    public int getLost(LostReason reason) { return lost[reason.ordinal()]; }
    public int getTotalLost() { int t = 0; for (int x : lost) t += x; return t; }
    public double getRevenue() { return revenue; }
    public double getCogs() { return cogs; }
    public double getSpoiledValue() { return spoiledValue; }
    public int getSpoiledUnits() { return spoiledUnits; }
    public double getOperatingCosts() { return operatingCosts; }
    public double getMarketing() { return marketing; }
    public double getProfit() { return profit; }
    public double getMoneyAfter() { return moneyAfter; }
    public double getReputationAfter() { return reputationAfter; }
    public String getTip() { return tip; }

    /** A table row for the Sales History screen. */
    public Object[] toRow() {
        return new Object[]{day, eventName.split(" - ")[0], customers, served, getTotalLost(), itemsSold,
                round(revenue), round(operatingCosts + cogs + spoiledValue + marketing),
                round(profit), round(moneyAfter), Math.round(reputationAfter)};
    }

    private static double round(double v) {
        return Math.round(v * 100) / 100.0;
    }

    @Override
    public String toSaveLine() {
        return "REPORT|" + day + "|" + eventName + "|" + customers + "|" + served + "|"
                + lost[0] + "|" + lost[1] + "|" + lost[2] + "|" + lost[3] + "|" + itemsSold + "|"
                + revenue + "|" + cogs + "|" + spoiledValue + "|" + operatingCosts + "|"
                + marketing + "|" + profit + "|" + moneyAfter + "|" + reputationAfter;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("========== DAY ").append(day).append(" REPORT ==========\n");
        sb.append("Event of the day : ").append(eventName).append("\n\n");
        sb.append("CUSTOMERS\n");
        sb.append("  Came to the shop : ").append(customers).append("\n");
        sb.append("  Bought something : ").append(served).append("  (").append(itemsSold).append(" items)\n");
        sb.append("  Lost customers   : ").append(getTotalLost()).append("\n");
        for (LostReason r : LostReason.values()) {
            sb.append("     - ").append(r.getText()).append(": ").append(getLost(r)).append("\n");
        }
        sb.append("\nINCOME\n");
        sb.append(String.format("  %-38s Tk %9.2f%n", "Sales income", revenue));
        sb.append("\nCOSTS\n");
        sb.append(String.format("  %-38s Tk %9.2f%n", "Cost of goods sold", cogs));
        for (String line : costLines) {
            sb.append("  ").append(line).append("\n");
        }
        sb.append(String.format("  %-38s Tk %9.2f%n", "Damaged stock (" + spoiledUnits + " units)", spoiledValue));
        sb.append(String.format("  %-38s Tk %9.2f%n", "Marketing today", marketing));
        sb.append("\n");
        sb.append(String.format("  %-38s Tk %9.2f%n", profit >= 0 ? "NET PROFIT" : "NET LOSS", Math.abs(profit)));
        sb.append(String.format("Money now: Tk %.2f   Reputation: %d/100%n", moneyAfter, Math.round(reputationAfter)));
        if (!tip.isEmpty()) {
            sb.append("\nTIP: ").append(tip).append("\n");
        }
        return sb.toString();
    }
}