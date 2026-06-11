package data;

import java.util.SplittableRandom;

public final class DataGenerator {
    private static final int NEARLY_SORTED_SWAP_RATIO = 100;

    private DataGenerator() {
    }

    public static int[] generate(DataDistribution distribution, int size, long seed) {
        return switch (distribution) {
            case RANDOM -> random(size, seed);
            case NEARLY_SORTED -> nearlySorted(size, seed);
            case REVERSED -> reversed(size);
        };
    }

    public static int[] random(int size, long seed) {
        SplittableRandom random = new SplittableRandom(seed);
        int[] array = new int[size];
        for (int i = 0; i < size; i++) {
            array[i] = random.nextInt();
        }
        return array;
    }

    public static int[] nearlySorted(int size, long seed) {
        int[] array = sorted(size);
        if (size < 2) {
            return array;
        }
        SplittableRandom random = new SplittableRandom(seed);
        int swaps = Math.max(1, size / NEARLY_SORTED_SWAP_RATIO);
        for (int i = 0; i < swaps; i++) {
            int first = random.nextInt(size);
            int second = random.nextInt(size);
            int tmp = array[first];
            array[first] = array[second];
            array[second] = tmp;
        }
        return array;
    }

    public static int[] reversed(int size) {
        int[] array = new int[size];
        for (int i = 0; i < size; i++) {
            array[i] = size - 1 - i;
        }
        return array;
    }

    public static int[] sorted(int size) {
        int[] array = new int[size];
        for (int i = 0; i < size; i++) {
            array[i] = i;
        }
        return array;
    }
}
