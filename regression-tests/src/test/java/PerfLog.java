import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.OptionalLong;

/**
 * Times an action and keeps every measurement in  logs/perf.csv , one line
 * per measurement: when, which version, what was measured, milliseconds.
 * Open the file in Excel for your graphs. It is never overwritten: delete it
 * yourself if you want to start again.
 *
 *     long ms = PerfLog.time(() -> todo.add("One more"));
 *     PerfLog.record("add with 200 todos", ms);
 *
 * One measurement is not a result. Run a performance test at least five times
 * on each version, on the same laptop, and compare the medians.
 */
public final class PerfLog {

    private static final Path FILE = Path.of("logs", "perf.csv");

    private PerfLog() {
    }

    /** Run the action and return how long it took, in milliseconds. */
    public static long time(Runnable action) {
        long start = System.nanoTime();
        action.run();
        return (System.nanoTime() - start) / 1_000_000;
    }

    /** Add one measurement for the version under test to logs/perf.csv. */
    public static void record(String what, long millis) {
        try {
            Files.createDirectories(FILE.getParent());
            if (!Files.exists(FILE)) {
                Files.writeString(FILE, "time,version,measurement,ms\n");
            }
            String line = LocalDateTime.now().withNano(0) + "," + BaseTest.VERSION + ","
                    + what.replace(",", ";") + "," + millis + "\n";
            Files.writeString(FILE, line, StandardOpenOption.APPEND);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * The median of all earlier measurements with this name for one version,
     * read back from logs/perf.csv; empty if there are none yet. Use it to
     * compare v2 with the v1 baseline:
     *     PerfLog.median("v1", "add with 200 todos")
     */
    public static OptionalLong median(String version, String what) {
        if (!Files.exists(FILE)) {
            return OptionalLong.empty();
        }
        try {
            List<Long> values = new ArrayList<>();
            String name = what.replace(",", ";");
            for (String line : Files.readAllLines(FILE)) {
                String[] f = line.split(",");
                if (f.length == 4 && f[1].equals(version) && f[2].equals(name)) {
                    values.add(Long.parseLong(f[3].trim()));
                }
            }
            if (values.isEmpty()) {
                return OptionalLong.empty();
            }
            Collections.sort(values);
            return OptionalLong.of(values.get(values.size() / 2));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
