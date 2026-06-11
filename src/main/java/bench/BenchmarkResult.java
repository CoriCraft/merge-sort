package bench;

import data.DataDistribution;

public record BenchmarkResult(
    String algorithm,
    int dataSize,
    DataDistribution distribution,
    int threadCount,
    int threshold,
    double executionTimeMs
) {
}
