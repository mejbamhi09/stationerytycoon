package com.stationerytycoon.model;

import java.util.ArrayList;
import java.util.Random;

/** Big budget, buys many items, accepts higher prices. Likes packaged office goods. */
public class OfficeCustomer extends Customer {

    public OfficeCustomer(String name, Random random) {
        super(name, 700 + random.nextInt(601));
    }

    @Override
    public String getCustomerType() {
        return "Office";
    }

    @Override
    public int chooseQuantity(Random random) {
        return 3 + random.nextInt(5);          // 3 to 7
    }

    @Override
    public double getPriceTolerance() {
        return 1.35;
    }

    @Override
    public Item chooseItem(ArrayList<Item> items, Random random) {
        return pickPreferred(items, random, "Packaged", 0.6);
    }
}