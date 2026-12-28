# Inventory: finding items fast (Task 4, data-structure capstone)

A small Java 21 inventory app (CSV persistence, validated input, custom exceptions, from Task 3)
extended with one new feature: **find an item by name**. The feature is implemented twice with
different data structures, benchmarked at 10 / 1,000 / 100,000 records, and the winner ships.
The reasoning and numbers are in [DECISIONS.md](DECISIONS.md).

| Version | Class | Structure | Lookup cost |
|---------|-------|-----------|-------------|
| A (naive) | `ListLookup` | `ArrayList` + linear scan | O(n) |
| B (ships) | `MapLookup` | `HashMap` keyed by normalised name | O(1) average |

Both implement `ItemLookup` and follow the same rules: names match ignoring case and surrounding spaces,
the first item added wins on duplicates, and `null` is rejected.

## Requirements
Java 21 and Maven 3.9+. No libraries except JUnit 5 (tests only).

## Run it
```bash
mvn test                                              # JUnit 5 tests (report: target/surefire-reports)
mvn -q compile exec:java -Dexec.mainClass=com.crunchy.inventory.Main              # the app
mvn -q compile exec:java -Dexec.mainClass=com.crunchy.inventory.Benchmark         # the benchmark
mvn -q compile exec:java -Dexec.mainClass=com.crunchy.inventory.Benchmark -Dexec.args="--core"   # only 10 and 100,000
```
The benchmark prints a Markdown table and saves it to `results/timings.md`.

## Project layout
```
src/main/java/com/crunchy/inventory/
  ItemLookup.java      interface for the new feature
  ListLookup.java      version A: ArrayList scan
  MapLookup.java       version B: HashMap
  NameKey.java         the one shared definition of "same name"
  RecordGenerator.java reproducible test data (seeded)
  Benchmark.java       hand-written nanoTime benchmark (warm-up, median of rounds)
  Main.java            the CLI app (add / list / remove / find / quit)
  Item, CsvCodec, InventoryStore, Validators, *Exception   Task 3 code
src/test/java/...      JUnit 5 tests
DECISIONS.md           which structure ships, and why
results/timings.md     generated timing table
inventory.csv          sample data
```

## How the benchmark works
1. Generate N records and 2,000 query names (half exist, half do not).
2. Build each structure 7 times and keep the median build time.
3. Warm up the JVM by running the full query workload 5 times and discarding the timings.
4. Measure 9 rounds of the workload and keep the median nanoseconds per lookup.
5. Add every result into a checksum stored in a static field so the JIT cannot skip the work.
   Both structures must produce the same checksum or the run fails.

## App data format
`inventory.csv`, one item per line: `name,quantity,price`. Names containing commas or quotes are quoted
and inner quotes are doubled. Corrupt lines are skipped with a warning and the original file is backed up.
Saves go to a temp file and are moved into place atomically.
