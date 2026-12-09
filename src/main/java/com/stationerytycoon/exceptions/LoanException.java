package com.stationerytycoon.exceptions;

/** Thrown when a bank loan rule is broken (second loan, wrong amount ...). */
public class LoanException extends Exception {

    public LoanException(String message) {
        super(message);
    }
}