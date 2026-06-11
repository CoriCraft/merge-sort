package sort;

import java.util.concurrent.RecursiveAction;

final class ParallelMergeSortTask extends RecursiveAction {
    private final int[] src;
    private final int[] dest;
    private final int lo;
    private final int hi;
    private final int threshold;

    ParallelMergeSortTask(int[] src, int[] dest, int lo, int hi, int threshold) {
        this.src = src;
        this.dest = dest;
        this.lo = lo;
        this.hi = hi;
        this.threshold = threshold;
    }

    @Override
    protected void compute() {
        int length = hi - lo;
        if (length <= threshold) {
            MergeSorts.sortRange(src, dest, lo, hi);
            return;
        }

        int mid = (lo + hi) >>> 1;
        invokeAll(
            new ParallelMergeSortTask(dest, src, lo, mid, threshold),
            new ParallelMergeSortTask(dest, src, mid, hi, threshold)
        );
        MergeSorts.merge(src, dest, lo, mid, hi);
    }
}
