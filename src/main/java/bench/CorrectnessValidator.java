package bench;

import data.DataDistribution;
import data.DataGenerator;
import sort.MergeSorts;

import java.util.Arrays;
import java.util.concurrent.ForkJoinPool;

public final class CorrectnessValidator {
    private CorrectnessValidator() {
    }

    public static void validate() {
        validateSamples(8, 10_000, 0x3A5F_1234_5678_9ABCL);
    }

    public static void validateSamples(int samples, int size, long seedBase) {
        try (ForkJoinPool pool = new ForkJoinPool(Math.min(4, Runtime.getRuntime().availableProcessors()))) {
            for (int sample = 0; sample < samples; sample++) {
                int[] source = DataGenerator.generate(DataDistribution.RANDOM, size, seedBase + sample);
                int[] expected = source.clone();
                Arrays.sort(expected);

                int[] sequential = source.clone();
                MergeSorts.sequentialMergeSort(sequential);
                assertSortedEquals(expected, sequential, "Sequential Merge Sort", sample);

                int[] parallel = source.clone();
                MergeSorts.parallelMergeSort(parallel, pool, 10_000);
                assertSortedEquals(expected, parallel, "Parallel Merge Sort", sample);

                int[] arraysSort = source.clone();
                MergeSorts.arraysSort(arraysSort);
                assertSortedEquals(expected, arraysSort, "Arrays.sort", sample);

                int[] arraysParallelSort = source.clone();
                MergeSorts.arraysParallelSort(arraysParallelSort);
                assertSortedEquals(expected, arraysParallelSort, "Arrays.parallelSort", sample);
            }
        }
    }

    private static void assertSortedEquals(int[] expected, int[] actual, String algorithm, int sample) {
        if (!Arrays.equals(expected, actual)) {
            throw new IllegalStateException(
                algorithm + " failed correctness validation on sample " + sample
            );
        }
    }
}
