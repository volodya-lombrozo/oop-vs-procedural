package filter.tex;

import filter.workload.Workload;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/**
 * Macro with rows of the table that shows, per program, the request its plan repeated,
 * the threads and the pause of the plan, the methods in its profile, and the requests served.
 */
public final class TexWorkloadRows implements Tex {

    private final Iterable<Workload> workloads;

    public TexWorkloadRows(final Iterable<Workload> workloads) {
        this.workloads = workloads;
    }

    @Override
    public String text() {
        return StreamSupport.stream(this.workloads.spliterator(), false)
            .map(
                work -> String.format(
                    Locale.ROOT,
                    "%s & %s & %d & %d & %d & %d \\\\%n",
                    work.program(),
                    work.request(),
                    work.threads(),
                    work.pause(),
                    work.methods(),
                    work.served()
                )
            )
            .collect(Collectors.joining("", "\\newcommand{\\workloadRows}{%\n", "}\n"));
    }
}
