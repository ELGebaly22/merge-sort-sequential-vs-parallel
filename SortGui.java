import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

// Swing front-end: enter an array, sort + benchmark it, and step through every merge.
public class SortGui extends JFrame {
    private static final int MAX_VISUAL = 300; // ponytail: bars get unreadable past this, visualizer only shows the first N

    record Step(int[] snapshot, int left, int mid, int right) {}

    private final JTextArea input = new JTextArea(3, 60);
    private final JSpinner threshold = new JSpinner(new SpinnerNumberModel(2_000, 1, 1_000_000, 100));
    private final JTextArea output = new JTextArea(3, 60);
    private final DefaultTableModel results = new DefaultTableModel(SortBenchmark.COLUMNS, 0);
    private final JTextArea log = new JTextArea(4, 60);
    private final BarPanel bars = new BarPanel();
    private final JLabel stepLabel = new JLabel("Sort an array to see the merges.");
    private final JSlider stepSlider = new JSlider(0, 0, 0);
    private final JSlider speed = new JSlider(1, 60, 10);
    private final Timer timer = new Timer(100, e -> advance());
    private List<Step> steps = List.of();
    private int[] original = new int[0];

    public SortGui() {
        super("Merge Sort: Sequential vs Parallel");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        input.setLineWrap(true);
        output.setLineWrap(true);
        output.setEditable(false);
        log.setEditable(false);
        log.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        input.setText("38, 27, 43, 3, 9, 82, 10, 55, 1, 70, 21, 64, 5, 90, 14, 33");

        JButton random = new JButton("Random");
        JSpinner randomSize = new JSpinner(new SpinnerNumberModel(50, 1, 5_000_000, 10));
        random.addActionListener(e -> {
            Random r = new Random();
            int n = (int) randomSize.getValue();
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < n; i++) sb.append(i == 0 ? "" : ", ").append(r.nextInt(1000));
            input.setText(sb.toString());
        });
        JButton run = new JButton("Sort & Benchmark");
        JButton full = new JButton("Run full benchmark");
        run.addActionListener(e -> runSort(run, full));
        full.addActionListener(e -> runFullBenchmark(run, full));

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT));
        controls.add(new JLabel("Random size:"));
        controls.add(randomSize);
        controls.add(random);
        controls.add(new JLabel("Visualizer threshold:"));
        controls.add(threshold);
        controls.add(run);
        controls.add(full);

        JPanel top = new JPanel(new BorderLayout());
        top.setBorder(BorderFactory.createTitledBorder("Input array (comma or space separated integers)"));
        top.add(new JScrollPane(input), BorderLayout.CENTER);
        top.add(controls, BorderLayout.SOUTH);

        JPanel bench = new JPanel(new BorderLayout());
        bench.setBorder(BorderFactory.createTitledBorder(
                "Benchmark (" + Main.WARMUP_RUNS + " warm-up + " + Main.TIMED_RUNS + " timed runs each)"));
        JTable table = new JTable(results);
        table.setPreferredScrollableViewportSize(new Dimension(400, 120));
        bench.add(new JScrollPane(table), BorderLayout.CENTER);
        JPanel out = new JPanel(new GridLayout(1, 2));
        JScrollPane logPane = new JScrollPane(log);
        logPane.setBorder(BorderFactory.createTitledBorder("Benchmark log"));
        JScrollPane outPane = new JScrollPane(output);
        outPane.setBorder(BorderFactory.createTitledBorder("Sorted output"));
        out.add(logPane);
        out.add(outPane);
        bench.add(out, BorderLayout.SOUTH);

        JButton play = new JButton("Play / Pause");
        play.addActionListener(e -> { if (timer.isRunning()) timer.stop(); else start(); });
        JButton prev = new JButton("< Step");
        prev.addActionListener(e -> stepSlider.setValue(stepSlider.getValue() - 1));
        JButton next = new JButton("Step >");
        next.addActionListener(e -> stepSlider.setValue(stepSlider.getValue() + 1));
        stepSlider.addChangeListener(e -> showStep(stepSlider.getValue()));
        speed.addChangeListener(e -> timer.setDelay(1000 / speed.getValue()));

        JPanel vizControls = new JPanel(new FlowLayout(FlowLayout.LEFT));
        vizControls.add(prev);
        vizControls.add(play);
        vizControls.add(next);
        vizControls.add(new JLabel("Speed:"));
        vizControls.add(speed);
        JPanel vizBottom = new JPanel(new BorderLayout());
        vizBottom.add(stepSlider, BorderLayout.NORTH);
        vizBottom.add(stepLabel, BorderLayout.CENTER);
        vizBottom.add(vizControls, BorderLayout.SOUTH);

        JPanel viz = new JPanel(new BorderLayout());
        viz.setBorder(BorderFactory.createTitledBorder(
                "Merge visualization  (blue = left half, orange = right half, green = merged result)"));
        viz.add(bars, BorderLayout.CENTER);
        viz.add(vizBottom, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, bench, viz);
        split.setResizeWeight(0.3);
        add(top, BorderLayout.NORTH);
        add(split, BorderLayout.CENTER);
        setSize(1100, 850);
        setLocationRelativeTo(null);
    }

    // Benchmarks the user's array (one "Custom" row, same columns as SortBenchmark) and loads the visualizer.
    private void runSort(JButton... buttons) {
        int[] arr;
        try {
            arr = parse(input.getText());
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Invalid number: " + ex.getMessage(), "Input error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (arr.length == 0) {
            JOptionPane.showMessageDialog(this, "Enter at least one integer.", "Input error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        int th = (int) threshold.getValue();
        setBusy(true, buttons);
        output.setText("Running...");
        timer.stop();

        new SwingWorker<String[], Void>() {
            int[] sorted;
            List<Step> recorded;
            int[] visualBase;

            @Override
            protected String[] doInBackground() {
                SortBenchmark bench = new SortBenchmark(Main.WARMUP_RUNS, Main.TIMED_RUNS);
                bench.verifyCorrectness();
                String[] row = bench.measureRow("Custom", arr);

                sorted = arr.clone();
                new ParallelMergeSort(th).sort(sorted);
                int[] expected = arr.clone();
                Arrays.sort(expected);
                if (!Arrays.equals(sorted, expected)) throw new IllegalStateException("Parallel sort output is wrong");

                visualBase = Arrays.copyOf(arr, Math.min(arr.length, MAX_VISUAL));
                recorded = new ArrayList<>();
                record(visualBase.clone(), 0, visualBase.length - 1, recorded);
                return row;
            }

            @Override
            protected void done() {
                setBusy(false, buttons);
                try {
                    results.addRow(get());
                } catch (Exception ex) {
                    log.setText("Error: " + ex.getCause());
                    output.setText("");
                    return;
                }
                log.setText(SortBenchmark.CORRECTNESS_PASSED + "\nCustom input: " + arr.length + " elements.");
                output.setText(sorted.length > 10_000
                        ? Arrays.toString(Arrays.copyOf(sorted, 10_000)) + " ... (" + sorted.length + " elements, first 10,000 shown)"
                        : Arrays.toString(sorted));
                original = visualBase;
                steps = recorded;
                stepSlider.setMaximum(steps.size());
                stepSlider.setValue(0);
                showStep(0);
                if (!steps.isEmpty()) start();
            }
        }.execute();
    }

    // Same run as the console's Main.runBaseBenchmark(): every pattern x size, rows appear as they finish.
    private void runFullBenchmark(JButton... buttons) {
        setBusy(true, buttons);
        results.setRowCount(0);
        log.setText("Running full benchmark (" + Main.DEFAULT_PATTERNS.length * Main.DEFAULT_SIZES.length + " rows, this takes a while)...");

        new SwingWorker<Void, String[]>() {
            @Override
            protected Void doInBackground() {
                SortBenchmark bench = new SortBenchmark(Main.WARMUP_RUNS, Main.TIMED_RUNS);
                bench.verifyCorrectness();
                for (String pattern : Main.DEFAULT_PATTERNS)
                    for (int size : Main.DEFAULT_SIZES)
                        publish(bench.measureRow(pattern, ArrayGenerator.generate(size, pattern)));
                return null;
            }

            @Override
            protected void process(List<String[]> rows) {
                rows.forEach(results::addRow);
            }

            @Override
            protected void done() {
                setBusy(false, buttons);
                try {
                    get();
                    log.setText(SortBenchmark.CORRECTNESS_PASSED + "\n\n" + SortBenchmark.VERDICT);
                } catch (Exception ex) {
                    log.setText("Error: " + ex.getCause());
                }
            }
        }.execute();
    }

    private static void setBusy(boolean busy, JButton... buttons) {
        for (JButton b : buttons) b.setEnabled(!busy);
    }

    private static int[] parse(String text) {
        String t = text.trim();
        if (t.isEmpty()) return new int[0];
        return Arrays.stream(t.split("[\\s,;]+")).mapToInt(Integer::parseInt).toArray();
    }

    // Same recursion as SequentialMergeSort, snapshotting the array after every merge.
    static void record(int[] arr, int left, int right, List<Step> out) {
        if (left >= right) return;
        int mid = left + (right - left) / 2;
        record(arr, left, mid, out);
        record(arr, mid + 1, right, out);
        int[] before = arr.clone();
        SequentialMergeSort.merge(arr, left, mid, right);
        out.add(new Step(before, left, mid, right));
        out.add(new Step(arr.clone(), left, -1, right));
    }

    private void start() {
        if (stepSlider.getValue() >= steps.size()) stepSlider.setValue(0);
        timer.start();
    }

    private void advance() {
        if (stepSlider.getValue() >= steps.size()) timer.stop();
        else stepSlider.setValue(stepSlider.getValue() + 1);
    }

    // Slider value 0 = original array; value k = steps[k-1].
    private void showStep(int k) {
        if (k == 0 || steps.isEmpty()) {
            bars.show(original, -1, -1, -1);
            stepLabel.setText(steps.isEmpty() ? "Nothing to merge." : "Initial array (" + original.length + " elements"
                    + (original.length == MAX_VISUAL ? ", first " + MAX_VISUAL + " of input shown" : "") + ")");
            return;
        }
        Step s = steps.get(k - 1);
        bars.show(s.snapshot(), s.left(), s.mid(), s.right());
        int merge = (k + 1) / 2, total = steps.size() / 2;
        int size = s.right() - s.left() + 1;
        String where = size > (int) threshold.getValue() ? "parallel task (ForkJoin)" : "sequential (below threshold)";
        stepLabel.setText(s.mid() >= 0
                ? String.format("Merge %d/%d: about to merge [%d..%d] with [%d..%d]  -  %s", merge, total, s.left(), s.mid(), s.mid() + 1, s.right(), where)
                : String.format("Merge %d/%d: merged [%d..%d] (%d elements)%s", merge, total, s.left(), s.right(), size,
                    k == steps.size() ? "  -  DONE, array sorted" : ""));
    }

    static class BarPanel extends JPanel {
        private int[] data = new int[0];
        private int left = -1, mid = -1, right = -1;

        BarPanel() { setPreferredSize(new Dimension(1000, 350)); setBackground(Color.WHITE); }

        void show(int[] data, int left, int mid, int right) {
            this.data = data; this.left = left; this.mid = mid; this.right = right;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (data.length == 0) return;
            int min = Arrays.stream(data).min().getAsInt(), max = Arrays.stream(data).max().getAsInt();
            double range = Math.max(1, (long) max - min);
            int w = getWidth(), h = getHeight() - 20;
            double barW = (double) w / data.length;
            boolean labels = barW >= 22;
            for (int i = 0; i < data.length; i++) {
                int bh = (int) ((data[i] - min) / range * (h - 20)) + 8;
                int x = (int) (i * barW), bw = Math.max(1, (int) ((i + 1) * barW) - x - (barW > 3 ? 1 : 0));
                Color c = Color.LIGHT_GRAY;
                if (i >= left && i <= right) {
                    if (mid < 0) c = new Color(76, 175, 80);
                    else c = i <= mid ? new Color(66, 133, 244) : new Color(255, 152, 0);
                }
                g.setColor(c);
                g.fillRect(x, h - bh, bw, bh);
                if (labels) {
                    g.setColor(Color.DARK_GRAY);
                    String v = String.valueOf(data[i]);
                    g.drawString(v, x + (bw - g.getFontMetrics().stringWidth(v)) / 2, h - bh - 3);
                }
            }
        }
    }

    public static void main(String[] args) {
        if (args.length > 0 && args[0].equals("--selftest")) {
            int[] a = {5, -2, 9, 1, 5, 0};
            List<Step> s = new ArrayList<>();
            record(a, 0, a.length - 1, s);
            assert Arrays.equals(s.get(s.size() - 1).snapshot(), new int[]{-2, 0, 1, 5, 5, 9});
            assert s.size() == 2 * (a.length - 1); // n-1 merges, before+after each
            assert Arrays.equals(parse(" 3, 1;2  4 "), new int[]{3, 1, 2, 4});
            System.out.println("selftest ok");
            return;
        }
        SwingUtilities.invokeLater(() -> new SortGui().setVisible(true));
    }
}
