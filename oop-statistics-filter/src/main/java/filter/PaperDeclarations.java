package filter;

import filter.csv.CSVLocal;
import filter.tex.Floor;
import filter.tex.Libraries;
import filter.tex.Library;
import filter.tex.Tex;
import filter.tex.TexDeclaredNumber;
import filter.tex.TexDeclaredRows;
import filter.tex.TexSitesNumber;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

/**
 * Command line entry that turns the declarations CSV, together with the libraries CSV of
 * executed calls and the CSV of call sites, into one LaTeX fragment of the paper: the rows
 * of a table or a single number found by its name, each over the libraries that the floor
 * of distinct methods keeps.
 */
public final class PaperDeclarations {

    public static void main(final String[] args) throws IOException {
        final Floor floor = new Floor(new Libraries(new CSVLocal(args[2])));
        final List<Library> declared = floor.kept(new Libraries(new CSVLocal(args[1])));
        final List<Library> executed = floor.kept();
        final List<Library> sites = floor.kept(new Libraries(new CSVLocal(args[3])));
        final Tex tex;
        if ("declared-rows".equals(args[0])) {
            tex = new TexDeclaredRows(declared, executed, sites);
        } else if (args[0].startsWith("sites-")) {
            tex = new TexSitesNumber(declared, executed, sites, args[0]);
        } else {
            tex = new TexDeclaredNumber(declared, executed, args[0]);
        }
        Files.write(Paths.get(args[4]), tex.text().getBytes(StandardCharsets.UTF_8));
    }
}
