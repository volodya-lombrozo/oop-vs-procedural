package filter;

import filter.tex.Tex;
import filter.tex.TexWorkloadNumber;
import filter.tex.TexWorkloadRows;
import filter.workload.Workloads;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

/**
 * Command line entry that turns the JMeter plans and the traced runs of the programs into one
 * LaTeX fragment of the paper: the rows of the workload table or a single number found by
 * its name.
 */
public final class PaperWorkloads {

    public static void main(final String[] args) throws IOException {
        final Workloads workloads = new Workloads(Paths.get(args[1]), Paths.get(args[2]), Integer.parseInt(args[3]));
        final Tex tex;
        if ("rows".equals(args[0])) {
            tex = new TexWorkloadRows(workloads);
        } else {
            tex = new TexWorkloadNumber(workloads, args[0]);
        }
        Files.write(Paths.get(args[4]), tex.text().getBytes(StandardCharsets.UTF_8));
    }
}
