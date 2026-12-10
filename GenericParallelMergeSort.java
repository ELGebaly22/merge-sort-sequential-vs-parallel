import java.util.Comparator;
import java.util.concurrent.ForkJoinPool;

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
        GenericMergeSortTask<T> task = new GenericMergeSortTask<>(arr, 0, arr.length - 1, threshold, comparator);
        try (ForkJoinPool forkJoinPool = new ForkJoinPool()) {
            forkJoinPool.invoke(task);
        }
    }
}