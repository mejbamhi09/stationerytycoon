package com.stationerytycoon.model;

/**
 * Permanent shop upgrades including the installable Electronics & Print Corner.
 */
public class ShopUpgrade implements Saveable {

    public enum Type {
        STORAGE("Storage Cabinet", "Protects stock from moisture & damage", 800, 3),
        COUNTER("Fast Cash Counter", "Serves more customers every day", 1000, 3),
        COMFORT("AC & Shop Decor", "Attracts more customers to your store", 1200, 3),
        ELECTRONICS("Electronics & Print Corner", "Install Photocopy, Color Printer, Laminator & PC", 1500, 3);

        public final String title;
        public final String description;
        public final double baseCost;
        public final int maxLevel;

        Type(String title, String description, double baseCost, int maxLevel) {
            this.title = title;
            this.description = description;
            this.baseCost = baseCost;
            this.maxLevel = maxLevel;
        }
    }

    private final Type type;
    private int level;

    public ShopUpgrade(Type type) {
        this(type, 0);
    }

    public ShopUpgrade(Type type, int level) {
        this.type = type;
        this.level = Math.max(0, Math.min(type.maxLevel, level));
    }

    public Type getType() { return type; }
    public String getTitle() { return type.title; }
    public String getDescription() { return type.description; }
    public int getLevel() { return level; }
    public int getMaxLevel() { return type.maxLevel; }
    public boolean isMaxed() { return level >= type.maxLevel; }

    public double getNextCost() {
        if (isMaxed()) return 0;
        if (type == Type.ELECTRONICS) {
            if (level == 0) return 1500; // Install Photocopy Machine
            if (level == 1) return 2500; // Add Color Printer & Scanner
            return 4000;                 // Add Laminator, Spiral Binder & PC
        }
        return Math.round(type.baseCost * Math.pow(1.65, level));
    }

    public void levelUp() {
        if (!isMaxed()) {
            level++;
        }
    }

    public double getDamageProtection() {
        return (type == Type.STORAGE) ? level * 0.18 : 0;
    }

    public int getCapacityBonus() {
        return (type == Type.COUNTER) ? level * 6 : 0;
    }

    public double getTrafficBonus() {
        if (type == Type.COMFORT) return level * 0.14;
        if (type == Type.ELECTRONICS) return level * 0.10;
        return 0;
    }

    public String getElectronicsStageName() {
        if (level == 0) return "Not Installed (Empty Space)";
        if (level == 1) return "Lv.1: Photocopy Machine";
        if (level == 2) return "Lv.2: Photocopy + Color Printer & Scanner";
        return "Lv.3: Full Studio (Photocopy, Printer, Laminator & PC)";
    }

    @Override
    public String toSaveLine() {
        return "UPGRADE|" + type.name() + "|" + level;
    }

    @Override
    public String toString() {
        if (type == Type.ELECTRONICS) {
            if (isMaxed()) {
                return type.title + " [MAX - Lv.3 Full Electronics Studio]";
            }
            String nextItem = (level == 0) ? "Install Photocopy Machine"
                    : (level == 1 ? "Add Color Printer & Scanner" : "Add Laminator, Binder & PC");
            return type.title + " (" + getElectronicsStageName() + ") -> Next: "
                    + nextItem + " (Tk " + Math.round(getNextCost()) + ")";
        }
        if (isMaxed()) {
            return type.title + " [MAX Lv." + level + "] - " + type.description;
        }
        return type.title + " [Lv." + level + "/" + type.maxLevel + "] - "
                + type.description + " (Next: Tk " + Math.round(getNextCost()) + ")";
    }
}