package com.stationerytycoon.model;

/** Anything the shop must pay EVERY night (rent, salary, loan interest). */
public interface Payable {

    String getPayLabel();

    double getDailyAmount();
}