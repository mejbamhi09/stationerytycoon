package com.stationerytycoon.model;

import java.util.ArrayList;
import java.util.Random;

/** A person who walks into the shop. Each type decides in its own way. */
public abstract class Customer {

    private static int counter = 0;   // static variable: how many customers were created

    private final int customerNo;
    private final String name;
    private double budget;
    private boolean loyal;            // member of the Stationery Club

    // Instance block: runs for EVERY new customer, whichever constructor is used.
    {
        counter++;
        customerNo = counter;
    }

    public Customer(String name, double budget) {
        this.name = name;
        this.budget = Math.max(0, budget);
    }

    public int getCustomerNo() { return customerNo; }
    public String getName() { return name; }
    public double getBudget() { return budget; }
    public boolean isLoyal() { return loyal; }
    public void setLoyal(boolean loyal) { this.loyal = loyal; }

    /** Pays money. Returns false if the budget is not enough. */
    public boolean spend(double amount) {
        if (amount < 0 || amount > budget) {
            return false;
        }
        budget -= amount;
        return true;
    }

    public abstract String getCustomerType();

    /** How many units this customer wants. */
    public abstract int chooseQuantity(Random random);

    /** Highest price the customer accepts, as a multiple of the market price. */
    public abstract double getPriceTolerance();

    /** Which item this customer walks to. */
    public abstract Item chooseItem(ArrayList<Item> items, Random random);

    /** Helper: with the given chance pick an item of one category, else any item. */
    protected Item pickPreferred(ArrayList<Item> items, Random random,
                                 String category, double chance) {
        ArrayList<Item> preferred = new ArrayList<>();
        for (Item item : items) {
            if (item.getCategory().equals(category)) {
                preferred.add(item);
            }
        }
        if (!preferred.isEmpty() && random.nextDouble() < chance) {
            return preferred.get(random.nextInt(preferred.size()));
        }
        return items.get(random.nextInt(items.size()));
    }

    @Override
    public String toString() {
        return getCustomerType() + " " + name + " (#" + customerNo + ", budget Tk " + (int) budget + ")";
    }
}