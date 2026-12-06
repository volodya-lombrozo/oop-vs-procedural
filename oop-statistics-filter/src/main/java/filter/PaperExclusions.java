package filter;

import filter.claim.Claim;
import filter.csv.CSVLocal;
import filter.tex.TexClaimNumber;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/**
 * Command line entry that writes one number about the parts of the profiles that the
 * study analyzes or leaves out into one LaTeX fragment of the paper, and fails while any
 * part above the threshold of calls stays unaccounted for.
 */
public final class PaperExclusions {

    public static void main(final String[] args) throws IOException {
        final Path dir = Paths.get(args[1]);
        Files.write(
            Paths.get(args[2]),
            new TexClaimNumber(
                Stream.concat(
                    StreamSupport.stream(new Frameworks().spliterator(), false),
                    StreamSupport.stream(new Exclusions().spliterator(), false)
                ).collect(Collectors.<Claim>toList()),
                profile -> new CSVLocal(dir, profile),
                20_000,
                args[0]
            ).text().getBytes(StandardCharsets.UTF_8)
        );
    }
}
