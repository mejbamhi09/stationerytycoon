package com.stationerytycoon.model;

import com.stationerytycoon.exceptions.InvalidPriceException;

/** Something the shop sells. Child classes decide how the item behaves at night. */
public abstract class Item implements Saveable {

    // Static variable: one shared counter gives every new item its own ID.
    private static int nextId = 1001;

    private final int itemId;
    private String itemName;
    private double buyingCost;        // average cost of one unit in stock
    private double sellingPrice;      // chosen by the player
    private final double marketPrice; // normal price in the market
    private final double listCost;    // normal wholesale price of one unit
    private int stock;

    /** Constructor 1: brand-new item (ID is generated). Starts at market price. */
    public Item(String itemName, double buyingCost, double marketPrice, int stock) {
        this(nextId++, itemName, buyingCost, marketPrice, marketPrice, buyingCost, stock);
    }

    /** Constructor 2: item loaded from a save file (ID and price are given). */
    public Item(int itemId, String itemName, double buyingCost,
                double sellingPrice, double marketPrice, double listCost, int stock) {
        this.itemId = itemId;
        if (itemId >= nextId) {
            nextId = itemId + 1;
        }
        this.itemName = itemName;
        this.buyingCost = Math.max(0, buyingCost);
        this.marketPrice = marketPrice;
        this.listCost = listCost;
        this.sellingPrice = sellingPrice > 0 ? sellingPrice : marketPrice;
        this.stock = Math.max(0, stock);
    }

    public int getItemId() { return itemId; }
    public String getItemName() { return itemName; }
    public double getBuyingCost() { return buyingCost; }
    public double getSellingPrice() { return sellingPrice; }
    public double getMarketPrice() { return marketPrice; }
    public double getListCost() { return listCost; }
    public int getStock() { return stock; }

    /** Price rule: more than 0 and not more than 2.5 x market price. */
    public void setSellingPrice(double price) throws InvalidPriceException {
        if (Double.isNaN(price) || price <= 0) {
            throw new InvalidPriceException("Price must be more than 0 Tk.");
        }
        double max = marketPrice * 2.5;
        if (price > max) {
            throw new InvalidPriceException(itemName + " price cannot be above Tk "
                    + Math.round(max) + " (2.5 x market price).");
        }
        this.sellingPrice = price;
    }

    /** New units arrive: the average buying cost is updated. */
    public void receiveStock(int quantity, double unitCost) {
        if (quantity <= 0) {
            return;
        }
        buyingCost = (buyingCost * stock + unitCost * quantity) / (stock + quantity);
        stock += quantity;
    }

    /** Removes units only if enough stock exists. */
    public boolean sellStock(int quantity) {
        if (quantity > 0 && quantity <= stock) {
            stock -= quantity;
            return true;
        }
        return false;
    }

    /** Used by risks (damage). Never goes below 0. */
    protected void loseStock(int quantity) {
        stock = Math.max(0, stock - Math.max(0, quantity));
    }

    public double getProfitPerUnit() {
        return sellingPrice - buyingCost;
    }

    public abstract String getCategory();

    /** Night risk. riskFactor = 1 means a normal night. Returns how many units were lost. */
    public abstract int applyDailyRisk(double riskFactor, java.util.Random random);

    @Override
    public String toSaveLine() {
        return "ITEM|" + getClass().getSimpleName() + "|" + itemId + "|" + itemName + "|"
                + buyingCost + "|" + sellingPrice + "|" + marketPrice + "|" + listCost + "|" + stock;
    }

    @Override
    public String toString() {
        return itemName + " [" + getCategory() + "] stock=" + stock
                + " cost=Tk " + Math.round(buyingCost * 100) / 100.0
                + " price=Tk " + sellingPrice;
    }
}