package com.crunchy.inventory;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/** Produces reproducible test data: same count + same seed = same records. Names are unique. */
public final class RecordGenerator {
    private RecordGenerator() {}

    public static List<Item> generate(int count, long seed) {
        if (count < 0) {
            throw new IllegalArgumentException("count must be >= 0");
        }
        Random random = new Random(seed);
        List<Item> items = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            String name = String.format(Locale.ROOT, "Item-%06d-%04x", i, random.nextInt(0x10000));
            int quantity = random.nextInt(5_000);
            int cents = random.nextInt(1_000_000);
            String price = String.format(Locale.ROOT, "%d.%02d", cents / 100, cents % 100);
            items.add(new Item(name, quantity, price));
        }
        return items;
    }

    /** Names guaranteed NOT to exist in generate(): used for lookups that must miss. */
    public static String missingName(int i) {
        return String.format(Locale.ROOT, "Missing-%06d", i);
    }
}
