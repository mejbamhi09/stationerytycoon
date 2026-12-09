package com.stationerytycoon.model;

import java.util.ArrayList;
import java.util.Random;

/** Medium budget, wants art supplies (damageable items), medium price tolerance. */
public class ArtCustomer extends Customer {

    public ArtCustomer(String name, Random random) {
        super(name, 400 + random.nextInt(401));
    }

    @Override
    public String getCustomerType() {
        return "Art Lover";
    }

    @Override
    public int chooseQuantity(Random random) {
        return 2 + random.nextInt(4);          // 2 to 5
    }

    @Override
    public double getPriceTolerance() {
        return 1.22;
    }

    @Override
    public Item chooseItem(ArrayList<Item> items, Random random) {
        return pickPreferred(items, random, "Damageable", 0.8);
    }
}