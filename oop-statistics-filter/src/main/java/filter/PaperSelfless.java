package filter;

import filter.csv.CSVLocal;
import filter.tex.Floor;
import filter.tex.Libraries;
import filter.tex.Library;
import filter.tex.Tex;
import filter.tex.TexSelflessNumber;
import filter.tex.TexSelflessRows;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

/**
 * Command line entry that turns the selfless CSV into one LaTeX fragment of the paper, the rows
 * of a table or a single number found by its name, over the libraries that the floor of distinct methods keeps in
 * the libraries CSV of executed calls.
 */
public final class PaperSelfless {

    public static void main(final String[] args) throws IOException {
        final List<Library> kept = new Floor(new Libraries(new CSVLocal(args[2])))
            .kept(new Libraries(new CSVLocal(args[1])));
        final Tex tex;
        if ("selfless-rows".equals(args[0])) {
            tex = new TexSelflessRows(kept);
        } else {
            tex = new TexSelflessNumber(kept, args[0]);
        }
        Files.write(Paths.get(args[3]), tex.text().getBytes(StandardCharsets.UTF_8));
    }
}
