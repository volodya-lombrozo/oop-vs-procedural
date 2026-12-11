package filter;

import filter.csv.CSVLocal;
import filter.tex.Floor;
import filter.tex.Libraries;
import filter.tex.Library;
import filter.tex.Tex;
import filter.tex.TexHistogram;
import filter.tex.TexNumber;
import filter.tex.TexRows;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

/**
 * Command line entry that turns the libraries CSV into one LaTeX fragment of the paper:
 * the rows of a table, the histogram, or a single number found by its name, each over the
 * libraries that the floor of distinct methods keeps.
 */
public final class Paper {

    public static void main(final String[] args) throws IOException {
        final List<Library> libraries = new Floor(new Libraries(new CSVLocal(args[1]))).kept();
        final Tex tex;
        if ("rows".equals(args[0])) {
            tex = new TexRows(libraries);
        } else if ("histogram".equals(args[0])) {
            tex = new TexHistogram(libraries);
        } else {
            tex = new TexNumber(libraries, args[0]);
        }
        Files.write(Paths.get(args[2]), tex.text().getBytes(StandardCharsets.UTF_8));
    }
}
