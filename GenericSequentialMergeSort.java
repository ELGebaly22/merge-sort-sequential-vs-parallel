import java.util.Arrays;
import java.util.Comparator;

public class GenericSequentialMergeSort<T> implements GenericSortAlgorithm<T> {

    @Override
    public void sort(T[] arr, Comparator<? super T> comparator) {
        if (arr == null || arr.length <= 1) {
            return;
        }
        sequentialMergeSort(arr, 0, arr.length - 1, comparator);
    }

    public static <T> void sequentialMergeSort(T[] arr, int left, int right, Comparator<? super T> comparator) {
        if (left < right) {
            int mid = left + (right - left) / 2;
            sequentialMergeSort(arr, left, mid, comparator);
            sequentialMergeSort(arr, mid + 1, right, comparator);
            merge(arr, left, mid, right, comparator);
            // comparator is argument here to compare between objects like while loop in merge method
        }
    }

    public static <T> void merge(T[] arr, int left, int mid, int right, Comparator<? super T> comparator) {
        T[] L = Arrays.copyOfRange(arr, left, mid + 1);
        T[] R = Arrays.copyOfRange(arr, mid + 1, right + 1);

        int i = 0, j = 0, k = left;

        while (i < L.length && j < R.length) {
            if (comparator.compare(L[i], R[j]) <= 0) {
                arr[k++] = L[i++];
            } else {
                arr[k++] = R[j++];
            }
        }

        while (i < L.length) {
            arr[k++] = L[i++];
        }

        while (j < R.length) {
            arr[k++] = R[j++];
        }
    }
}