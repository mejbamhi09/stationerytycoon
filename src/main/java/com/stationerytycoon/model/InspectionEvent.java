package com.stationerytycoon.model;

public class InspectionEvent extends DailyEvent {

    @Override public String getName() { return "Government Inspection"; }
    @Override public String getDescription() { return "Inspector visits: fine Tk 400 if reputation is below 50, praise if it is 50 or more."; }
    @Override public double getTrafficMultiplier() { return 1.0; }
    @Override public double getDamageMultiplier() { return 1.0; }

    @Override
    public double getExtraCost(double reputation) {
        return reputation < 50 ? 400 : 0;
    }

    @Override
    public double getReputationChange(double reputation) {
        return reputation < 50 ? -2 : 3;
    }
}