package com.stationerytycoon.model;

import com.stationerytycoon.exceptions.InvalidOrderException;

/** Feature 4 - Shop Upgrades. Equipment with levels 0 to 3; each level costs more. */
public class ShopUpgrade implements Saveable {

    public enum Type {
        SHELVES("Display Shelves", 800, "+6% customers per level"),
        COUNTER("Fast Counter", 1000, "+6 customers served per level"),
        STORAGE("Storage Cabinet", 600, "-25% stock damage per level");

        private final String title;
        private final int baseCost;
        private final String effect;

        Type(String title, int baseCost, String effect) {
            this.title = title;
            this.baseCost = baseCost;
            this.effect = effect;
        }
    }

    public static final int MAX_LEVEL = 3;

    private final Type type;
    private int level;

    public ShopUpgrade(Type type) {
        this(type, 0);
    }

    public ShopUpgrade(Type type, int level) {
        this.type = type;
        this.level = Math.max(0, Math.min(MAX_LEVEL, level));
    }

    public Type getType() { return type; }
    public int getLevel() { return level; }
    public String getTitle() { return type.title; }
    public boolean isMaxed() { return level >= MAX_LEVEL; }

    /** Cost of the next level: 1x, 2x, 3x the base cost. */
    public int getNextCost() {
        return type.baseCost * (level + 1);
    }

    public void levelUp() throws InvalidOrderException {
        if (isMaxed()) {
            throw new InvalidOrderException(type.title + " is already at the maximum level.");
        }
        level++;
    }

    public double getTrafficBonus() {
        return type == Type.SHELVES ? 0.06 * level : 0;
    }

    public int getCapacityBonus() {
        return type == Type.COUNTER ? 6 * level : 0;
    }

    public double getDamageProtection() {
        return type == Type.STORAGE ? 0.25 * level : 0;
    }

    @Override
    public String toSaveLine() {
        return "UPGRADE|" + type.name() + "|" + level;
    }

    @Override
    public String toString() {
        return type.title + " - Level " + level + "/" + MAX_LEVEL + " (" + type.effect + ")"
                + (isMaxed() ? "" : ", next level Tk " + getNextCost());
    }
}