package com.stationerytycoon.model;

/** Marketing: pay for posters or online ads to get more customers for some days. */
public class MarketingCampaign {

    private static final String[] NAMES = {"Posters", "Online Ads"};
    private static final int[] COSTS = {400, 1200};
    private static final double[] BOOSTS = {0.12, 0.30};
    private static final int[] DAYS = {3, 5};

    private final int kind;
    private int daysLeft;

    /** New campaign: full duration. */
    public MarketingCampaign(int kind) {
        this(kind, isValidKind(kind) ? DAYS[kind] : 0);
    }

    /** Loaded campaign: some days are already used. */
    public MarketingCampaign(int kind, int daysLeft) {
        if (!isValidKind(kind)) {
            throw new IllegalArgumentException("Unknown campaign type: " + kind);
        }
        this.kind = kind;
        this.daysLeft = Math.max(0, Math.min(DAYS[kind], daysLeft));
    }

    public static boolean isValidKind(int kind) {
        return kind >= 0 && kind < NAMES.length;
    }

    public static int getCost(int kind) { return COSTS[kind]; }
    public static String getName(int kind) { return NAMES[kind]; }
    public static double getBoost(int kind) { return BOOSTS[kind]; }
    public static int getDays(int kind) { return DAYS[kind]; }
    public static int kindCount() { return NAMES.length; }

    public int getKind() { return kind; }
    public int getDaysLeft() { return daysLeft; }
    public double getTrafficBoost() { return BOOSTS[kind]; }

    public void endOfDay() { daysLeft--; }

    public boolean isFinished() { return daysLeft <= 0; }

    @Override
    public String toString() {
        return NAMES[kind] + " (+" + (int) (BOOSTS[kind] * 100) + "% customers, " + daysLeft + " day(s) left)";
    }
}