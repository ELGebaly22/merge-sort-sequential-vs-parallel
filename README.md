# Parallel Merge Sort & Generic Object Benchmarking (Java Fork/Join)

A high-performance Java implementation and benchmarking suite comparing **Sequential Merge Sort** against **Parallel Merge Sort** built on Java's `ForkJoinPool` (`RecursiveAction`), alongside a **Generic Custom Object** sorting engine powered by custom `Comparator` chaining.

---

## 📋 Project Overview

1. **Base Implementation (`int[]` Primitive Arrays):**
   * Implements divide-and-conquer Merge Sort in both sequential and parallel modes.
   * Uses a configurable **`threshold`** cutoff to switch from parallel task-splitting (`fork`/`compute`/`join`) to sequential sorting, avoiding excessive thread-creation overhead on small subarrays.
   * Evaluates performance across **4 input patterns** (`Random`, `Reverse`, `Sorted`, `Duplicates`) and **3 dataset sizes** (`10,000`, `100,000`, `1,000,000`).

2. **Bonus Implementation (Generic Objects + Custom `Comparator`):**
   * Extends the parallel sorting architecture to generic object arrays (`T[]`) via `GenericSortAlgorithm<T>`, `GenericSequentialMergeSort<T>`, `GenericParallelMergeSort<T>`, and `GenericMergeSortTask<T>`.
   * Benchmarks real-world multi-criteria sorting on **`ComputeTask`** objects:
     * **Primary Key:** `priority` — **Descending** (`10` down to `1`, highest priority first).
     * **Tie-Breaker:** `durationMs` — **Ascending** (shortest execution time first).

3. **Automated Verification & Decision Engine:**
   * Runs automated correctness gates comparing all sequential and parallel outputs against `Arrays.sort()` across edge cases (`empty`, `single-element`, `duplicates`, `sorted`, `reverse`, and `random`).
   * Uses **JVM warm-up iterations** (`3` runs) followed by **timed runs** (`7` runs) using `System.nanoTime()` and fresh array clones (`base.clone()`) to eliminate JIT compilation bias.
   * Automatically identifies the fastest algorithm (`Seq` vs. `Par-500`, `Par-2k`, `Par-10k`) per workload and outputs an empirical verdict.

---

## 🗂️ Project Structure

```text
├── Main.java                        # Entry point & shared constants/helpers for CLI or GUI integration
├── SortGui.java                     # Swing GUI: input, benchmark table, merge visualization
├── ArrayGenerator.java              # Input generation: int[] patterns + ComputeTask[] for the bonus
│
├── # Base Primitive (int[]) Implementation
├── SortAlgorithm.java               # Interface: void sort(int[] array)
├── SequentialMergeSort.java         # Recursive Merge Sort & merge helper
├── ParallelMergeSort.java           # ForkJoin Merge Sort; inner MergeSortTask extends RecursiveAction
├── SortBenchmark.java               # Runs each algorithm, measures time, checks correctness & verdict
│
└── # Bonus Generic (T[] + Comparator) Implementation
    ├── ComputeTask.java             # Domain model (id, priority, durationMs)
    ├── GenericSortAlgorithm.java    # Generic interface for T[] sorting
    ├── GenericSequentialMergeSort.java
    ├── GenericParallelMergeSort.java # Inner generic MergeSortTask extends RecursiveAction
    └── GenericSortBenchmark.java    # Generic benchmark harness, auto-decision & sample output
```

---

## 🚀 How to Run

### Using an IDE (IntelliJ IDEA / Eclipse / VS Code)
1. Open the project folder.
2. Run `Main.java`.

### Using Terminal / Command Line
```bash
# Compile all source files
javac -d out *.java

# Run the full benchmark suite
java -cp out Main
```

---

## 📊 Key Findings & Performance Analysis

| Workload Size | Recommended Approach | Why? |
| :--- | :--- | :--- |
| **Small (`10,000` elements)** | **Sequential (`Seq`)** | Sorting takes `< 2.5 ms`. Spawning and coordinating `ForkJoinPool` tasks costs more time than the sort itself (`Speedup < 1.0x`). |
| **Large (`100,000 – 1,000,000` primitives)** | **Parallel (`Par-2k` / `Par-10k`)** | Work outweighs thread overhead, achieving up to **~5.2x speedup** over sequential execution and outperforming `Arrays.sort()` on random data. |
| **Heavy Objects (`500,000 ComputeTask`s)** | **Parallel (`Par-500`)** | Object reference handling and multi-field `Comparator` calls are CPU-intensive; finer task granularity (`threshold = 500`) yields up to **~5.6x speedup**. |

---

## 🔌 GUI Integration Guide

`Main.java` exposes clean static methods and constants so a UI layer (Swing / JavaFX) can integrate without modifying core sorting logic:

* `Main.runBaseBenchmark()` — Executes the primitive `int[]` benchmark.
* `Main.runBonusBenchmark()` — Executes the generic `ComputeTask` benchmark.
* `Main.getDefaultTaskComparator()` — Returns the standardized `Comparator<ComputeTask>` (`Priority DESC, Duration ASC`).
* `Main.DEFAULT_SIZES`, `Main.DEFAULT_PATTERNS`, `Main.DEFAULT_OBJECT_SIZES` — Shared benchmark parameters.

---

## 🖥️ GUI

`SortGui.java` (Swing, no extra dependencies): enter an array (or generate a random one), pick a parallel threshold, then **Sort & Benchmark** to see average times for Sequential, Parallel, `Arrays.sort` and `Arrays.parallelSort`, plus an animated step-through of every merge.

```bash
javac -d out *.java
java -cp out SortGui
```
