package com.stationerytycoon.model;

/** Why a customer left without buying (or without buying everything). */
public enum LostReason {

    PRICE("price too high"),
    STOCK("out of stock"),
    BUSY("shop too busy"),
    BUDGET("not enough budget");

    private final String text;

    LostReason(String text) {
        this.text = text;
    }

    public String getText() {
        return text;
    }
}