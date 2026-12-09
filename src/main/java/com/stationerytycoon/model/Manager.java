package com.stationerytycoon.model;

/** Keeps stock safe: reduces damage at night. */
public class Manager extends Staff {

    public Manager(String name) {
        super(name, 250);
    }

    public Manager(String name, int dailySalary) {
        super(name, dailySalary);
    }

    @Override public String getRole() { return "Manager"; }
    @Override public int getServiceCapacity() { return 3; }
    @Override public double getTrafficBonus() { return 0.03; }
    @Override public double getRiskProtection() { return 0.5; }
    @Override public String getEffectText() { return "-50% stock damage, +3 served"; }
}