package com.stationerytycoon.model;

/** Serves more customers at the counter. */
public class Cashier extends Staff {

    public Cashier(String name) {
        super(name, 120);
    }

    public Cashier(String name, int dailySalary) {
        super(name, dailySalary);
    }

    @Override public String getRole() { return "Cashier"; }
    @Override public int getServiceCapacity() { return 14; }
    @Override public double getTrafficBonus() { return 0; }
    @Override public double getRiskProtection() { return 0; }
    @Override public String getEffectText() { return "serves +14 customers/day"; }
}