import java.util.Comparator;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.RecursiveAction;

public class GenericParallelMergeSort<T> implements GenericSortAlgorithm<T> {
    private final int threshold;

    public GenericParallelMergeSort(int threshold) {
        this.threshold = threshold;
    }

    @Override
    public void sort(T[] arr, Comparator<? super T> comparator) {
        if (arr == null || arr.length <= 1) {
            return;
        }
        try (ForkJoinPool forkJoinPool = new ForkJoinPool()) {
            forkJoinPool.invoke(new MergeSortTask<>(arr, 0, arr.length - 1, threshold, comparator));
        }
    }

    // Generic counterpart of ParallelMergeSort.MergeSortTask, comparing elements with the given Comparator.
    static class MergeSortTask<T> extends RecursiveAction {
        private final T[] arr;
        private final int low;
        private final int high;
        private final int threshold;
        private final Comparator<? super T> comparator;

        MergeSortTask(T[] arr, int low, int high, int threshold, Comparator<? super T> comparator) {
            this.arr = arr;
            this.low = low;
            this.high = high;
            this.threshold = threshold;
            this.comparator = comparator;
        }

        @Override
        protected void compute() {
            if (low >= high) return;
            if (high - low + 1 <= threshold) {
                GenericSequentialMergeSort.sequentialMergeSort(arr, low, high, comparator);
                return;
            }
            int mid = low + (high - low) / 2;
            MergeSortTask<T> left = new MergeSortTask<>(arr, low, mid, threshold, comparator);
            MergeSortTask<T> right = new MergeSortTask<>(arr, mid + 1, high, threshold, comparator);
            left.fork();
            right.compute();
            left.join();
            GenericSequentialMergeSort.merge(arr, low, mid, high, comparator);
        }
    }
}
