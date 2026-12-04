package filter.tex;

import filter.CSV;
import java.io.IOException;
import java.io.Reader;
import java.util.Iterator;
import java.util.List;
import java.util.stream.Collectors;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;

/**
 * All frameworks of the libraries CSV, in the order of its rows.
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
            final List<Library> all = parser.getRecords().stream()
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
