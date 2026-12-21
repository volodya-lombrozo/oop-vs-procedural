package filter.statistics;

import java.io.IOException;
import java.io.StringReader;
import java.io.UncheckedIOException;
import java.util.List;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;

/**
 * Rows of a sites CSV that a probed run leaves, under the header that the agent writes,
 * as a fixture for the tests that match the rows with the bytecode.
 */
final class ProbedRows {

    private final String[] lines;

    ProbedRows(final String... lines) {
        this.lines = lines.clone();
    }

    List<CSVRecord> all() {
        try (CSVParser parser = CSVFormat.RFC4180.withFirstRecordAsHeader().parse(
            new StringReader(
                String.format(
                    "site,kind,caller,method,owner,name,descriptor,receiver,target,calls%n%s%n",
                    String.join(String.format("%n"), this.lines)
                )
            )
        )) {
            return parser.getRecords();
        } catch (final IOException ex) {
            throw new UncheckedIOException("Cannot parse the rows of a probed run", ex);
        }
    }
}
