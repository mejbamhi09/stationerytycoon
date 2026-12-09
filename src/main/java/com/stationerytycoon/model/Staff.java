package com.stationerytycoon.model;

/** An employee. Each type helps the shop in a different way. */
public abstract class Staff implements Payable, Saveable {

    private String name;
    private int dailySalary;

    /** Constructor 1: default salary. */
    public Staff(String name) {
        this(name, 200);
    }

    /** Constructor 2: chosen salary (also used when loading from file). */
    public Staff(String name, int dailySalary) {
        this.name = name;
        this.dailySalary = Math.max(0, dailySalary);
    }

    public String getName() { return name; }
    public int getDailySalary() { return dailySalary; }

    /** One-time cost to hire this person. */
    public int getHireCost() {
        return dailySalary * 2;
    }

    public abstract String getRole();

    /** Extra customers per day that this person helps to serve. */
    public abstract int getServiceCapacity();

    /** Extra customer traffic (0.10 = 10% more customers). */
    public abstract double getTrafficBonus();

    /** Share of night damage this person prevents (0.5 = 50% less). */
    public abstract double getRiskProtection();

    public abstract String getEffectText();

    @Override
    public String getPayLabel() {
        return "Salary - " + getRole() + " " + name;
    }

    @Override
    public double getDailyAmount() {
        return dailySalary;
    }

    @Override
    public String toSaveLine() {
        return "STAFF|" + getClass().getSimpleName() + "|" + name + "|" + dailySalary;
    }

    @Override
    public String toString() {
        return getRole() + " " + name + " (Tk " + dailySalary + "/day) - " + getEffectText();
    }
}