package com.crunchy.inventory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.function.Supplier;

/**
 * Hand-written micro-benchmark (System.nanoTime). How it works, step by step:
 *  1. Generate N records and a fixed list of QUERIES names: half exist (hits), half don't (misses).
 *  2. Build the lookup several times and keep the MEDIAN build time.
 *  3. WARM UP: run the whole query workload a few times and throw the timings away, so the JIT
 *     compiler has optimised the code before we measure.
 *  4. MEASURE: run the workload ROUNDS times, time each round, convert to ns per lookup,
 *     and keep the MEDIAN (one slow round caused by GC or the OS cannot skew it).
 *  5. Every lookup result is folded into a checksum that is stored in a static field, so the JIT cannot
 *     delete the work as "unused". Both implementations must produce the same checksum.
 *
 * Run:  java -cp target/classes com.crunchy.inventory.Benchmark [--core]
 */
public final class Benchmark {
    private static final long SEED = 42L;
    private static final int QUERIES = 2_000;
    private static final int WARMUP_ROUNDS = 5;
    private static final int MEASURED_ROUNDS = 9;
    private static final int BUILD_RUNS = 7;

    /** Written after every run so the JIT cannot treat lookups as dead code. */
    static volatile long sink;

    private record Result(double buildMs, double lookupNs, long checksum) {}

    public static void main(String[] args) throws IOException {
        boolean core = Arrays.asList(args).contains("--core");
        int[] sizes = core ? new int[] {10, 100_000} : new int[] {10, 1_000, 100_000};

        StringBuilder md = new StringBuilder();
        md.append("| Records | Implementation | Build (ms, median) | Lookup (ns/op, median) |\n");
        md.append("|--------:|----------------|-------------------:|-----------------------:|\n");

        for (int n : sizes) {
            List<Item> records = RecordGenerator.generate(n, SEED);
            String[] queries = buildQueries(records);

            Result list = measure(ListLookup::new, records, queries);
            Result map = measure(MapLookup::new, records, queries);
            if (list.checksum() != map.checksum()) {
                throw new IllegalStateException("Implementations disagree at n=" + n + ": "
                        + list.checksum() + " vs " + map.checksum());
            }
            md.append(row(n, "ArrayList scan", list));
            md.append(row(n, "HashMap", map));
            System.out.printf(Locale.ROOT, "n=%,d done (list %.0f ns/op, map %.0f ns/op)%n",
                    n, list.lookupNs(), map.lookupNs());
        }

        System.out.println();
        System.out.println(md);
        Path out = Path.of("results", "timings.md");
        Files.createDirectories(out.getParent());
        Files.writeString(out, md.toString(), StandardCharsets.UTF_8);
        System.out.println("Table saved to " + out);
    }

    private static String row(int n, String impl, Result r) {
        return String.format(Locale.ROOT, "| %,d | %s | %.3f | %,.0f |%n", n, impl, r.buildMs(), r.lookupNs());
    }

    /** Even positions are hits (random existing name), odd positions are misses. Same array for both implementations. */
    private static String[] buildQueries(List<Item> records) {
        Random random = new Random(SEED + 1);
        String[] q = new String[QUERIES];
        for (int i = 0; i < QUERIES; i++) {
            q[i] = (i % 2 == 0 && !records.isEmpty())
                    ? records.get(random.nextInt(records.size())).name()
                    : RecordGenerator.missingName(i);
        }
        return q;
    }

    private static Result measure(Supplier<ItemLookup> factory, List<Item> records, String[] queries) {
        // Build time
        double[] builds = new double[BUILD_RUNS];
        ItemLookup lookup = null;
        for (int i = 0; i < BUILD_RUNS; i++) {
            long t0 = System.nanoTime();
            ItemLookup candidate = factory.get();
            for (Item item : records) {
                candidate.add(item);
            }
            builds[i] = (System.nanoTime() - t0) / 1e6;
            lookup = candidate;
        }

        // Warm-up (results discarded)
        long checksum = 0;
        for (int r = 0; r < WARMUP_ROUNDS; r++) {
            checksum = runQueries(lookup, queries);
        }

        // Measured rounds
        double[] perOp = new double[MEASURED_ROUNDS];
        for (int r = 0; r < MEASURED_ROUNDS; r++) {
            long t0 = System.nanoTime();
            checksum = runQueries(lookup, queries);
            perOp[r] = (double) (System.nanoTime() - t0) / queries.length;
        }
        sink = checksum;
        return new Result(median(builds), median(perOp), checksum);
    }

    private static long runQueries(ItemLookup lookup, String[] queries) {
        long sum = 0;
        for (String q : queries) {
            sum += lookup.findByName(q).map(Item::quantity).orElse(-1);
        }
        return sum;
    }

    private static double median(double[] values) {
        double[] copy = values.clone();
        Arrays.sort(copy);
        return copy[copy.length / 2];
    }
}
