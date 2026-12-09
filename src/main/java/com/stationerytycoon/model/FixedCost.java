package com.stationerytycoon.model;

/** A simple daily bill such as rent or electricity. */
public class FixedCost implements Payable {

    private final String label;
    private final double amount;

    public FixedCost(String label, double amount) {
        this.label = label;
        this.amount = amount;
    }

    @Override
    public String getPayLabel() {
        return label;
    }

    @Override
    public double getDailyAmount() {
        return amount;
    }

    @Override
    public String toString() {
        return label + ": Tk " + amount;
    }
}