package com.stationerytycoon.model;

public class FestivalEvent extends DailyEvent {

    @Override public String getName() { return "Book Fair Festival"; }
    @Override public String getDescription() { return "A fair near your shop brings 40% more customers!"; }
    @Override public double getTrafficMultiplier() { return 1.4; }
    @Override public double getDamageMultiplier() { return 1.0; }
    @Override public double getExtraCost(double reputation) { return 0; }
    @Override public double getReputationChange(double reputation) { return 0; }
}