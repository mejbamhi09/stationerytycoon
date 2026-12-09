package com.stationerytycoon.exceptions;

/** Thrown when a selling price breaks the game rules. */
public class InvalidPriceException extends Exception {

    public InvalidPriceException(String message) {
        super(message);
    }
}