import java.util.Comparator;

public class Main {
    public static final int WARMUP_RUNS = 3;// just for try
    public static final int TIMED_RUNS = 7;// to calc avg
    public static final int[] DEFAULT_SIZES = {10_000, 100_000, 1_000_000};
    public static final String[] DEFAULT_PATTERNS = {"Random", "Reverse", "Sorted", "Duplicates"};// sorted and duplicated and empty is bonus
    public static final int[] DEFAULT_OBJECT_SIZES = {10_000, 100_000, 500_000};
    public static void main(String[] args) {
        runBaseBenchmark();
        runObjectBenchmark();
    }
    public static void runBaseBenchmark() {
        SortBenchmark benchmark = new SortBenchmark(WARMUP_RUNS, TIMED_RUNS);
        benchmark.run(DEFAULT_SIZES, DEFAULT_PATTERNS);
    }

    //  Run generic custom objects (ComputeTask + Comparator) benchmark
    public static void runObjectBenchmark() {
        GenericSortBenchmark genericBenchmark = new GenericSortBenchmark(WARMUP_RUNS, TIMED_RUNS);
        genericBenchmark.run(DEFAULT_OBJECT_SIZES);
    }

    // Default comparator: highest priority first, tie-broken by shortest execution duration
    public static Comparator<ComputeTask> getDefaultTaskComparator() {
        return Comparator
                .comparingInt(ComputeTask::getPriority).reversed()// Sort in descending order (highest priority first) instead of ascending
                .thenComparingInt(ComputeTask::getDurationMs);
    }
}