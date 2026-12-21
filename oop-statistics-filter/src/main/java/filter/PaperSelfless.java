package filter;

import filter.csv.CSVLocal;
import filter.tex.Floor;
import filter.tex.Libraries;
import filter.tex.TexSelflessNumber;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

/**
 * Command line entry that turns the selfless CSV into one LaTeX fragment of the paper, a single
 * number found by its name, over the libraries that the floor of distinct methods keeps in
 * the libraries CSV of executed calls.
 */
public final class PaperSelfless {

    public static void main(final String[] args) throws IOException {
        Files.write(
            Paths.get(args[3]),
            new TexSelflessNumber(
                new Floor(new Libraries(new CSVLocal(args[2]))).kept(new Libraries(new CSVLocal(args[1]))),
                args[0]
            ).text().getBytes(StandardCharsets.UTF_8)
        );
    }
}
