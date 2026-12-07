package filter.runs;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;

/**
 * One run of a program under its JMeter plan, as the files that the run left in the
 * directory of the program under the name of its mode: the window that the agent measured,
 * with the bytes that the program allocated in it, the samples that JMeter recorded, and,
 * for a probed run, the calls that every site made in the window.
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

    public long bytes() {
        return Long.parseLong(this.window().get("bytes"));
    }

    public List<CSVRecord> sites() {
        return this.records("sites.csv");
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
