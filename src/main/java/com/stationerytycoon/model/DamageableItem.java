package com.stationerytycoon.model;

import java.util.Random;

/** Open goods (paper, markers, glue, glass boxes). Some units get damaged each night. */
public class DamageableItem extends Item {

    private static final double DAMAGE_RATE = 0.04; // 4% of stock on a normal night

    public DamageableItem(String name, double buyingCost, double marketPrice, int stock) {
        super(name, buyingCost, marketPrice, stock);
    }

    public DamageableItem(int id, String name, double buyingCost, double sellingPrice,
                        double marketPrice, double listCost, int stock) {
        super(id, name, buyingCost, sellingPrice, marketPrice, listCost, stock);
    }

    @Override
    public String getCategory() {
        return "Damageable";
    }

    @Override
    public int applyDailyRisk(double riskFactor, Random random) {
        if (getStock() == 0 || riskFactor <= 0) {
            return 0;
        }
        double expected = getStock() * DAMAGE_RATE * riskFactor;
        int lost = (int) Math.round(expected * (0.5 + random.nextDouble()));
        lost = Math.min(lost, getStock());
        loseStock(lost);
        return lost;
    }
}