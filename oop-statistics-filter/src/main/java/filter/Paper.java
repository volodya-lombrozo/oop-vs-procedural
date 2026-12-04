package filter;

import filter.csv.CSVLocal;
import filter.tex.Libraries;
import filter.tex.Tex;
import filter.tex.TexHistogram;
import filter.tex.TexMacros;
import filter.tex.TexRows;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

/**
 * Command line entry that turns the libraries CSV into one LaTeX fragment of the paper.
 */
public final class Paper {

    public static void main(final String[] args) throws IOException {
        final Libraries libraries = new Libraries(new CSVLocal(args[1]));
        final Tex tex;
        if ("rows".equals(args[0])) {
            tex = new TexRows(libraries);
        } else if ("macros".equals(args[0])) {
            tex = new TexMacros(libraries);
        } else if ("histogram".equals(args[0])) {
            tex = new TexHistogram(libraries);
        } else {
            throw new IllegalArgumentException(
                String.format("Unknown LaTeX fragment '%s', expected rows, macros, or histogram", args[0])
            );
        }
        Files.write(Paths.get(args[2]), tex.text().getBytes(StandardCharsets.UTF_8));
    }
}
