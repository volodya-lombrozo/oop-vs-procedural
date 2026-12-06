package filter.tex;

import filter.CSV;
import filter.selection.Criteria;
import java.io.IOException;
import java.io.Reader;
import java.util.Locale;
import java.util.function.BiFunction;
import java.util.stream.Collectors;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;

/**
 * Macro with rows of the table that measures every picked framework against the criteria of
 * the paper, with each value that fails its criterion in bold.
 */
public final class TexSelectionRows implements Tex {

    private final CSV csv;

    private final Criteria criteria;

    public TexSelectionRows(final CSV csv, final Criteria criteria) {
        this.csv = csv;
        this.criteria = criteria;
    }

    @Override
    public String text() {
        try (Reader reader = this.csv.reader();
            CSVParser parser = CSVFormat.RFC4180.withFirstRecordAsHeader().parse(reader)) {
            return parser.getRecords().stream()
                .map(
                    record -> {
                        final BiFunction<String, String, String> cell = (criterion, value) -> {
                            final String result;
                            if (this.criteria.fails(criterion, record)) {
                                result = String.format("\\textbf{%s}", value);
                            } else {
                                result = value;
                            }
                            return result;
                        };
                        return String.format(
                            "%s & %s & %s & %s & %s & %s \\\\%n",
                            record.get("Framework"),
                            cell.apply("stars", String.format(Locale.ROOT, "%,d", Long.parseLong(record.get("Stars")))),
                            cell.apply("forks", String.format(Locale.ROOT, "%,d", Long.parseLong(record.get("Forks")))),
                            cell.apply("lines", String.format(Locale.ROOT, "%,d", Long.parseLong(record.get("Lines")))),
                            cell.apply("age", record.get("Created")),
                            cell.apply("listed", Boolean.parseBoolean(record.get("Listed")) ? "yes" : "no")
                        );
                    }
                )
                .collect(Collectors.joining("", "\\newcommand{\\selectionRows}{%\n", "}\n"));
        } catch (final IOException ex) {
            throw new IllegalStateException("Cannot read the CSV of the picked frameworks", ex);
        }
    }
}
