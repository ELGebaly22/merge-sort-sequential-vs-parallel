import java.util.concurrent.ForkJoinPool;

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
        MergeSortTask mergeSortTask = new MergeSortTask(arr , 0 , arr.length-1 , threshold);
        try (ForkJoinPool forkJoinPool = new ForkJoinPool()) {
            forkJoinPool.invoke(mergeSortTask);
        }
    }
}