package com.crunchy.inventory;

/** Thrown when stored data cannot be understood (bad line, bad encoding, bad number). */
public class CorruptDataException extends Exception {
    public CorruptDataException(String message) { super(message); }
}
