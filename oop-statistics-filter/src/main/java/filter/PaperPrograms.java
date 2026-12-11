package filter;

import filter.csv.CSVLocal;
import filter.tex.Floor;
import filter.tex.Libraries;
import filter.tex.TexProgramRows;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

/**
 * Command line entry that writes the rows of the table of profiled programs and the
 * libraries analyzed in each of them into one LaTeX fragment of the paper, where the
 * libraries CSV of executed calls tells which libraries the floor of distinct methods keeps.
 */
public final class PaperPrograms {

    public static void main(final String[] args) throws IOException {
        Files.write(
            Paths.get(args[1]),
            new TexProgramRows(
                new Programs(),
                new Floor(new Libraries(new CSVLocal(args[0]))).kept()
            ).text().getBytes(StandardCharsets.UTF_8)
        );
    }
}
