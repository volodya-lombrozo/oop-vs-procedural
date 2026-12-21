package filter.runs;

import filter.StatisticsCase;
import filter.csv.CSVCell;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/**
 * One row of the allocations CSV: what the escape analysis of C2 and what the escape analysis
 * of Graal removed from the bytes that a program allocated per request, the bytes per request
 * that Graal kept as a share of those that C2 kept, both with their escape analysis on, and
 * the objects that the classes of the program outside the JDK allocated per request in its
 * probed runs.
 */
public final class Allocation implements StatisticsCase {

    private final String code;

    private final Removal first;

    private final Removal second;

    private final Iterable<Run> probed;

    public Allocation(
        final String code,
        final Removal first,
        final Removal second,
        final Iterable<Run> probed
    ) {
        this.code = code;
        this.first = first;
        this.second = second;
        this.probed = probed;
    }

    @Override
    public List<CSVCell> cells() {
        return Stream.of(
            Stream.of(new CSVCell("Application", this.code)),
            this.first.cells().stream(),
            this.second.cells().stream(),
            Stream.of(
                new CSVCell(
                    "Graal Relative Bytes, %",
                    String.format(Locale.ROOT, "%.4f", 100.0 * this.second.kept() / this.first.kept())
                ),
                new CSVCell(
                    "Allocations per Request",
                    Math.round(
                        StreamSupport.stream(this.probed.spliterator(), false)
                            .mapToDouble(
                                run -> (double) run.sites().stream()
                                    .filter(row -> "new".equals(row.get("kind")))
                                    .mapToLong(row -> Long.parseLong(row.get("calls")))
                                    .sum() / run.requests()
                            )
                            .average()
                            .getAsDouble()
                    )
                )
            )
        ).flatMap(cells -> cells).collect(Collectors.toList());
    }
}
