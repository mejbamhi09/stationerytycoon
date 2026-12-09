package com.stationerytycoon.model;

public class PowerCutEvent extends DailyEvent {

    @Override public String getName() { return "Power Cut"; }
    @Override public String getDescription() { return "Dark shop, fewer customers, and you pay Tk 150 for a generator."; }
    @Override public double getTrafficMultiplier() { return 0.8; }
    @Override public double getDamageMultiplier() { return 1.0; }
    @Override public double getExtraCost(double reputation) { return 150; }
    @Override public double getReputationChange(double reputation) { return 0; }
}