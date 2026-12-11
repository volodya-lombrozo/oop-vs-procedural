package filter;

import filter.csv.CSVLocal;
import filter.tex.Floor;
import filter.tex.Libraries;
import filter.tex.Library;
import filter.tex.Tex;
import filter.tex.TexAllocationRows;
import filter.tex.TexDispatchRows;
import filter.tex.TexShareNumber;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

/**
 * Command line entry that turns the dispatch CSV or the allocations CSV into one LaTeX
 * fragment of the paper: the rows of a table or a single number found by its name.
 * The dispatch of a library counts only while the floor of distinct methods keeps the
 * library, which the libraries CSV of executed calls tells.
 */
public final class PaperRuns {

    public static void main(final String[] args) throws IOException {
        final List<Library> dispatch = new Floor(new Libraries(new CSVLocal(args[3])))
            .kept(new Libraries(new CSVLocal(args[1])));
        final Libraries allocations = new Libraries(new CSVLocal(args[2]));
        final Tex tex;
        if ("dispatch-rows".equals(args[0])) {
            tex = new TexDispatchRows(dispatch);
        } else if ("allocation-rows".equals(args[0])) {
            tex = new TexAllocationRows(allocations);
        } else if (args[0].startsWith("dispatch-")) {
            tex = new TexShareNumber(dispatch, "dispatch", args[0]);
        } else {
            tex = new TexShareNumber(allocations, "allocation", args[0]);
        }
        Files.write(Paths.get(args[4]), tex.text().getBytes(StandardCharsets.UTF_8));
    }
}
