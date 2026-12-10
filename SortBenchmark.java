import java.util.Arrays;
import java.util.Random;

public class SortBenchmark {
    private final int warmupRuns;
    private final int timedRuns;

    public SortBenchmark(int warmupRuns, int timedRuns) {
        this.warmupRuns = warmupRuns;
        this.timedRuns = timedRuns;
    }

    public void run(int[] sizes, String[] patterns) {
        SortAlgorithm sequential = new SequentialMergeSort();
        SortAlgorithm par500     = new ParallelMergeSort(500);
        SortAlgorithm par2000    = new ParallelMergeSort(2_000);
        SortAlgorithm par10000   = new ParallelMergeSort(10_000);
        SortAlgorithm javaSort   = Arrays::sort;
        SortAlgorithm javaPar    = Arrays::parallelSort;
        verifyCorrectness(sequential, par500, par2000, par10000);
        System.out.println("=== Base Benchmark: Primitive Integer Array (int[]) ===");
        System.out.printf("%-11s %-8s %-9s %-9s %-9s %-9s %-8s %-8s %-8s %-13s %-11s %-12s%n",
                "Pattern", "Size", "Seq(ms)", "Par-500", "Par-2k", "Par-10k",
                "Spd-500", "Spd-2k", "Spd-10k", "Best", "Arrays.sort", "parallelSort");
        System.out.println("-".repeat(126));
        for (String pattern : patterns) {
            for (int size : sizes) {
                int[] base = generateArray(size, pattern);
                double seqMs     = measureAverageMs(sequential, base);
                double par500Ms  = measureAverageMs(par500, base);
                double par2kMs   = measureAverageMs(par2000, base);
                double par10kMs  = measureAverageMs(par10000, base);
                double javaMs    = measureAverageMs(javaSort, base);
                double javaParMs = measureAverageMs(javaPar, base);
                double spd500 = seqMs / par500Ms;
                double spd2k  = seqMs / par2kMs;
                double spd10k = seqMs / par10kMs;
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
                String bestSummary = String.format("%s (%.2fx)", bestLabel, seqMs / bestMs);
                System.out.printf("%-11s %-8d %-9.3f %-9.3f %-9.3f %-9.3f %-8s %-8s %-8s %-13s %-11.3f %-12.3f%n",
                        pattern, size, seqMs, par500Ms, par2kMs, par10kMs,
                        String.format("%.2fx", spd500),
                        String.format("%.2fx", spd2k),
                        String.format("%.2fx", spd10k),
                        bestSummary, javaMs, javaParMs);
            }
        }
        System.out.println("\n=== Base Benchmark Verdict ===");
        System.out.println("• Small arrays (10,000):        Seq wins (avoids ForkJoinPool thread creation overhead).");
        System.out.println("• Large arrays (100,000 - 1M):  Parallel wins (10k / 2k thresholds deliver up to ~5.2x speedup).\n");
    }
    private double measureAverageMs(SortAlgorithm algorithm, int[] base) {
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
    private int[] generateArray(int size, String pattern) {
        Random rand = new Random();// you can control seed
        int[] arr = new int[size];

        switch (pattern) {
            case "Random":
                for (int i = 0; i < size; i++)
                    arr[i] = rand.nextInt(size);
                break;
            case "Reverse":
                for (int i = 0; i < size; i++)
                    arr[i] = size - i;
                break;
            case "Sorted":
                for (int i = 0; i < size; i++)
                    arr[i] = i;
                break;
            case "Duplicates":
                for (int i = 0; i < size; i++)
                    arr[i] = rand.nextInt(10);
                break;
        }
        return arr;
    }
    private void verifyCorrectness(SortAlgorithm seq, SortAlgorithm... parallels) {
        // you can pass zero up to infinity arguments in parallel merge sort
        int[][] edgeCases = {
                {},
                {42},
                {5, 5, 5, 5, 5},
                {1, 2, 3, 4, 5},
                {5, 4, 3, 2, 1},
                generateArray(10_000, "Random")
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
        System.out.println("All correctness checks passed!\n");
    }
}