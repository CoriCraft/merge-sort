package bench;

import data.DataDistribution;

public record BenchmarkSummaryRow(
    int dataSize,
    DataDistribution distribution,
    int threadCount,
    int threshold,
    double sequentialMs,
    double arraysSortMs,
    double arraysParallelSortMs,
    double parallelMs,
    double speedupVsSequential,
    double speedupVsArraysSort
) {
}
