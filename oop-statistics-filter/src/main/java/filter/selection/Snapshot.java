package filter.selection;

import filter.CSV;
import java.io.IOException;
import java.io.Reader;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;

/**
 * Answers of GitHub that we took on one day and keep in a CSV file under version control,
 * so that they change only when someone refreshes them on purpose: the stars, the forks,
 * and the creation day of each repository, and the commit of the curated list with its day.
 * It refuses to tell anything when its rows disagree about the day they were fetched, about
 * the commit, or about the day of the commit, or when one of them misses a cell or holds
 * something else in place of a count or a day, and it refuses to give the row of a
 * repository that has no row or more than one.
 */
public final class Snapshot {

    private final CSV csv;

    public Snapshot(final CSV csv) {
        this.csv = csv;
    }

    public CSVRecord row(final String repo) {
        final List<CSVRecord> rows = this.rows().stream()
            .filter(record -> repo.equals(record.get("Repository")))
            .collect(Collectors.toList());
        if (rows.size() != 1) {
            throw new IllegalStateException(
                String.format(
                    "The snapshot holds %d rows of the repository '%s' instead of one, refresh it with 'make snapshot'",
                    rows.size(),
                    repo
                )
            );
        }
        return rows.get(0);
    }

    public String commit() {
        return this.rows().get(0).get("Commit");
    }

    private List<CSVRecord> rows() {
        final List<CSVRecord> rows;
        try (Reader reader = this.csv.reader();
            CSVParser parser = CSVFormat.RFC4180.withFirstRecordAsHeader().parse(reader)) {
            rows = parser.getRecords();
        } catch (final IOException ex) {
            throw new IllegalStateException("Cannot read the CSV of the snapshot", ex);
        }
        for (final CSVRecord row : rows) {
            if (!row.isConsistent()) {
                throw new IllegalStateException(
                    String.format(
                        "Row %d of the snapshot does not hold one cell in each column, refresh it with 'make snapshot'",
                        row.getRecordNumber()
                    )
                );
            }
            for (final String column : Arrays.asList("Stars", "Forks")) {
                if (!row.get(column).matches("\\d+")) {
                    throw new IllegalStateException(
                        String.format(
                            "The snapshot holds '%s' instead of a count in the column '%s' of the repository '%s', refresh it with 'make snapshot'",
                            row.get(column),
                            column,
                            row.get("Repository")
                        )
                    );
                }
            }
            for (final String column : Arrays.asList("Created", "Fetched", "Pinned")) {
                try {
                    LocalDate.parse(row.get(column));
                } catch (final DateTimeParseException ex) {
                    throw new IllegalStateException(
                        String.format(
                            "The snapshot holds '%s' instead of a day in the column '%s' of the repository '%s', refresh it with 'make snapshot'",
                            row.get(column),
                            column,
                            row.get("Repository")
                        ),
                        ex
                    );
                }
            }
        }
        for (final String column : Arrays.asList("Fetched", "Commit", "Pinned")) {
            final long count = rows.stream().map(row -> row.get(column)).distinct().count();
            if (count != 1L) {
                throw new IllegalStateException(
                    String.format(
                        "The snapshot holds %d values in the column '%s' instead of one, refresh it with 'make snapshot'",
                        count,
                        column
                    )
                );
            }
        }
        return rows;
    }
}
