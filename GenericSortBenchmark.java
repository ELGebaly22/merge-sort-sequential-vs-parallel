import java.util.Arrays;
import java.util.Comparator;
import java.util.Random;

public class GenericSortBenchmark {
    private final int warmupRuns;
    private final int timedRuns;

    public GenericSortBenchmark(int warmupRuns, int timedRuns) {
        this.warmupRuns = warmupRuns;
        this.timedRuns = timedRuns;
    }

    public void run(int[] sizes) {
        GenericSortAlgorithm<ComputeTask> sequential = new GenericSequentialMergeSort<>();
        GenericSortAlgorithm<ComputeTask> par500     = new GenericParallelMergeSort<>(500);
        GenericSortAlgorithm<ComputeTask> par2000    = new GenericParallelMergeSort<>(2_000);
        GenericSortAlgorithm<ComputeTask> par10000   = new GenericParallelMergeSort<>(10_000);
        Comparator<ComputeTask> byPriorityThenDuration = Comparator
                .comparingInt(ComputeTask::getPriority).reversed()
                .thenComparingInt(ComputeTask::getDurationMs);

        GenericSortAlgorithm<ComputeTask> javaSort = (arr, cmp) -> Arrays.sort(arr, cmp);
        GenericSortAlgorithm<ComputeTask> javaPar  = (arr, cmp) -> Arrays.parallelSort(arr, cmp);

        verifyCorrectness(sequential, byPriorityThenDuration, par500, par2000, par10000);
        System.out.println("\n=== Bonus Benchmark: Custom Objects (ComputeTask sorted by Priority Desc, Duration Asc) ===");
        System.out.printf("%-10s %-10s %-10s %-10s %-10s %-9s %-9s %-9s %-16s %-12s %-12s%n",
                "Size", "Seq(ms)", "Par-500", "Par-2k", "Par-10k",
                "Spd-500", "Spd-2k", "Spd-10k", "Winner", "Arrays.sort", "parallelSort");
        System.out.println("-".repeat(122));
        int smallestSize = sizes[0];
        String smallestWinner = "Seq";
        double smallestSeqMs = 0, smallestBestParMs = 0;

        int largestSize = sizes[sizes.length - 1];
        String largestWinnerName = "Par-2k";
        GenericSortAlgorithm<ComputeTask> largestWinnerAlgo = par2000;
        double largestSeqMs = 0, largestBestMs = 0;

        for (int idx = 0; idx < sizes.length; idx++) {
            int size = sizes[idx];
            ComputeTask[] base = generateTasks(size);

            double seqMs     = measureAverageMs(sequential, base, byPriorityThenDuration);
            double par500Ms  = measureAverageMs(par500, base, byPriorityThenDuration);
            double par2kMs   = measureAverageMs(par2000, base, byPriorityThenDuration);
            double par10kMs  = measureAverageMs(par10000, base, byPriorityThenDuration);
            double javaMs    = measureAverageMs(javaSort, base, byPriorityThenDuration);
            double javaParMs = measureAverageMs(javaPar, base, byPriorityThenDuration);

            // Pick the fastest algorithm among Sequential and all Parallel thresholds
            String bestName = "Seq";
            double bestMs = seqMs;
            GenericSortAlgorithm<ComputeTask> bestAlgo = sequential;

            if (par500Ms < bestMs) {
                bestMs = par500Ms;
                bestName = "Par-500";
                bestAlgo = par500;
            }
            if (par2kMs < bestMs) {
                bestMs = par2kMs;
                bestName = "Par-2k";
                bestAlgo = par2000;
            }
            if (par10kMs < bestMs) {
                bestMs = par10kMs;
                bestName = "Par-10k";
                bestAlgo = par10000;
            }

            String winnerLabel = String.format("%s (%.2fx)", bestName, seqMs / bestMs);

            System.out.printf("%-10d %-10.3f %-10.3f %-10.3f %-10.3f %-9s %-9s %-9s %-16s %-12.3f %-12.3f%n",
                    size, seqMs, par500Ms, par2kMs, par10kMs,
                    String.format("%.2fx", seqMs / par500Ms),
                    String.format("%.2fx", seqMs / par2kMs),
                    String.format("%.2fx", seqMs / par10kMs),
                    winnerLabel, javaMs, javaParMs);

            if (idx == 0) {
                smallestSize = size;
                smallestWinner = bestName;
                smallestSeqMs = seqMs;
                smallestBestParMs = Math.min(par500Ms, Math.min(par2kMs, par10kMs));
            }
            if (idx == sizes.length - 1) {
                largestSize = size;
                largestWinnerName = bestName;
                largestWinnerAlgo = bestAlgo;
                largestSeqMs = seqMs;
                largestBestMs = bestMs;
            }
        }
        System.out.println("\n=== Auto-Decision Summary (Based on Actual Run) ===");
        System.out.printf("1. Small Data (%d tasks):   Winner = %s (Seq: %.3f ms vs Best Parallel: %.3f ms)%n",
                smallestSize, smallestWinner, smallestSeqMs, smallestBestParMs);
        System.out.printf("2. Large Data (%d tasks):  Winner = %s (%.3f ms vs Seq: %.3f ms -> %.2fx faster)%n",
                largestSize, largestWinnerName, largestBestMs, largestSeqMs, largestSeqMs / largestBestMs);
        System.out.println("3. Verdict: Use Sequential for small inputs, and " + largestWinnerName + " for large workloads.");
        ComputeTask[] sample = generateTasks(100_000);
        largestWinnerAlgo.sort(sample, byPriorityThenDuration);

        System.out.println("\nSample Top 3 Tasks (from 100,000 tasks sorted by winner: " + largestWinnerName + "):");
        for (int i = 0; i < 3; i++) {
            System.out.println("  " + sample[i]);
        }
    }
    private double measureAverageMs(GenericSortAlgorithm<ComputeTask> algorithm, ComputeTask[] base, Comparator<ComputeTask> cmp) {
        for (int i = 0; i < warmupRuns; i++) {
            ComputeTask[] copy = base.clone();
            algorithm.sort(copy, cmp);
        }

        long totalNanos = 0;
        for (int i = 0; i < timedRuns; i++) {
            ComputeTask[] copy = base.clone();
            long start = System.nanoTime();
            algorithm.sort(copy, cmp);
            long end = System.nanoTime();
            totalNanos += (end - start);
        }

        return (totalNanos / (double) timedRuns) / 1_000_000.0;
    }

    private ComputeTask[] generateTasks(int count) {
        Random rand = new Random(42);
        ComputeTask[] tasks = new ComputeTask[count];
        for (int i = 0; i < count; i++) {
            int priority = 1 + rand.nextInt(10);
            int durationMs = 5 + rand.nextInt(500);
            tasks[i] = new ComputeTask(i + 1, priority, durationMs);
        }
        return tasks;
    }

    @SafeVarargs
    private void verifyCorrectness(GenericSortAlgorithm<ComputeTask> seq, Comparator<ComputeTask> cmp,
                                   GenericSortAlgorithm<ComputeTask>... parallels) {
        ComputeTask[] test = generateTasks(5_000);
        ComputeTask[] expected = test.clone();
        ComputeTask[] seqArr = test.clone();

        Arrays.sort(expected, cmp);
        seq.sort(seqArr, cmp);

        if (!Arrays.equals(expected, seqArr)) {
            throw new AssertionError("Generic Sequential correctness check failed!");
        }

        for (GenericSortAlgorithm<ComputeTask> par : parallels) {
            ComputeTask[] parArr = test.clone();
            par.sort(parArr, cmp);
            if (!Arrays.equals(expected, parArr)) {
                throw new AssertionError("Generic Parallel correctness check failed!");
            }
        }
        System.out.println("Generic Custom Object correctness checks passed!");
    }
}