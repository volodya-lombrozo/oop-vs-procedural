package filter.runs;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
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
 * The calls and the bytes of a window are divided by the requests that the program served in
 * it, and a request that failed costs its program something else than the plan asks for, so a
 * run refuses to count the requests of a window where JMeter marks any sample as failed.
 * A sample that failed before the window or after it, while the program warmed up or stopped,
 * does no harm, since nothing of the window is divided by it.
 * The script run.sh in cost-of-oop, which makes a run, fails it for a failed sample inside
 * the window as soon as every request of the window has ended, so this part of the rule
 * changes here and there together; a window without any sample is refused only here.
 * A run is steady when a request costs its program the same at both ends of the window, and
 * the size of the responses is the sign of it that the samples hold. One pass through the
 * plan receives the mean size of the responses under each label, added up over the labels,
 * and the drift of a run is the change of this sum, in percent, between the first and the
 * second half of the window, over the labels that show in both halves.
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
        final List<CSVRecord> samples = this.records("jtl").stream()
            .filter(sample -> Long.parseLong(sample.get("timeStamp")) >= start)
            .filter(sample -> Long.parseLong(sample.get("timeStamp")) <= stop)
            .collect(Collectors.toList());
        if (samples.isEmpty()) {
            throw new IllegalStateException(
                String.format("The program served no request inside the window of %s", this.file("jtl"))
            );
        }
        final Optional<CSVRecord> failure = samples.stream()
            .filter(sample -> !"true".equals(sample.get("success")))
            .findFirst();
        if (failure.isPresent()) {
            throw new IllegalStateException(
                String.format(
                    "The request '%s' failed inside the window of %s",
                    failure.get().get("label"), this.file("jtl")
                )
            );
        }
        return samples.size();
    }

    public double drift() {
        final CSVRecord window = this.window();
        final long start = Long.parseLong(window.get("start"));
        final long stop = Long.parseLong(window.get("stop"));
        final double middle = (start + stop) / 2.0;
        final Map<String, Double> early = this.sizes(stamp -> stamp >= start && stamp < middle);
        final Map<String, Double> late = this.sizes(stamp -> stamp >= middle && stamp <= stop);
        final List<String> labels = early.keySet().stream()
            .filter(late::containsKey)
            .collect(Collectors.toList());
        if (labels.isEmpty()) {
            throw new IllegalStateException(
                String.format("No label shows in both halves of the window of %s", this.file("jtl"))
            );
        }
        final double before = labels.stream().mapToDouble(early::get).sum();
        final double after = labels.stream().mapToDouble(late::get).sum();
        double drift = 0.0;
        if (after != before) {
            drift = 100.0 * Math.abs(after - before) / before;
        }
        return drift;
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
