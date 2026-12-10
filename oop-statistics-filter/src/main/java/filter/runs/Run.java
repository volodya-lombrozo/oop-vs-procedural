package filter.runs;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.function.LongPredicate;
import java.util.stream.Collectors;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;

/**
 * One run of a program under its JMeter plan, as the files that the run left in the
 * directory of the program under the name of its mode: the window that the agent measured,
 * with the bytes that the program allocated in it, the samples that JMeter recorded, and,
 * for a probed run, the calls that every site made in the window.
 * A run is steady when a request costs its program the same at both ends of the window, and
 * the size of the responses is the sign of it that the samples hold: the drift of a run is
 * the largest change, in percent, among the labels of its samples, of the mean size of the
 * responses between the first and the last tenth of the window.
 */
public final class Run {

    private final Path dir;

    private final String mode;

    public Run(final Path dir, final String mode) {
        this.dir = dir;
        this.mode = mode;
    }

    public long requests() {
        final CSVRecord window = this.window();
        final long start = Long.parseLong(window.get("start"));
        final long stop = Long.parseLong(window.get("stop"));
        final long requests = this.records("jtl").stream()
            .mapToLong(sample -> Long.parseLong(sample.get("timeStamp")))
            .filter(stamp -> stamp >= start && stamp <= stop)
            .count();
        if (requests == 0) {
            throw new IllegalStateException(
                String.format("The program served no request inside the window of %s", this.file("jtl"))
            );
        }
        return requests;
    }

    public double drift() {
        final CSVRecord window = this.window();
        final long start = Long.parseLong(window.get("start"));
        final long stop = Long.parseLong(window.get("stop"));
        final double tenth = (stop - start) / 10.0;
        final Map<String, Double> early = this.sizes(stamp -> stamp >= start && stamp < start + tenth);
        final Map<String, Double> late = this.sizes(stamp -> stamp > stop - tenth && stamp <= stop);
        return early.entrySet().stream()
            .filter(size -> late.containsKey(size.getKey()))
            .mapToDouble(
                size -> {
                    final double after = late.get(size.getKey());
                    double change = 0.0;
                    if (after != size.getValue()) {
                        change = 100.0 * Math.abs(after - size.getValue()) / size.getValue();
                    }
                    return change;
                }
            )
            .max()
            .orElseThrow(
                () -> new IllegalStateException(
                    String.format(
                        "No label shows in both the first and the last tenth of the window of %s",
                        this.file("jtl")
                    )
                )
            );
    }

    public long bytes() {
        return Long.parseLong(this.window().get("bytes"));
    }

    public List<CSVRecord> sites() {
        return this.records("sites.csv");
    }

    private Map<String, Double> sizes(final LongPredicate inside) {
        return this.records("jtl").stream()
            .filter(sample -> inside.test(Long.parseLong(sample.get("timeStamp"))))
            .collect(
                Collectors.groupingBy(
                    sample -> sample.get("label"),
                    Collectors.averagingLong(sample -> Long.parseLong(sample.get("bytes")))
                )
            );
    }

    private CSVRecord window() {
        final List<CSVRecord> rows = this.records("window.csv");
        if (rows.size() != 1) {
            throw new IllegalStateException(
                String.format("The window %s holds %d rows instead of one", this.file("window.csv"), rows.size())
            );
        }
        return rows.get(0);
    }

    private List<CSVRecord> records(final String suffix) {
        try (Reader reader = Files.newBufferedReader(this.file(suffix), StandardCharsets.UTF_8);
            CSVParser parser = CSVFormat.RFC4180.withFirstRecordAsHeader().parse(reader)) {
            return parser.getRecords();
        } catch (final IOException ex) {
            throw new IllegalStateException(String.format("Cannot read %s", this.file(suffix)), ex);
        }
    }

    private Path file(final String suffix) {
        return this.dir.resolve(String.format("%s.%s", this.mode, suffix));
    }
}
