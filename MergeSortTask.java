import java.util.concurrent.RecursiveAction;

public class MergeSortTask extends RecursiveAction {
    private final int[] arr;
    private final int low;
    private final int high;
    private final int threshold;

    public MergeSortTask(int[] arr, int low, int high, int threshold) {
        this.arr = arr;
        this.low = low;
        this.high = high;
        this.threshold = threshold;
    }

    @Override
    protected void compute() {
        if (low >= high) return;
        if (high - low + 1 <= threshold) {
            SequentialMergeSort.sequentialMergeSort(arr , low , high);
            return;
        }
        int mid = low + (high - low) / 2;
        MergeSortTask left = new MergeSortTask(arr , low , mid , threshold);
        MergeSortTask right = new MergeSortTask(arr , mid+1 , high , threshold);
        left.fork();
        right.compute();
        left.join();
        SequentialMergeSort.merge(arr , low , mid , high);
    }
}
