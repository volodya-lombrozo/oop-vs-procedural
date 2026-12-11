package filter.runs;

import filter.StatisticsCase;
import filter.csv.CSVCell;
import java.util.Arrays;
import java.util.DoubleSummaryStatistics;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/**
 * One row of the allocations CSV: the requests that a program served and the bytes that it
 * allocated per request in its runs with escape analysis and in its runs without it, both as
 * means over the runs, the share of these bytes that escape analysis removed, and the objects
 * that the classes of the program outside the JDK allocated per request in its probed runs.
 * The runs with escape analysis and the runs without it are not paired, so the share compares
 * the two means, and its range is the widest that any pair of runs gives: the least share
 * compares the heaviest run with escape analysis with the lightest run without it, and the
 * most share compares the lightest with the heaviest.
 */
public final class Allocation implements StatisticsCase {

    private final String code;

    private final Iterable<Run> with;

    private final Iterable<Run> without;

    private final Iterable<Run> probed;

    public Allocation(
        final String code,
        final Iterable<Run> with,
        final Iterable<Run> without,
        final Iterable<Run> probed
    ) {
        this.code = code;
        this.with = with;
        this.without = without;
        this.probed = probed;
    }

    @Override
    public List<CSVCell> cells() {
        final DoubleSummaryStatistics kept = Allocation.bytes(this.with);
        final DoubleSummaryStatistics all = Allocation.bytes(this.without);
        return Arrays.asList(
            new CSVCell("Application", this.code),
            new CSVCell("Requests On", Allocation.requests(this.with)),
            new CSVCell("Requests Off", Allocation.requests(this.without)),
            new CSVCell("Bytes On", Math.round(kept.getAverage())),
            new CSVCell("Bytes Off", Math.round(all.getAverage())),
            new CSVCell("Removed Bytes, %", Allocation.removed(kept.getAverage(), all.getAverage())),
            new CSVCell("Least Removed Bytes, %", Allocation.removed(kept.getMax(), all.getMin())),
            new CSVCell("Most Removed Bytes, %", Allocation.removed(kept.getMin(), all.getMax())),
            new CSVCell(
                "Allocations per Request",
                Math.round(
                    Allocation.stream(this.probed)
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
        );
    }

    private static DoubleSummaryStatistics bytes(final Iterable<Run> runs) {
        return Allocation.stream(runs)
            .mapToDouble(run -> (double) run.bytes() / run.requests())
            .summaryStatistics();
    }

    private static long requests(final Iterable<Run> runs) {
        return Math.round(Allocation.stream(runs).mapToLong(Run::requests).average().getAsDouble());
    }

    private static String removed(final double kept, final double all) {
        return String.format(Locale.ROOT, "%.4f", 100.0 * (1.0 - kept / all));
    }

    private static Stream<Run> stream(final Iterable<Run> runs) {
        return StreamSupport.stream(runs.spliterator(), false);
    }
}
