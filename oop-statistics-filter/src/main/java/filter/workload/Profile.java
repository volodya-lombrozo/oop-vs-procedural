package filter.workload;

import filter.CSV;
import java.io.IOException;
import java.io.Reader;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;

/**
 * The CSV list of methods that YourKit exported from one profile, with the number of
 * calls it recorded for each of them.
 */
public final class Profile {

    private final CSV csv;

    public Profile(final CSV csv) {
        this.csv = csv;
    }

    public int methods() {
        return this.records().size();
    }

    public long calls(final String method) {
        final List<CSVRecord> found = this.records().stream()
            .filter(record -> record.get("Method").startsWith(String.format("%s ", method)))
            .collect(Collectors.toList());
        if (found.size() != 1) {
            throw new IllegalStateException(
                String.format("The profile lists the method %s %d times instead of once", method, found.size())
            );
        }
        return Long.parseLong(found.get(0).get("Count"));
    }

    public Map<String, Long> counts() {
        return this.records().stream().collect(
            Collectors.toMap(
                record -> record.get("Method"),
                record -> Long.parseLong(record.get("Count")),
                Long::sum
            )
        );
    }

    private List<CSVRecord> records() {
        try (Reader reader = this.csv.reader();
            CSVParser parser = CSVFormat.RFC4180.withFirstRecordAsHeader().parse(reader)) {
            return parser.getRecords();
        } catch (final IOException ex) {
            throw new IllegalStateException("Cannot read the profile CSV", ex);
        }
    }
}
