package bench;

import data.DataDistribution;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class BenchmarkSummaryWriter {
    private static final String HEADER =
        "DataSize,Distribution,ThreadCount,Threshold,Sequential(ms),ArraysSort(ms),ArraysParallelSort(ms),Parallel(ms),SpeedupVsSequential,SpeedupVsArraysSort";

    private BenchmarkSummaryWriter() {
    }

    public static void write(Path path, List<BenchmarkResult> results) {
        List<BenchmarkSummaryRow> rows = summarize(results);
        try (var writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
            writer.write(HEADER);
            writer.newLine();
            for (BenchmarkSummaryRow row : rows) {
                writer.write(format(row));
                writer.newLine();
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to write benchmark summary CSV to " + path, e);
        }
    }

    public static List<BenchmarkSummaryRow> summarize(List<BenchmarkResult> results) {
        Map<BaseKey, Baselines> baselines = new LinkedHashMap<>();
        List<BenchmarkResult> parallelResults = new ArrayList<>();
        for (BenchmarkResult result : results) {
            switch (classify(result.algorithm())) {
                case SEQUENTIAL -> baselines.computeIfAbsent(baseKey(result), ignored -> new Baselines()).sequentialMs = result.executionTimeMs();
                case ARRAYS_SORT -> baselines.computeIfAbsent(baseKey(result), ignored -> new Baselines()).arraysSortMs = result.executionTimeMs();
                case ARRAYS_PARALLEL_SORT -> baselines.computeIfAbsent(baseKey(result), ignored -> new Baselines()).arraysParallelSortMs = result.executionTimeMs();
                case PARALLEL -> parallelResults.add(result);
            }
        }

        List<BenchmarkSummaryRow> rows = new ArrayList<>();
        for (BenchmarkResult parallel : parallelResults) {
            Baselines baseline = baselines.get(baseKey(parallel));
            if (baseline == null || !baseline.isComplete()) {
                continue;
            }
            rows.add(new BenchmarkSummaryRow(
                parallel.dataSize(),
                parallel.distribution(),
                parallel.threadCount(),
                parallel.threshold(),
                baseline.sequentialMs(),
                baseline.arraysSortMs(),
                baseline.arraysParallelSortMs(),
                parallel.executionTimeMs(),
                safeSpeedup(baseline.sequentialMs(), parallel.executionTimeMs()),
                safeSpeedup(baseline.arraysSortMs(), parallel.executionTimeMs())
            ));
        }

        rows.sort(Comparator
            .comparingInt(BenchmarkSummaryRow::dataSize)
            .thenComparing(BenchmarkSummaryRow::distribution)
            .thenComparingInt(BenchmarkSummaryRow::threshold)
            .thenComparingInt(BenchmarkSummaryRow::threadCount));
        return rows;
    }

    private static String format(BenchmarkSummaryRow row) {
        return String.format(
            Locale.US,
            "%d,%s,%d,%d,%.3f,%.3f,%.3f,%.3f,%.3f,%.3f",
            row.dataSize(),
            row.distribution().name(),
            row.threadCount(),
            row.threshold(),
            row.sequentialMs(),
            row.arraysSortMs(),
            row.arraysParallelSortMs(),
            row.parallelMs(),
            row.speedupVsSequential(),
            row.speedupVsArraysSort()
        );
    }

    private static double safeSpeedup(double baselineMs, double targetMs) {
        if (targetMs <= 0.0) {
            return Double.POSITIVE_INFINITY;
        }
        return baselineMs / targetMs;
    }

    private enum AlgorithmKind {
        SEQUENTIAL,
        ARRAYS_SORT,
        ARRAYS_PARALLEL_SORT,
        PARALLEL
    }

    private static BaseKey baseKey(BenchmarkResult result) {
        return new BaseKey(result.dataSize(), result.distribution());
    }

    private record BaseKey(int dataSize, DataDistribution distribution) {
    }

    private static final class Baselines {
        private Double sequentialMs;
        private Double arraysSortMs;
        private Double arraysParallelSortMs;

        boolean isComplete() {
            return sequentialMs != null
                && arraysSortMs != null
                && arraysParallelSortMs != null;
        }

        double sequentialMs() {
            return sequentialMs;
        }

        double arraysSortMs() {
            return arraysSortMs;
        }

        double arraysParallelSortMs() {
            return arraysParallelSortMs;
        }
    }

    private static AlgorithmKind classify(String algorithm) {
        return switch (algorithm) {
            case "SequentialMergeSort" -> AlgorithmKind.SEQUENTIAL;
            case "Arrays.sort" -> AlgorithmKind.ARRAYS_SORT;
            case "Arrays.parallelSort" -> AlgorithmKind.ARRAYS_PARALLEL_SORT;
            case "ParallelMergeSort(ForkJoin)" -> AlgorithmKind.PARALLEL;
            default -> throw new IllegalArgumentException("Unknown algorithm: " + algorithm);
        };
    }
}
