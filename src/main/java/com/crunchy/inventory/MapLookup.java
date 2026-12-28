package com.crunchy.inventory;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Version B: index items in a HashMap keyed by normalised name. Lookup is O(1) on average. */
public class MapLookup implements ItemLookup {
    private final Map<String, Item> byName = new HashMap<>();

    @Override
    public void add(Item item) {
        byName.putIfAbsent(NameKey.of(item.name()), item); // putIfAbsent => first one wins, like the list
    }

    @Override
    public Optional<Item> findByName(String name) {
        return Optional.ofNullable(byName.get(NameKey.of(name)));
    }

    @Override
    public int size() {
        return byName.size();
    }
}
