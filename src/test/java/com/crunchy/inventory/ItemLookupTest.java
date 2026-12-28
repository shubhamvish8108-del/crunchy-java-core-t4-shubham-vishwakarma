package com.crunchy.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Stream;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/** Every test runs against BOTH implementations, so they are held to exactly the same rules. */
class ItemLookupTest {

    static Stream<Arguments> implementations() {
        return Stream.of(
                Arguments.of(Named.<Supplier<ItemLookup>>of("ArrayList scan", ListLookup::new)),
                Arguments.of(Named.<Supplier<ItemLookup>>of("HashMap", MapLookup::new)));
    }

    private static Item item(String name, int qty) {
        return new Item(name, qty, "1.00");
    }

    // ---- normal behaviour ----

    @ParameterizedTest
    @MethodSource("implementations")
    void findsAnExistingItem(Supplier<ItemLookup> factory) {
        ItemLookup lookup = factory.get();
        lookup.add(item("Widget", 10));
        lookup.add(item("Cable", 5));

        Optional<Item> found = lookup.findByName("Cable");

        assertTrue(found.isPresent());
        assertEquals(5, found.get().quantity());
        assertEquals(2, lookup.size());
    }

    @ParameterizedTest
    @MethodSource("implementations")
    void returnsEmptyForAMissingItem(Supplier<ItemLookup> factory) {
        ItemLookup lookup = factory.get();
        lookup.add(item("Widget", 10));

        assertTrue(lookup.findByName("Gadget").isEmpty());
    }

    // ---- edge cases ----

    @ParameterizedTest
    @MethodSource("implementations")
    void edgeCase1_emptyLookupFindsNothing(Supplier<ItemLookup> factory) {
        ItemLookup lookup = factory.get();

        assertEquals(0, lookup.size());
        assertTrue(lookup.findByName("anything").isEmpty());
    }

    @ParameterizedTest
    @MethodSource("implementations")
    void edgeCase2_matchIgnoresCaseAndSurroundingSpaces(Supplier<ItemLookup> factory) {
        ItemLookup lookup = factory.get();
        lookup.add(item("Cable, USB-C", 7));

        assertEquals(7, lookup.findByName("  cable, usb-c  ").orElseThrow().quantity());
        assertEquals(7, lookup.findByName("CABLE, USB-C").orElseThrow().quantity());
    }

    @ParameterizedTest
    @MethodSource("implementations")
    void edgeCase3_duplicateNameFirstOneWins(Supplier<ItemLookup> factory) {
        ItemLookup lookup = factory.get();
        lookup.add(item("Widget", 1));
        lookup.add(item("widget", 2));

        assertEquals(1, lookup.findByName("WIDGET").orElseThrow().quantity());
    }

    @ParameterizedTest
    @MethodSource("implementations")
    void edgeCase4_nullNameIsRejected(Supplier<ItemLookup> factory) {
        ItemLookup lookup = factory.get();

        assertThrows(IllegalArgumentException.class, () -> lookup.findByName(null));
    }

    @ParameterizedTest
    @MethodSource("implementations")
    void edgeCase5_blankNameFindsNothing(Supplier<ItemLookup> factory) {
        ItemLookup lookup = factory.get();
        lookup.add(item("Widget", 1));

        assertTrue(lookup.findByName("").isEmpty());
        assertTrue(lookup.findByName("   ").isEmpty());
    }

    @ParameterizedTest
    @MethodSource("implementations")
    void edgeCase6_namePartlyMatchingIsNotAMatch(Supplier<ItemLookup> factory) {
        ItemLookup lookup = factory.get();
        lookup.add(item("Widget", 1));

        assertFalse(lookup.findByName("Widge").isPresent());
        assertFalse(lookup.findByName("Widgets").isPresent());
    }

    // ---- the two implementations must agree on a large generated data set ----

    @ParameterizedTest
    @MethodSource("implementations")
    void everyGeneratedItemIsFoundAndMissingOnesAreNot(Supplier<ItemLookup> factory) {
        List<Item> records = RecordGenerator.generate(1_000, 7L);
        ItemLookup lookup = factory.get();
        records.forEach(lookup::add);

        assertEquals(1_000, lookup.size());
        for (Item expected : records) {
            assertEquals(expected, lookup.findByName(expected.name()).orElseThrow());
        }
        for (int i = 0; i < 50; i++) {
            assertTrue(lookup.findByName(RecordGenerator.missingName(i)).isEmpty());
        }
    }
}
