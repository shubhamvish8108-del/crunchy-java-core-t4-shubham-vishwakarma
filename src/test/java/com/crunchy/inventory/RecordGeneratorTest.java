package com.crunchy.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RecordGeneratorTest {

    @Test
    void producesExactlyTheRequestedNumberOfRecords() {
        assertEquals(0, RecordGenerator.generate(0, 1L).size());
        assertEquals(10, RecordGenerator.generate(10, 1L).size());
        assertEquals(100_000, RecordGenerator.generate(100_000, 1L).size());
    }

    @Test
    void namesAreUnique() {
        Set<String> names = new HashSet<>();
        RecordGenerator.generate(100_000, 1L).forEach(i -> names.add(i.name()));

        assertEquals(100_000, names.size());
    }

    @Test
    void sameSeedGivesSameDataDifferentSeedGivesDifferentData() {
        List<Item> a = RecordGenerator.generate(100, 5L);
        List<Item> b = RecordGenerator.generate(100, 5L);
        List<Item> c = RecordGenerator.generate(100, 6L);

        assertEquals(a, b);
        assertNotEquals(a, c);
    }

    @Test
    void everyGeneratedRecordSurvivesTheCsvRoundTrip() throws Exception {
        for (Item item : RecordGenerator.generate(1_000, 3L)) {
            assertEquals(item, CsvCodec.decode(CsvCodec.encode(item), 1));
        }
    }

    @Test
    void negativeCountIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> RecordGenerator.generate(-1, 1L));
    }

    @Test
    void missingNamesNeverCollideWithGeneratedNames() {
        Set<String> names = new HashSet<>();
        RecordGenerator.generate(1_000, 1L).forEach(i -> names.add(i.name().toLowerCase()));

        for (int i = 0; i < 1_000; i++) {
            assertTrue(!names.contains(RecordGenerator.missingName(i).toLowerCase()));
        }
    }
}
