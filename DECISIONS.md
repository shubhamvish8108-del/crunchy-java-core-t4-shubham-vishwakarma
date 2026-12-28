# DECISIONS

## The feature
Find an item by name in the inventory. Names match ignoring case and surrounding spaces.

## The two implementations
- **A: `ListLookup`.** Items in an `ArrayList`, lookup scans from the start until it finds a match. O(n).
- **B: `MapLookup`.** Items in a `HashMap` keyed by the normalised name. O(1) on average.

## Method
`Benchmark.java`, using `System.nanoTime()`. 2,000 lookups per round (half hits, half misses), 5 warm-up
rounds discarded, 9 measured rounds, median reported. Data comes from `RecordGenerator` with a fixed seed.
Machine: **Windows 11 Pro, Intel Core i5-6200U @ 2.30 GHz, 8 GB RAM, Java 21.0.13.1 (Temurin)**.

## Results
| Records | Implementation | Build (ms, median) | Lookup (ns/op, median) |
|--------:|----------------|-------------------:|-----------------------:|
| 10 | ArrayList scan | 0.006 | 463 |
| 10 | HashMap | 0.003 | 281 |
| 1,000 | ArrayList scan | 0.237 | 3,255 |
| 1,000 | HashMap | 0.503 | 187 |
| 100,000 | ArrayList scan | 14.151 | 537,057 |
| 100,000 | HashMap | 47.103 | 202 |

## What ships
**HashMap** ships.

Measured reason: the list's lookup time grows with the number of records (463 ns at 10, 3,255 ns at 1,000,
537,057 ns at 100,000), while the map stays at roughly 200 to 280 ns at every size. At 100,000 records the map
is about 2,700 times faster per lookup. At 10 records both are fast and within a factor of two, so the choice
only matters once the inventory grows.

## When the other one would win
The ArrayList wins when the collection is built once and searched very rarely. At 100,000 records the map took
47.1 ms to build against 14.2 ms for the list, which is 33 ms extra. Each map lookup saves about 537 microseconds,
so the extra build cost is only paid back after roughly 61 lookups. A program that loads 100,000 records and
looks up fewer than about 60 of them would be faster with the plain list. (I did not measure memory, but a
HashMap also stores an entry object per item, so it is likely to use more.)

## Limits of this benchmark
- Misses scan the whole list and hits scan about half of it; real workloads with mostly-hits would favour the list a bit more.
- Name normalisation (`trim` + `toLowerCase`) runs on every lookup and costs the same for both, so it
  sets a floor that hides the difference at small sizes.
- One machine, one JVM run, so treat the numbers as indicative rather than exact.