package com.stationerytycoon.model;

/** Sealed, packaged goods (notebook, pen ...). They never get damaged. */
public class PackagedItem extends Item {

    public PackagedItem(String name, double buyingCost, double marketPrice, int stock) {
        super(name, buyingCost, marketPrice, stock);
    }

    public PackagedItem(int id, String name, double buyingCost, double sellingPrice,
                        double marketPrice, double listCost, int stock) {
        super(id, name, buyingCost, sellingPrice, marketPrice, listCost, stock);
    }

    @Override
    public String getCategory() {
        return "Packaged";
    }

    @Override
    public int applyDailyRisk(double riskFactor, java.util.Random random) {
        return 0; // packaged goods are safe
    }
}