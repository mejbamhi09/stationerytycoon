package com.stationerytycoon.exceptions;

/** Thrown when a save file is missing data or has damaged lines. */
public class CorruptSaveException extends Exception {

    public CorruptSaveException(String message) {
        super(message);
    }
}