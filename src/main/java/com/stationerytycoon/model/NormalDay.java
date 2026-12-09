package com.stationerytycoon.model;

public class NormalDay extends DailyEvent {

    @Override public String getName() { return "Normal Day"; }
    @Override public String getDescription() { return "A quiet and normal business day."; }
    @Override public double getTrafficMultiplier() { return 1.0; }
    @Override public double getDamageMultiplier() { return 1.0; }
    @Override public double getExtraCost(double reputation) { return 0; }
    @Override public double getReputationChange(double reputation) { return 0; }
}