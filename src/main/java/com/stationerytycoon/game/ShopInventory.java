package com.stationerytycoon.game;

import com.stationerytycoon.model.DamageableItem;
import com.stationerytycoon.model.Item;
import com.stationerytycoon.model.PackagedItem;

import java.util.ArrayList;

/** The list of items the shop sells. */
public class ShopInventory {

    private final ArrayList<Item> items = new ArrayList<>();

    /** Fills the shelves of a brand-new shop: 4 packaged + 4 damageable items. */
    public void loadStartingItems() {
        items.clear();
        items.add(new PackagedItem("Notebook", 35, 60, 40));
        items.add(new PackagedItem("Pen", 4, 10, 80));
        items.add(new PackagedItem("Pencil", 3, 8, 60));
        items.add(new PackagedItem("Eraser", 2, 7, 40));
        items.add(new DamageableItem("Geometry Box", 70, 120, 15));
        items.add(new DamageableItem("Art Paper", 8, 15, 50));
        items.add(new DamageableItem("Marker", 17, 30, 30));
        items.add(new DamageableItem("Glue", 12, 25, 25));
    }

    public ArrayList<Item> getItems() {
        return items;
    }

    public void addItem(Item item) {
        if (item != null) {
            items.add(item);
        }
    }

    public Item searchItem(int itemId) {
        for (Item item : items) {
            if (item.getItemId() == itemId) {
                return item;
            }
        }
        return null;
    }

    public Item searchItem(String name) {
        for (Item item : items) {
            if (item.getItemName().equalsIgnoreCase(name)) {
                return item;
            }
        }
        return null;
    }

    public double calculateInventoryValue() {
        double total = 0;
        for (Item item : items) {
            total += item.getBuyingCost() * item.getStock();
        }
        return total;
    }

    public int getTotalStock() {
        int total = 0;
        for (Item item : items) {
            total += item.getStock();
        }
        return total;
    }
}