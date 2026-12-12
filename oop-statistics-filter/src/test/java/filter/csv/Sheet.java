package filter.csv;

import filter.CSV;
import filter.StatisticsCase;
import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;

/**
 * The CSV that the build would write for some rows of statistics, kept in memory, as a
 * fixture for the tests where one class reads the columns that another class names.
 */
public final class Sheet implements CSV {

    private final List<StatisticsCase> rows;

    public Sheet(final StatisticsCase... rows) {
        this(Arrays.asList(rows.clone()));
    }

    public Sheet(final List<StatisticsCase> rows) {
        this.rows = rows;
    }

    @Override
    public Reader reader() {
        final StringBuilder text = new StringBuilder(0);
        try (CSVPrinter printer = new CSVPrinter(text, CSVFormat.RFC4180)) {
            printer.printRecord(
                this.rows.get(0).cells().stream().map(CSVCell::header).collect(Collectors.toList())
            );
            for (final StatisticsCase row : this.rows) {
                printer.printRecord(row.cells().stream().map(CSVCell::value).collect(Collectors.toList()));
            }
        } catch (final IOException ex) {
            throw new IllegalStateException("Cannot print the rows of statistics as a CSV", ex);
        }
        return new StringReader(text.toString());
    }
}
