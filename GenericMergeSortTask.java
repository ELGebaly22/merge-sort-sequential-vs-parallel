import java.util.Comparator;
import java.util.concurrent.RecursiveAction;

public class GenericMergeSortTask<T> extends RecursiveAction {
    private final T[] arr;
    private final int low;
    private final int high;
    private final int threshold;
    private final Comparator<? super T> comparator;

    public GenericMergeSortTask(T[] arr, int low, int high, int threshold, Comparator<? super T> comparator) {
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
        GenericMergeSortTask<T> left = new GenericMergeSortTask<>(arr, low, mid, threshold, comparator);
        GenericMergeSortTask<T> right = new GenericMergeSortTask<>(arr, mid + 1, high, threshold, comparator);
        left.fork();
        right.compute();
        left.join();
        GenericSequentialMergeSort.merge(arr, low, mid, high, comparator);
    }
}