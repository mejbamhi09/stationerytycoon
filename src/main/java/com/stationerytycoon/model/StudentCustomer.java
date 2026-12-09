package com.stationerytycoon.model;

import java.util.ArrayList;
import java.util.Random;

/** Small budget, few items, very picky about price. Likes cheap packaged items. */
public class StudentCustomer extends Customer {

    public StudentCustomer(String name, Random random) {
        super(name, 150 + random.nextInt(151));
    }

    @Override
    public String getCustomerType() {
        return "Student";
    }

    @Override
    public int chooseQuantity(Random random) {
        return 1 + random.nextInt(3);          // 1 to 3
    }

    @Override
    public double getPriceTolerance() {
        return 1.15;
    }

    @Override
    public Item chooseItem(ArrayList<Item> items, Random random) {
        return pickPreferred(items, random, "Packaged", 0.7);
    }
}