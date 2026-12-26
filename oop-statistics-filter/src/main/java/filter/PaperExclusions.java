package filter;

import filter.claim.Claim;
import filter.claim.Light;
import filter.csv.CSVLocal;
import filter.runs.Run;
import filter.runs.Traces;
import filter.tex.Floor;
import filter.tex.Libraries;
import filter.tex.Library;
import filter.tex.TexClaimNumber;
import filter.workload.Profile;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Locale;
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
 * A library that the floor of distinct methods drops, as the libraries CSV of executed calls
 * tells, counts among the parts that the study leaves out.
 */
public final class PaperExclusions {

    public static void main(final String[] args) throws IOException {
        final Path dir = Paths.get(args[1]);
        final List<String> dropped = new Floor(new Libraries(new CSVLocal(args[3]))).dropped().stream()
            .map(Library::name)
            .collect(Collectors.toList());
        Files.write(
            Paths.get(args[4]),
            new TexClaimNumber(
                Stream.concat(
                    StreamSupport.stream(new Frameworks().spliterator(), false).map(
                        framework -> {
                            final Claim claim;
                            if (dropped.contains(framework.title())) {
                                claim = new Light(framework);
                            } else {
                                claim = framework;
                            }
                            return claim;
                        }
                    ),
                    StreamSupport.stream(new Exclusions().spliterator(), false)
                ).collect(Collectors.<Claim>toList()),
                profile -> new Profile(new Traces(dir.resolve(profile), Integer.parseInt(args[2]))),
                profile -> Math.round(
                    IntStream.rangeClosed(1, Integer.parseInt(args[2]))
                        .mapToLong(run -> new Run(dir.resolve(profile), String.format(Locale.ROOT, "traced-%d", run)).requests())
                        .average()
                        .getAsDouble()
                ),
                20,
                args[0]
            ).text().getBytes(StandardCharsets.UTF_8)
        );
    }
}
