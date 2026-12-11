package filter.selection;

import filter.CSV;
import java.io.IOException;
import java.io.Reader;
import java.util.List;
import java.util.stream.Collectors;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;

/**
 * Answers of GitHub that we took on one day and keep in a CSV file under version control,
 * so that they change only when someone refreshes them on purpose: the stars, the forks,
 * and the creation day of each repository, and the commit of the curated list with its day.
 */
public final class Snapshot {

    private final CSV csv;

    public Snapshot(final CSV csv) {
        this.csv = csv;
    }

    public CSVRecord row(final String repo) {
        return this.rows().stream()
            .filter(record -> repo.equals(record.get("Repository")))
            .findFirst()
            .orElseThrow(
                () -> new IllegalStateException(
                    String.format("The snapshot holds no repository '%s', refresh it with 'make snapshot'", repo)
                )
            );
    }

    public String commit() {
        final List<String> commits = this.rows().stream()
            .map(record -> record.get("Commit"))
            .distinct()
            .collect(Collectors.toList());
        if (commits.size() != 1) {
            throw new IllegalStateException(
                String.format(
                    "The snapshot names %d commits of the curated list instead of one, refresh it with 'make snapshot'",
                    commits.size()
                )
            );
        }
        return commits.get(0);
    }

    private List<CSVRecord> rows() {
        try (Reader reader = this.csv.reader();
            CSVParser parser = CSVFormat.RFC4180.withFirstRecordAsHeader().parse(reader)) {
            return parser.getRecords();
        } catch (final IOException ex) {
            throw new IllegalStateException("Cannot read the CSV of the snapshot", ex);
        }
    }
}
