package sort;

import java.util.Arrays;
import java.util.concurrent.ForkJoinPool;

public final class MergeSorts {
    public static final int INSERTION_SORT_THRESHOLD = 47;

    private MergeSorts() {
    }

    public static void sequentialMergeSort(int[] array) {
        if (array.length < 2) {
            return;
        }
        int[] aux = array.clone();
        sortRange(aux, array, 0, array.length);
    }

    public static void parallelMergeSort(int[] array, ForkJoinPool pool, int threshold) {
        if (array.length < 2) {
            return;
        }
        int[] aux = array.clone();
        pool.invoke(new ParallelMergeSortTask(aux, array, 0, array.length, Math.max(2, threshold)));
    }

    public static void arraysSort(int[] array) {
        Arrays.sort(array);
    }

    public static void arraysParallelSort(int[] array) {
        Arrays.parallelSort(array);
    }

    static void sortRange(int[] src, int[] dest, int lo, int hi) {
        int length = hi - lo;
        if (length < INSERTION_SORT_THRESHOLD) {
            System.arraycopy(src, lo, dest, lo, length);
            insertionSort(dest, lo, hi);
            return;
        }

        int mid = (lo + hi) >>> 1;
        sortRange(dest, src, lo, mid);
        sortRange(dest, src, mid, hi);
        merge(src, dest, lo, mid, hi);
    }

    static void insertionSort(int[] array, int lo, int hi) {
        for (int i = lo + 1; i < hi; i++) {
            int value = array[i];
            int j = i - 1;
            while (j >= lo && array[j] > value) {
                array[j + 1] = array[j];
                j--;
            }
            array[j + 1] = value;
        }
    }

    static void merge(int[] src, int[] dest, int lo, int mid, int hi) {
        int left = lo;
        int right = mid;
        int index = lo;
        while (left < mid && right < hi) {
            if (src[left] <= src[right]) {
                dest[index++] = src[left++];
            } else {
                dest[index++] = src[right++];
            }
        }
        while (left < mid) {
            dest[index++] = src[left++];
        }
        while (right < hi) {
            dest[index++] = src[right++];
        }
    }
}
