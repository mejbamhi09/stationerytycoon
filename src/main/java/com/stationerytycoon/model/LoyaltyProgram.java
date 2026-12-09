package com.stationerytycoon.model;

import java.util.Random;

/**
 * Own feature - "Stationery Club" loyalty card.
 * Happy customers become members. Members come back by themselves every day,
 * but they get a 5% discount.
 */
public class LoyaltyProgram {

    public static final int LAUNCH_COST = 1500;
    public static final double DISCOUNT = 0.05;
    private static final int MAX_MEMBERS = 90;

    private boolean active;
    private int members;

    public LoyaltyProgram() {
        this(false, 0);
    }

    public LoyaltyProgram(boolean active, int members) {
        this.active = active;
        this.members = Math.max(0, Math.min(MAX_MEMBERS, members));
    }

    public boolean isActive() { return active; }
    public int getMembers() { return members; }

    public void launch() { active = true; }

    /** Members who come back today (about 35% of members). */
    public int dailyVisitors(Random random) {
        if (!active) return 0;
        double expected = members * 0.35;
        return (int) Math.floor(expected + random.nextDouble());
    }

    /** New members join after happy sales. */
    public void addMembers(int happySales) {
        if (!active) return;
        members = Math.min(MAX_MEMBERS, members + (int) Math.round(happySales * 0.12));
    }

    @Override
    public String toString() {
        return active ? "Stationery Club: " + members + " members (5% discount)" : "Stationery Club: not launched";
    }
}