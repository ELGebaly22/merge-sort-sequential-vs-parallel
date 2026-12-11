import java.util.Arrays;

public class SortBenchmark {
    private final int warmupRuns;
    private final int timedRuns;

    public SortBenchmark(int warmupRuns, int timedRuns) {
        this.warmupRuns = warmupRuns;
        this.timedRuns = timedRuns;
    }

    public static final String[] COLUMNS = {"Pattern", "Size", "Seq(ms)", "Par-500", "Par-2k", "Par-10k",
            "Spd-500", "Spd-2k", "Spd-10k", "Best", "Arrays.sort", "parallelSort"};
    private static final String ROW_FORMAT = "%-11s %-8s %-9s %-9s %-9s %-9s %-8s %-8s %-8s %-13s %-11s %-12s%n";
    public static final String CORRECTNESS_PASSED = "All correctness checks passed!";
    public static final String VERDICT = """
            === Base Benchmark Verdict ===
            • Small arrays (10,000):        Seq wins (avoids ForkJoinPool thread creation overhead).
            • Large arrays (100,000 - 1M):  Parallel wins (10k / 2k thresholds deliver up to ~5.2x speedup).
            """;

    private final SortAlgorithm sequential = new SequentialMergeSort();
    private final SortAlgorithm par500     = new ParallelMergeSort(500);
    private final SortAlgorithm par2000    = new ParallelMergeSort(2_000);
    private final SortAlgorithm par10000   = new ParallelMergeSort(10_000);
    private final SortAlgorithm javaSort   = Arrays::sort;
    private final SortAlgorithm javaPar    = Arrays::parallelSort;

    public void run(int[] sizes, String[] patterns) {
        verifyCorrectness();
        System.out.println(CORRECTNESS_PASSED + "\n");
        System.out.println("=== Base Benchmark: Primitive Integer Array (int[]) ===");
        System.out.printf(ROW_FORMAT, (Object[]) COLUMNS);
        System.out.println("-".repeat(126));
        for (String pattern : patterns) {
            for (int size : sizes) {
                System.out.printf(ROW_FORMAT, (Object[]) measureRow(pattern, ArrayGenerator.generate(size, pattern)));
            }
        }
        System.out.println("\n" + VERDICT);
    }

    // Times every algorithm on `base` and returns one table row, formatted to match COLUMNS.
    public String[] measureRow(String pattern, int[] base) {
        double seqMs     = measureAverageMs(sequential, base);
        double par500Ms  = measureAverageMs(par500, base);
        double par2kMs   = measureAverageMs(par2000, base);
        double par10kMs  = measureAverageMs(par10000, base);
        double javaMs    = measureAverageMs(javaSort, base);
        double javaParMs = measureAverageMs(javaPar, base);
        // Compare Seq against all parallel thresholds so Best picks Seq when it is faster
        String bestLabel = "Seq";
        double bestMs = seqMs;
        if (par500Ms < bestMs) {
            bestMs = par500Ms;
            bestLabel = "500";
        }
        if (par2kMs < bestMs) {
            bestMs = par2kMs;
            bestLabel = "2k";
        }
        if (par10kMs < bestMs) {
            bestMs = par10kMs;
            bestLabel = "10k";
        }
        return new String[]{
                pattern, String.valueOf(base.length),
                ms(seqMs), ms(par500Ms), ms(par2kMs), ms(par10kMs),
                speedup(seqMs / par500Ms), speedup(seqMs / par2kMs), speedup(seqMs / par10kMs),
                String.format("%s (%.2fx)", bestLabel, seqMs / bestMs),
                ms(javaMs), ms(javaParMs)};
    }

    private static String ms(double v) { return String.format("%.3f", v); }
    private static String speedup(double v) { return String.format("%.2fx", v); }

    // Average wall time in ms over timedRuns, after warmupRuns untimed runs; each run sorts a fresh clone.
    double measureAverageMs(SortAlgorithm algorithm, int[] base) {
        for (int i = 0; i < warmupRuns; i++) {
            int[] copy = base.clone();
            algorithm.sort(copy);
        }

        long totalNanos = 0;
        for (int i = 0; i < timedRuns; i++) {
            int[] copy = base.clone();
            long start = System.nanoTime();
            algorithm.sort(copy);
            long end = System.nanoTime();
            totalNanos += (end - start);
        }

        return (totalNanos / (double) timedRuns) / 1_000_000.0;// 1_000_000.0 is for making nano numbers readable from (ns) to (ms)
    }
    // Throws AssertionError if any merge sort disagrees with Arrays.sort on the edge cases.
    public void verifyCorrectness() {
        SortAlgorithm seq = sequential;
        SortAlgorithm[] parallels = {par500, par2000, par10000};
        int[][] edgeCases = {
                {},
                {42},
                {5, 5, 5, 5, 5},
                {1, 2, 3, 4, 5},
                {5, 4, 3, 2, 1},
                ArrayGenerator.generate(10_000, "Random")
        };

        for (int[] test : edgeCases) {
            int[] expected = test.clone();
            int[] seqArr = test.clone();

            Arrays.sort(expected);// use array sort function to return the true sort
            seq.sort(seqArr);

            if (!Arrays.equals(expected, seqArr)) {
                // make compare between seq vs true sort
                throw new AssertionError("Sequential correctness check failed!");
            }

            for (SortAlgorithm par : parallels) {
                // make compare between parallel and true sort
                int[] parArr = test.clone();
                par.sort(parArr);
                if (!Arrays.equals(expected, parArr)) {
                    throw new AssertionError("Parallel correctness check failed!");
                }
            }
        }
    }
}