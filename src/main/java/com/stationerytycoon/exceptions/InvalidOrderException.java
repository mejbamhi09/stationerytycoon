package com.stationerytycoon.exceptions;

/** Thrown when a purchase, hiring or upgrade request is not allowed. */
public class InvalidOrderException extends Exception {

    public InvalidOrderException(String message) {
        super(message);
    }
}