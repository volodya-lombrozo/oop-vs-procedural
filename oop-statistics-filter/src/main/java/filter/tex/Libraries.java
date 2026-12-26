package filter.tex;

import filter.CSV;
import java.io.IOException;
import java.io.Reader;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.stream.Collectors;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;

/**
 * All frameworks of a CSV, in the order of their first rows,
 * each with all of its rows, one for each run.
 * It refuses a row that holds more or fewer cells than its header names columns,
 * since a library would sum only the cells that the row holds, as if it measured them all.
 */
public final class Libraries implements Iterable<Library> {

    private final CSV csv;

    public Libraries(final CSV csv) {
        this.csv = csv;
    }

    @Override
    public Iterator<Library> iterator() {
        try (Reader reader = this.csv.reader();
            CSVParser parser = CSVFormat.RFC4180.withFirstRecordAsHeader().parse(reader)) {
            final List<CSVRecord> records = parser.getRecords();
            for (final CSVRecord record : records) {
                if (!record.isConsistent()) {
                    throw new IllegalStateException(
                        String.format(
                            "Record %d of the libraries CSV, which starts with '%s', holds %d cells, not the %d columns of its header",
                            record.getRecordNumber(),
                            record.get(0),
                            record.size(),
                            parser.getHeaderNames().size()
                        )
                    );
                }
            }
            final List<Library> all = records.stream()
                .collect(Collectors.groupingBy(record -> record.get("Application"), LinkedHashMap::new, Collectors.toList()))
                .values().stream()
                .map(Library::new)
                .collect(Collectors.toList());
            if (all.isEmpty()) {
                throw new IllegalStateException("The libraries CSV has no rows");
            }
            return all.iterator();
        } catch (final IOException ex) {
            throw new IllegalStateException("Cannot read the libraries CSV", ex);
        }
    }
}
