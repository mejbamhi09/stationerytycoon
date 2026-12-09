package com.stationerytycoon.model;

/** Anything that can be written as ONE line of the save file. */
public interface Saveable {

    String toSaveLine();
}