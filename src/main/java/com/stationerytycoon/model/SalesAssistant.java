package com.stationerytycoon.model;

/** Helps customers and brings more of them into the shop. */
public class SalesAssistant extends Staff {

    public SalesAssistant(String name) {
        super(name, 150);
    }

    public SalesAssistant(String name, int dailySalary) {
        super(name, dailySalary);
    }

    @Override public String getRole() { return "Sales Assistant"; }
    @Override public int getServiceCapacity() { return 4; }
    @Override public double getTrafficBonus() { return 0.10; }
    @Override public double getRiskProtection() { return 0; }
    @Override public String getEffectText() { return "+10% customers, +4 served"; }
}