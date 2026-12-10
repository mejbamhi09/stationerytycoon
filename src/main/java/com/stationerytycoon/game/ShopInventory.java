package com.stationerytycoon.game;

import com.stationerytycoon.model.DamageableItem;
import com.stationerytycoon.model.Item;
import com.stationerytycoon.model.PackagedItem;

import java.util.ArrayList;

/**
 * Holds all stationery items currently unlocked and sold in the player's shop.
 */
public class ShopInventory {

    private final ArrayList<Item> items = new ArrayList<>();

    public void loadStartingItems() {
        items.clear();
        items.add(new PackagedItem(1, "Ballpoint Pen", 6, 10, 10, 12, 60));
        items.add(new PackagedItem(2, "HB Pencil", 5, 8, 8, 10, 50));
        items.add(new DamageableItem(3, "Exercise Notebook", 22, 35, 35, 40, 35));
        items.add(new PackagedItem(4, "Eraser & Sharpener", 8, 15, 15, 18, 40));
        items.add(new DamageableItem(5, "A4 Paper Ream", 260, 350, 350, 380, 12));
        items.add(new DamageableItem(6, "Color Marker Set", 55, 85, 85, 95, 20));
    }

    public ArrayList<Item> getItems() {
        return items;
    }

    public void addItem(Item item) {
        if (item != null && searchItem(item.getItemId()) == null) {
            items.add(item);
        }
    }

    public boolean hasItem(int itemId) {
        return searchItem(itemId) != null;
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
        if (name == null) return null;
        String query = name.trim().toLowerCase();
        for (Item item : items) {
            if (item.getItemName().toLowerCase().contains(query)) {
                return item;
            }
        }
        return null;
    }
}