package com.stationerytycoon.model;

public class RainEvent extends DailyEvent {

    @Override public String getName() { return "Heavy Rain"; }
    @Override public String getDescription() { return "Fewer customers come out and paper gets damp (more damage)."; }
    @Override public double getTrafficMultiplier() { return 0.7; }
    @Override public double getDamageMultiplier() { return 2.0; }
    @Override public double getExtraCost(double reputation) { return 0; }
    @Override public double getReputationChange(double reputation) { return 0; }
}