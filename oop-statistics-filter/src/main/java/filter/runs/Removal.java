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
 * What the escape analysis of one JIT compiler removed in one program: the requests that the
 * program served and the bytes that it allocated per request in its runs with that analysis
 * and in its runs without it, both as means over the runs, and the share of these bytes that
 * the analysis removed.
 * The runs with escape analysis and the runs without it are not paired, so the share compares
 * the two means, and its range is the widest that any pair of runs gives: the least share
 * compares the heaviest run with escape analysis with the lightest run without it, and the
 * most share compares the lightest with the heaviest.
 * The name of every column starts with the prefix of the compiler, so that the columns of
 * two compilers stand apart in one row.
 */
public final class Removal implements StatisticsCase {

    private final String prefix;

    private final Iterable<Run> with;

    private final Iterable<Run> without;

    public Removal(final String prefix, final Iterable<Run> with, final Iterable<Run> without) {
        this.prefix = prefix;
        this.with = with;
        this.without = without;
    }

    @Override
    public List<CSVCell> cells() {
        final DoubleSummaryStatistics kept = Removal.bytes(this.with);
        final DoubleSummaryStatistics all = Removal.bytes(this.without);
        return Arrays.asList(
            this.cell("Requests On", Removal.requests(this.with)),
            this.cell("Requests Off", Removal.requests(this.without)),
            this.cell("Bytes On", Math.round(kept.getAverage())),
            this.cell("Bytes Off", Math.round(all.getAverage())),
            this.cell("Removed Bytes, %", Removal.removed(kept.getAverage(), all.getAverage())),
            this.cell("Least Removed Bytes, %", Removal.removed(kept.getMax(), all.getMin())),
            this.cell("Most Removed Bytes, %", Removal.removed(kept.getMin(), all.getMax()))
        );
    }

    public double kept() {
        return Removal.bytes(this.with).getAverage();
    }

    private CSVCell cell(final String header, final Object value) {
        return new CSVCell(String.format("%s%s", this.prefix, header), value);
    }

    private static DoubleSummaryStatistics bytes(final Iterable<Run> runs) {
        return Removal.stream(runs)
            .mapToDouble(run -> (double) run.bytes() / run.requests())
            .summaryStatistics();
    }

    private static long requests(final Iterable<Run> runs) {
        return Math.round(Removal.stream(runs).mapToLong(Run::requests).average().getAsDouble());
    }

    private static String removed(final double kept, final double all) {
        return String.format(Locale.ROOT, "%.4f", 100.0 * (1.0 - kept / all));
    }

    private static Stream<Run> stream(final Iterable<Run> runs) {
        return StreamSupport.stream(runs.spliterator(), false);
    }
}
