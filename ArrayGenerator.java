import java.util.Random;

// Builds benchmark inputs: int[] arrays for each input pattern, and ComputeTask[] for the generic benchmark.
public final class ArrayGenerator {
    private ArrayGenerator() {}

    public static int[] generate(int size, String pattern) {
        Random rand = new Random();
        int[] arr = new int[size];
        switch (pattern) {
            case "Random" -> { for (int i = 0; i < size; i++) arr[i] = rand.nextInt(size); }
            case "Reverse" -> { for (int i = 0; i < size; i++) arr[i] = size - i; }
            case "Sorted" -> { for (int i = 0; i < size; i++) arr[i] = i; }
            case "Duplicates" -> { for (int i = 0; i < size; i++) arr[i] = rand.nextInt(10); }
            default -> throw new IllegalArgumentException("Unknown pattern: " + pattern);
        }
        return arr;
    }

    // Fixed seed so every run benchmarks the same tasks.
    public static ComputeTask[] computeTasks(int count) {
        Random rand = new Random(42);
        ComputeTask[] tasks = new ComputeTask[count];
        for (int i = 0; i < count; i++) {
            int priority = 1 + rand.nextInt(10);
            int durationMs = 5 + rand.nextInt(500);
            tasks[i] = new ComputeTask(i + 1, priority, durationMs);
        }
        return tasks;
    }
}
