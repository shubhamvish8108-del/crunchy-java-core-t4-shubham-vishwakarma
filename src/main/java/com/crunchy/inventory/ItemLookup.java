package com.crunchy.inventory;

import java.util.Optional;

/**
 * The new feature: find an item by name.
 * Rules (identical for every implementation):
 *  - names match ignoring case and surrounding whitespace
 *  - if the same name is added twice, the FIRST one added wins
 *  - findByName(null) throws IllegalArgumentException; a blank name simply finds nothing
 */
public interface ItemLookup {
    void add(Item item);

    Optional<Item> findByName(String name);

    int size();
}
