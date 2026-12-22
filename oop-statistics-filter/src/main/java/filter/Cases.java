package filter;

import filter.statistics.Case;
import filter.statistics.Draw;
import filter.statistics.Site;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;
import org.json.JSONStringer;

/**
 * The cases of the classification of what objects do, drawn at random with one seed from the
 * allocation sites that ran in every program, the same number from each program, so that the
 * programs with many libraries do not crowd out the others.
 *
 * <p>The JSON document tells, for every program, how many sites ran, how many of them the draw
 * looked at, and how many of those it skipped for want of a source, and then lists the cases,
 * numbered across all programs in the order in which they were drawn, one case on a line, with
 * the same line breaks on every platform. A program with fewer sites than its share gives what
 * it has, and no other program makes up for it.</p>
 */
final class Cases {

    private final Iterable<ProfiledProgram> programs;

    private final Function<ProfiledProgram, List<Site>> sites;

    private final long seed;

    private final int size;

    Cases(
        final Iterable<ProfiledProgram> programs,
        final Function<ProfiledProgram, List<Site>> sites,
        final long seed,
        final int size
    ) {
        this.programs = programs;
        this.sites = sites;
        this.seed = seed;
        this.size = size;
    }

    String json() {
        final List<ProfiledProgram> all = StreamSupport.stream(this.programs.spliterator(), false)
            .collect(Collectors.toList());
        final List<String> summary = new ArrayList<>(0);
        final List<String> cases = new ArrayList<>(0);
        for (final ProfiledProgram program : all) {
            final List<Site> population = this.sites.apply(program);
            final List<Optional<Case>> drawn = new Draw(population, this.seed, this.size / all.size()).cases();
            final List<Case> found = drawn.stream()
                .filter(Optional::isPresent)
                .map(Optional::get)
                .collect(Collectors.toList());
            summary.add(
                new JSONStringer().object()
                    .key("program").value(program.directory())
                    .key("sites").value(population.size())
                    .key("drawn").value(drawn.size())
                    .key("skipped").value(drawn.size() - found.size())
                    .key("cases").value(found.size())
                    .endObject()
                    .toString()
            );
            for (final Case item : found) {
                cases.add(item.json(String.format(Locale.ROOT, "case-%04d", cases.size() + 1), program.directory()));
            }
        }
        return String.format(
            Locale.ROOT,
            "{\n\"seed\": %d,\n\"size\": %d,\n\"programs\": [\n%s\n],\n\"cases\": [\n%s\n]\n}\n",
            this.seed, this.size,
            String.join(",\n", summary),
            String.join(",\n", cases)
        );
    }
}
