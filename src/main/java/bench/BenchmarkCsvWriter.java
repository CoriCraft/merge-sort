package bench;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

public final class BenchmarkCsvWriter {
    private static final String HEADER =
        "Algorithm,DataSize,Distribution,ThreadCount,Threshold,ExecutionTime(ms)";

    private BenchmarkCsvWriter() {
    }

    public static void write(Path path, List<BenchmarkResult> results) {
        try (var writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
            writer.write(HEADER);
            writer.newLine();
            for (BenchmarkResult result : results) {
                writer.write(format(result));
                writer.newLine();
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to write benchmark CSV to " + path, e);
        }
    }

    private static String format(BenchmarkResult result) {
        return String.format(
            Locale.US,
            "%s,%d,%s,%d,%d,%.3f",
            result.algorithm(),
            result.dataSize(),
            result.distribution().name(),
            result.threadCount(),
            result.threshold(),
            result.executionTimeMs()
        );
    }
}
