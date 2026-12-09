package com.stationerytycoon.game;

import java.util.ArrayList;
import java.util.Arrays;

/** Fixed game rules and text lists that are loaded ONE time when the class is first used. */
public final class GameConfig {

    public static final int TOTAL_DAYS = 25;
    public static final int MAX_STAFF = 6;
    public static final int BASE_CUSTOMERS = 28;   // customers on a day with 50 reputation
    public static final int BASE_CAPACITY = 20;    // customers the owner alone can serve
    public static final double RENT = 200;
    public static final double ELECTRICITY = 50;
    public static final int DEFAULT_ORDER = 10;    // used by "quick buy"

    public static final ArrayList<String> CUSTOMER_NAMES = new ArrayList<>();
    public static final ArrayList<String> GOOD_REVIEWS = new ArrayList<>();
    public static final ArrayList<String> BAD_REVIEWS = new ArrayList<>();

    // Static block: the name list and review sentences are built once, not for every customer.
    static {
        CUSTOMER_NAMES.addAll(Arrays.asList("Rahim", "Karim", "Nusrat", "Ayesha", "Sakib",
                "Mim", "Tania", "Rafi", "Sumaiya", "Tanvir", "Farhana", "Imran", "Nabila", "Arif"));
        GOOD_REVIEWS.addAll(Arrays.asList("Fair price and fast service!", "Everything I needed was here.",
                "Friendly shop, I will come again.", "Good quality stationery.", "Great deals today!"));
        BAD_REVIEWS.addAll(Arrays.asList("Too expensive for me.", "The shop was out of stock.",
                "Too crowded, I had to leave.", "I could not afford so many items."));
    }

    private GameConfig() {
    }
}