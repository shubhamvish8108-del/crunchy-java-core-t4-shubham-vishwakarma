package com.crunchy.inventory;

import java.util.regex.Pattern;

/** All user-input checks live here. Each throws InvalidInputException with a friendly message. */
public final class Validators {
    private static final Pattern QTY = Pattern.compile("\\d{1,7}");
    private static final Pattern PRICE = Pattern.compile("\\d{1,9}(\\.\\d{1,2})?");

    private Validators() {}

    public static String name(String raw) throws InvalidInputException {
        if (raw == null) throw new InvalidInputException("No input received.");
        String s = raw.trim();
        if (s.isEmpty()) throw new InvalidInputException("Name cannot be empty.");
        if (s.length() > 100) throw new InvalidInputException("Name is too long (max 100 characters).");
        for (int i = 0; i < s.length(); i++) {
            if (Character.isISOControl(s.charAt(i))) {
                throw new InvalidInputException("Name contains invalid control characters.");
            }
        }
        return s;
    }

    public static int quantity(String raw) throws InvalidInputException {
        String s = raw == null ? "" : raw.trim();
        if (s.isEmpty()) throw new InvalidInputException("Quantity cannot be empty.");
        if (!QTY.matcher(s).matches()) {
            throw new InvalidInputException("Quantity must be a whole number from 0 to 9999999 (no letters, signs or decimals).");
        }
        return Integer.parseInt(s);
    }

    /** Returns the price normalised to exactly two decimals, e.g. "5" -> "5.00". */
    public static String price(String raw) throws InvalidInputException {
        String s = raw == null ? "" : raw.trim();
        if (s.isEmpty()) throw new InvalidInputException("Price cannot be empty.");
        if (!PRICE.matcher(s).matches()) {
            throw new InvalidInputException("Price must look like 12 or 12.50 (positive, at most 2 decimals, no symbols).");
        }
        return new java.math.BigDecimal(s).setScale(2).toPlainString();
    }

    public static int menuChoice(String raw, int min, int max) throws InvalidInputException {
        String s = raw == null ? "" : raw.trim();
        if (!s.matches("\\d{1,3}")) {
            throw new InvalidInputException("Please enter a number between " + min + " and " + max + ".");
        }
        int n = Integer.parseInt(s);
        if (n < min || n > max) {
            throw new InvalidInputException("Please enter a number between " + min + " and " + max + ".");
        }
        return n;
    }
}
