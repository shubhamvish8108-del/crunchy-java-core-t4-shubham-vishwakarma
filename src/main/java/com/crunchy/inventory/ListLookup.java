package com.crunchy.inventory;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Version A (naive): keep items in an ArrayList and scan it. Lookup is O(n). */
public class ListLookup implements ItemLookup {
    // The key is computed once at add() time, so the scan only compares strings.
    // That keeps the comparison with MapLookup about the structure, not about extra work.
    private record Entry(String key, Item item) {}

    private final List<Entry> entries = new ArrayList<>();

    @Override
    public void add(Item item) {
        entries.add(new Entry(NameKey.of(item.name()), item));
    }

    @Override
    public Optional<Item> findByName(String name) {
        String key = NameKey.of(name);
        for (Entry e : entries) {
            if (e.key().equals(key)) {
                return Optional.of(e.item());
            }
        }
        return Optional.empty();
    }

    @Override
    public int size() {
        return entries.size();
    }
}
