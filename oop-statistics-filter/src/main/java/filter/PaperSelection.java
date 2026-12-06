package filter;

import filter.csv.CSVLocal;
import filter.selection.Criteria;
import filter.tex.Tex;
import filter.tex.TexSelectionNumber;
import filter.tex.TexSelectionRows;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

/**
 * Command line entry that turns the CSV of the picked frameworks into one LaTeX fragment of
 * the paper: the rows of the table that measures them against the criteria, or one fact
 * about them found by its name.
 */
public final class PaperSelection {

    public static void main(final String[] args) throws IOException {
        final CSVLocal csv = new CSVLocal(args[1]);
        final Criteria criteria = new Criteria(300, 150, 20_000, 5);
        final Tex tex;
        if ("rows".equals(args[0])) {
            tex = new TexSelectionRows(csv, criteria);
        } else {
            tex = new TexSelectionNumber(csv, criteria, args[0]);
        }
        Files.write(Paths.get(args[2]), tex.text().getBytes(StandardCharsets.UTF_8));
    }
}
