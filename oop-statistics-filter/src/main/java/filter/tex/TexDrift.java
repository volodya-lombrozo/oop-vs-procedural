package filter.tex;

import filter.runs.Run;
import java.util.stream.StreamSupport;

/**
 * The largest drift among the runs of the profiled programs, in percent with two decimals,
 * that the paper inputs in its text and bounds with a premise, so that it never reports a
 * program whose responses grew or shrank while we measured it.
 */
public final class TexDrift implements Tex {

    private final Iterable<Run> runs;

    public TexDrift(final Iterable<Run> runs) {
        this.runs = runs;
    }

    @Override
    public String text() {
        return String.format(
            "%s%%%n",
            new Decimal(
                StreamSupport.stream(this.runs.spliterator(), false)
                    .mapToDouble(Run::drift)
                    .max()
                    .orElseThrow(() -> new IllegalStateException("There are no runs whose drift we could print")),
                2
            ).text()
        );
    }
}
