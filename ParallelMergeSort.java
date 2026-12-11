import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.RecursiveAction;

public class ParallelMergeSort implements SortAlgorithm {

    private final int threshold;

    public ParallelMergeSort(int threshold) {
        this.threshold = threshold;
    }

    @Override
    public void sort(int[] arr) {
        if (arr == null || arr.length <= 1) {
            return;
        }
        try (ForkJoinPool forkJoinPool = new ForkJoinPool()) {
            forkJoinPool.invoke(new MergeSortTask(arr, 0, arr.length - 1, threshold));
        }
    }

    // Splits the range into two subtasks until it is at most `threshold` elements, then sorts it sequentially.
    static class MergeSortTask extends RecursiveAction {
        private final int[] arr;
        private final int low;
        private final int high;
        private final int threshold;

        MergeSortTask(int[] arr, int low, int high, int threshold) {
            this.arr = arr;
            this.low = low;
            this.high = high;
            this.threshold = threshold;
        }

        @Override
        protected void compute() {
            if (low >= high) return;
            if (high - low + 1 <= threshold) {
                SequentialMergeSort.sequentialMergeSort(arr, low, high);
                return;
            }
            int mid = low + (high - low) / 2;
            MergeSortTask left = new MergeSortTask(arr, low, mid, threshold);
            MergeSortTask right = new MergeSortTask(arr, mid + 1, high, threshold);
            left.fork();
            right.compute();
            left.join();
            SequentialMergeSort.merge(arr, low, mid, high);
        }
    }
}
