package filter.runs;

import filter.StatisticsCase;
import filter.csv.CSVCell;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * One row of the allocations CSV: the requests that a program served and the bytes that it
 * allocated per request in its run with escape analysis and in its run without it, the
 * share of these bytes that escape analysis removed, and the objects that the classes of the
 * program outside the JDK allocated per request in its probed run.
 */
public final class Allocation implements StatisticsCase {

    private final String code;

    private final Run with;

    private final Run without;

    private final Run probed;

    public Allocation(final String code, final Run with, final Run without, final Run probed) {
        this.code = code;
        this.with = with;
        this.without = without;
        this.probed = probed;
    }

    @Override
    public List<CSVCell> cells() {
        final double kept = (double) this.with.bytes() / this.with.requests();
        final double all = (double) this.without.bytes() / this.without.requests();
        return Arrays.asList(
            new CSVCell("Application", this.code),
            new CSVCell("Requests On", this.with.requests()),
            new CSVCell("Requests Off", this.without.requests()),
            new CSVCell("Bytes On", Math.round(kept)),
            new CSVCell("Bytes Off", Math.round(all)),
            new CSVCell("Removed Bytes, %", String.format(Locale.ROOT, "%.4f", 100.0 * (1.0 - kept / all))),
            new CSVCell(
                "Allocations per Request",
                Math.round(
                    (double) this.probed.sites().stream()
                        .filter(row -> "new".equals(row.get("kind")))
                        .mapToLong(row -> Long.parseLong(row.get("calls")))
                        .sum() / this.probed.requests()
                )
            )
        );
    }
}
