package bench;

import data.DataDistribution;

import java.util.List;

public record BenchmarkConfig(
    List<Integer> dataSizes,
    List<Integer> threadCounts,
    List<Integer> thresholds,
    List<DataDistribution> distributions,
    int warmupRounds,
    int repetitions,
    long baseSeed
) {
    public static BenchmarkConfig defaultConfig() {
        return new BenchmarkConfig(
            List.of(10_000, 100_000, 1_000_000, 10_000_000, 50_000_000),
            List.of(1, 2, 4, 8, 16),
            List.of(1_000, 10_000, 50_000, 100_000),
            List.of(DataDistribution.RANDOM, DataDistribution.NEARLY_SORTED, DataDistribution.REVERSED),
            7,
            5,
            0x51_6A_7A_5EL
        );
    }

    public static BenchmarkConfig quickConfig() {
        return new BenchmarkConfig(
            List.of(10_000, 100_000),
            List.of(1, 2, 4),
            List.of(1_000, 10_000),
            List.of(DataDistribution.RANDOM, DataDistribution.NEARLY_SORTED, DataDistribution.REVERSED),
            5,
            5,
            0x51_6A_7A_5EL
        );
    }
}
