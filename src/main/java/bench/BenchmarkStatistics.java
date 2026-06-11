package bench;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class BenchmarkStatistics {
    private BenchmarkStatistics() {
    }

    public static double trimmedMean(List<Double> values) {
        if (values.isEmpty()) {
            throw new IllegalArgumentException("values must not be empty");
        }
        List<Double> sorted = new ArrayList<>(values);
        Collections.sort(sorted);
        if (sorted.size() <= 2) {
            return sorted.stream().mapToDouble(Double::doubleValue).average().orElseThrow();
        }
        return sorted.subList(1, sorted.size() - 1).stream()
            .mapToDouble(Double::doubleValue)
            .average()
            .orElseThrow();
    }
}
