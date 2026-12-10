package filter;

import filter.tex.Tex;
import filter.tex.TexDrift;
import filter.tex.TexWorkloadNumber;
import filter.tex.TexWorkloadRows;
import filter.workload.Workloads;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/**
 * Command line entry that turns the JMeter plans and the runs of the programs into one
 * LaTeX fragment of the paper: the rows of the workload table, the drift of the runs, or a
 * single number found by its name.
 */
public final class PaperWorkloads {

    public static void main(final String[] args) throws IOException {
        final Workloads workloads = new Workloads(Paths.get(args[1]), Paths.get(args[2]), Integer.parseInt(args[3]));
        final Tex tex;
        if ("rows".equals(args[0])) {
            tex = new TexWorkloadRows(workloads);
        } else if ("drift".equals(args[0])) {
            tex = new TexDrift(
                StreamSupport.stream(new Programs().spliterator(), false)
                    .flatMap(program -> program.runs(Paths.get(args[2]), Integer.parseInt(args[3])).stream())
                    .collect(Collectors.toList())
            );
        } else {
            tex = new TexWorkloadNumber(workloads, args[0]);
        }
        Files.write(Paths.get(args[4]), tex.text().getBytes(StandardCharsets.UTF_8));
    }
}
