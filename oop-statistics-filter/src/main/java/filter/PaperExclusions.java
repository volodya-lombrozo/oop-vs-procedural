package filter;

import filter.claim.Claim;
import filter.runs.Run;
import filter.runs.Traces;
import filter.tex.TexClaimNumber;
import filter.workload.Profile;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/**
 * Command line entry that writes one number about the parts of the profiles that the
 * study analyzes or leaves out into one LaTeX fragment of the paper, and fails while any
 * part above the threshold of calls stays unaccounted for.
 * A profile averages the traced runs of its program, as many as the build asked for,
 * and so do the requests that JMeter sent inside their windows.
 */
public final class PaperExclusions {

    public static void main(final String[] args) throws IOException {
        final Path dir = Paths.get(args[1]);
        Files.write(
            Paths.get(args[3]),
            new TexClaimNumber(
                Stream.concat(
                    StreamSupport.stream(new Frameworks().spliterator(), false),
                    StreamSupport.stream(new Exclusions().spliterator(), false)
                ).collect(Collectors.<Claim>toList()),
                profile -> new Profile(new Traces(dir.resolve(profile), Integer.parseInt(args[2]))),
                profile -> Math.round(
                    IntStream.rangeClosed(1, Integer.parseInt(args[2]))
                        .mapToLong(run -> new Run(dir.resolve(profile), String.format("traced-%d", run)).requests())
                        .average()
                        .getAsDouble()
                ),
                20,
                args[0]
            ).text().getBytes(StandardCharsets.UTF_8)
        );
    }
}
