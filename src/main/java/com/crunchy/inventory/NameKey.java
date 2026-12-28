package com.crunchy.inventory;

import java.util.Locale;

/** One shared definition of "same name": trimmed, case-insensitive. Both lookups use it. */
final class NameKey {
    private NameKey() {}

    static String of(String name) {
        if (name == null) {
            throw new IllegalArgumentException("name must not be null");
        }
        return name.trim().toLowerCase(Locale.ROOT);
    }
}
