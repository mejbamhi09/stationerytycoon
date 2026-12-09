package com.stationerytycoon.game;

/** Difficulty changes the starting money and the money goal. */
public enum Difficulty {

    EASY(14000, 30000),
    NORMAL(10000, 36000),
    HARD(7000, 35000);

    private final double startMoney;
    private final double goal;

    Difficulty(double startMoney, double goal) {
        this.startMoney = startMoney;
        this.goal = goal;
    }

    public double getStartMoney() { return startMoney; }
    public double getGoal() { return goal; }

    @Override
    public String toString() {
        return name().charAt(0) + name().substring(1).toLowerCase()
                + " (Start Tk " + (int) startMoney + ", Goal Tk " + (int) goal + ")";
    }
}