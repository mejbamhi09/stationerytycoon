package com.stationerytycoon.exceptions;

/** Thrown when the player tries to spend more money than the shop has. */
public class InsufficientMoneyException extends Exception {

    public InsufficientMoneyException(String message) {
        super(message);
    }
}