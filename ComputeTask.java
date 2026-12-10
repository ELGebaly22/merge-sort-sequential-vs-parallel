public class ComputeTask {
    // task class or parallel processing task (bonus) custom object
    private final int id;
    private final int priority;    // priority from 1 to 10
    private final int durationMs;  // duration of task in ms

    public ComputeTask(int id, int priority, int durationMs) {
        this.id = id;
        this.priority = priority;
        this.durationMs = durationMs;
    }

    public int getId() {
        return id;
    }
    public int getPriority() {
        return priority;
    }
    public int getDurationMs() {
        return durationMs;
    }

    @Override
    public String toString() {
        return String.format("ComputeTask{id=%d, priority=%d, durationMs=%d}", id, priority, durationMs);
    }
}