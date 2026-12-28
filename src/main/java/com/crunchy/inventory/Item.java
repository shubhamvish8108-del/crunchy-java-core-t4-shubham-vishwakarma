package com.crunchy.inventory;

public record Item(String name, int quantity, String price) {
    // price is kept as a validated "12.34" string to avoid floating-point surprises
}
