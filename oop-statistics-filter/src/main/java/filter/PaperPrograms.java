package filter;

import filter.tex.TexProgramRows;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

/**
 * Command line entry that writes the rows of the table of profiled programs and the
 * libraries analyzed in each of them into one LaTeX fragment of the paper.
 */
public final class PaperPrograms {

    public static void main(final String[] args) throws IOException {
        Files.write(
            Paths.get(args[0]),
            new TexProgramRows(new Programs()).text().getBytes(StandardCharsets.UTF_8)
        );
    }
}
