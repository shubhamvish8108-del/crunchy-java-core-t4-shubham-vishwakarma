package com.crunchy.inventory;

/** Thrown when something the user typed fails validation. The message is safe to show. */
public class InvalidInputException extends Exception {
    public InvalidInputException(String message) { super(message); }
}
