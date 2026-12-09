package com.stationerytycoon.model;

import java.util.Random;

/** Feature 1 - Random Daily Events. Every event changes the day in its own way. */
public abstract class DailyEvent {

    public abstract String getName();

    public abstract String getDescription();

    /** Customer traffic multiplier for the day. */
    public abstract double getTrafficMultiplier();

    /** Night damage multiplier (1 = normal). */
    public abstract double getDamageMultiplier();

    /** Extra Tk the shop must pay at night because of this event. */
    public abstract double getExtraCost(double reputation);

    /** Reputation change caused by the event at night. */
    public abstract double getReputationChange(double reputation);

    /** Picks today's event. Normal days are the most common. */
    public static DailyEvent random(Random random) {
        int roll = random.nextInt(100);
        if (roll < 40) return new NormalDay();
        if (roll < 60) return new RainEvent();
        if (roll < 75) return new FestivalEvent();
        if (roll < 90) return new PowerCutEvent();
        return new InspectionEvent();
    }

    @Override
    public String toString() {
        return getName() + " - " + getDescription();
    }
}