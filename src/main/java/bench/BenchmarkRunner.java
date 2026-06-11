package bench;

import data.DataDistribution;
import data.DataGenerator;
import sort.MergeSorts;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ForkJoinPool;
import java.util.stream.Collectors;

public final class BenchmarkRunner {
    private static final Path DEFAULT_OUTPUT = Path.of("benchmark_results.csv");
    private static final Path DEFAULT_SUMMARY_OUTPUT = Path.of("benchmark_summary.csv");
    private static final String SEQUENTIAL = "SequentialMergeSort";
    private static final String ARRAYS_SORT = "Arrays.sort";
    private static final String ARRAYS_PARALLEL_SORT = "Arrays.parallelSort";
    private static final String PARALLEL = "ParallelMergeSort(ForkJoin)";

    public static void main(String[] args) {
        BenchmarkConfig config = parseConfig(args);
        Path output = parseOutput(args);
        Path summaryOutput = parseSummaryOutput(args);
        System.out.println("Running correctness validation...");
        CorrectnessValidator.validate();
        System.out.println("Validation passed.");

        List<BenchmarkResult> results = runBenchmark(config);
        BenchmarkCsvWriter.write(output, results);
        BenchmarkSummaryWriter.write(summaryOutput, results);
        System.out.println("Wrote " + results.size() + " rows to " + output.toAbsolutePath());
        System.out.println("Wrote summary rows to " + summaryOutput.toAbsolutePath());
    }

    private static BenchmarkConfig parseConfig(String[] args) {
        BenchmarkConfig base = BenchmarkConfig.defaultConfig();
        for (String arg : args) {
            if ("--quick".equalsIgnoreCase(arg)) {
                base = BenchmarkConfig.quickConfig();
                break;
            }
        }

        List<Integer> dataSizes = base.dataSizes();
        List<Integer> threadCounts = base.threadCounts();
        List<Integer> thresholds = base.thresholds();
        List<DataDistribution> distributions = base.distributions();
        int warmupRounds = base.warmupRounds();
        int repetitions = base.repetitions();

        for (String arg : args) {
            if (arg.startsWith("--sizes=")) {
                dataSizes = parseIntegers(arg.substring("--sizes=".length()));
            } else if (arg.startsWith("--threads=")) {
                threadCounts = parseIntegers(arg.substring("--threads=".length()));
            } else if (arg.startsWith("--thresholds=")) {
                thresholds = parseIntegers(arg.substring("--thresholds=".length()));
            } else if (arg.startsWith("--distributions=")) {
                distributions = parseDistributions(arg.substring("--distributions=".length()));
            } else if (arg.startsWith("--warmup=")) {
                warmupRounds = Integer.parseInt(arg.substring("--warmup=".length()));
            } else if (arg.startsWith("--repetitions=")) {
                repetitions = Integer.parseInt(arg.substring("--repetitions=".length()));
            }
        }
        return new BenchmarkConfig(dataSizes, threadCounts, thresholds, distributions, warmupRounds, repetitions, base.baseSeed());
    }

    private static Path parseOutput(String[] args) {
        for (String arg : args) {
            if (arg.startsWith("--output=")) {
                return Path.of(arg.substring("--output=".length()));
            }
        }
        return DEFAULT_OUTPUT;
    }

    private static Path parseSummaryOutput(String[] args) {
        for (String arg : args) {
            if (arg.startsWith("--summary-output=")) {
                return Path.of(arg.substring("--summary-output=".length()));
            }
        }
        return DEFAULT_SUMMARY_OUTPUT;
    }

    private static List<Integer> parseIntegers(String value) {
        return java.util.Arrays.stream(value.split(","))
            .map(String::trim)
            .filter(token -> !token.isEmpty())
            .map(Integer::parseInt)
            .collect(Collectors.toList());
    }

    private static List<DataDistribution> parseDistributions(String value) {
        return java.util.Arrays.stream(value.split(","))
            .map(String::trim)
            .filter(token -> !token.isEmpty())
            .map(token -> DataDistribution.valueOf(token.toUpperCase()))
            .collect(Collectors.toList());
    }

    public static List<BenchmarkResult> runBenchmark(BenchmarkConfig config) {
        warmUp(config);

        List<BenchmarkResult> results = new ArrayList<>();
        Map<Integer, ForkJoinPool> pools = createPools(config.threadCounts());
        try {
            for (DataDistribution distribution : config.distributions()) {
                for (int dataSize : config.dataSizes()) {
                    long seed = config.baseSeed()
                        + 31L * dataSize
                        + 1_000_003L * distribution.ordinal();
                    int[] base = DataGenerator.generate(distribution, dataSize, seed);
                    results.add(timeSequential(base, distribution, dataSize, config.repetitions()));
                    results.add(timeArraysSort(base, distribution, dataSize, config.repetitions()));
                    results.add(timeArraysParallelSort(base, distribution, dataSize, config.repetitions()));

                    for (int threshold : config.thresholds()) {
                        for (int threadCount : config.threadCounts()) {
                            results.add(timeParallel(base, distribution, dataSize, threadCount, threshold, pools, config.repetitions()));
                        }
                    }
                }
            }
        } finally {
            for (ForkJoinPool pool : pools.values()) {
                pool.shutdown();
            }
        }

        return results;
    }

    private static void warmUp(BenchmarkConfig config) {
        int warmupSize = Math.min(100_000, config.dataSizes().stream().max(Integer::compareTo).orElse(100_000));
        int[] sample = DataGenerator.generate(DataDistribution.RANDOM, warmupSize, config.baseSeed() ^ 0x5EED_1234L);
        try (ForkJoinPool pool = new ForkJoinPool(Math.max(2, Math.min(4, Runtime.getRuntime().availableProcessors())))) {
            for (int round = 0; round < config.warmupRounds(); round++) {
                int[] sequential = sample.clone();
                MergeSorts.sequentialMergeSort(sequential);

                int[] arraysSort = sample.clone();
                MergeSorts.arraysSort(arraysSort);

                int[] arraysParallelSort = sample.clone();
                MergeSorts.arraysParallelSort(arraysParallelSort);

                int[] parallel = sample.clone();
                MergeSorts.parallelMergeSort(parallel, pool, 10_000);
            }
        }
    }

    private static Map<Integer, ForkJoinPool> createPools(List<Integer> threadCounts) {
        Map<Integer, ForkJoinPool> pools = new LinkedHashMap<>();
        for (int threadCount : threadCounts) {
            pools.put(threadCount, new ForkJoinPool(threadCount));
        }
        return pools;
    }

    private static BenchmarkResult timeSequential(int[] base, DataDistribution distribution, int dataSize, int repetitions) {
        return timeSingle(SEQUENTIAL, dataSize, distribution, 1, 0, repetitions, () -> {
            int[] copy = base.clone();
            MergeSorts.sequentialMergeSort(copy);
        });
    }

    private static BenchmarkResult timeArraysSort(int[] base, DataDistribution distribution, int dataSize, int repetitions) {
        return timeSingle(ARRAYS_SORT, dataSize, distribution, 1, 0, repetitions, () -> {
            int[] copy = base.clone();
            MergeSorts.arraysSort(copy);
        });
    }

    private static BenchmarkResult timeArraysParallelSort(int[] base, DataDistribution distribution, int dataSize, int repetitions) {
        int threadCount = ForkJoinPool.commonPool().getParallelism();
        return timeSingle(ARRAYS_PARALLEL_SORT, dataSize, distribution, threadCount, 0, repetitions, () -> {
            int[] copy = base.clone();
            MergeSorts.arraysParallelSort(copy);
        });
    }

    private static BenchmarkResult timeParallel(
        int[] base,
        DataDistribution distribution,
        int dataSize,
        int threadCount,
        int threshold,
        Map<Integer, ForkJoinPool> pools,
        int repetitions
    ) {
        ForkJoinPool pool = pools.get(threadCount);
        return timeSingle(PARALLEL, dataSize, distribution, threadCount, threshold, repetitions, () -> {
            int[] copy = base.clone();
            MergeSorts.parallelMergeSort(copy, pool, threshold);
        });
    }

    private static BenchmarkResult timeSingle(
        String algorithm,
        int dataSize,
        DataDistribution distribution,
        int threadCount,
        int threshold,
        int repetitions,
        Runnable task
    ) {
        List<Double> samples = new ArrayList<>();
        for (int repetition = 0; repetition < repetitions; repetition++) {
            forceGc();
            long started = System.nanoTime();
            task.run();
            long elapsedNanos = System.nanoTime() - started;
            samples.add(elapsedNanos / 1_000_000.0);
            forceGc();
        }
        double mean = BenchmarkStatistics.trimmedMean(samples);
        return new BenchmarkResult(algorithm, dataSize, distribution, threadCount, threshold, mean);
    }

    private static void forceGc() {
        System.gc();
        try {
            Thread.sleep(100L);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted during GC pacing", e);
        }
    }

}
