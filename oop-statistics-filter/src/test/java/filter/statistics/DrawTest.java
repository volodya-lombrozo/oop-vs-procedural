package filter.statistics;

import filter.app.FakeApp;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class DrawTest {

    @Test
    void drawsSameCasesForSameSeed(@TempDir final Path dir) throws IOException {
        final Iterable<Site> sites = DrawTest.sites(dir, ThreadLocalRandom.current().nextInt(8, 20));
        final long seed = ThreadLocalRandom.current().nextLong();
        MatcherAssert.assertThat(
            "draws other cases from the same sites with the same seed",
            DrawTest.ids(new Draw(sites, seed, 5).cases()),
            Matchers.equalTo(DrawTest.ids(new Draw(sites, seed, 5).cases()))
        );
    }

    @Test
    void drawsSitesInAnotherOrderThanTheirNames(@TempDir final Path dir) throws IOException {
        final Iterable<Site> sites = DrawTest.sites(dir, 20);
        MatcherAssert.assertThat(
            "draws the first sites by their names instead of drawing them at random",
            DrawTest.ids(new Draw(sites, ThreadLocalRandom.current().nextLong(), 6).cases()),
            Matchers.not(Matchers.equalTo(DrawTest.ids(new Draw(sites, ThreadLocalRandom.current().nextLong(), 6).cases())))
        );
    }

    @Test
    void drawsNoMoreCasesThanQuota(@TempDir final Path dir) throws IOException {
        final int quota = ThreadLocalRandom.current().nextInt(1, 6);
        MatcherAssert.assertThat(
            "draws more cases than its quota",
            new Draw(DrawTest.sites(dir, 9), ThreadLocalRandom.current().nextLong(), quota).cases().stream()
                .filter(Optional::isPresent)
                .count(),
            Matchers.is((long) quota)
        );
    }

    @Test
    void drawsEverySiteWhenQuotaExceedsThem(@TempDir final Path dir) throws IOException {
        final int count = ThreadLocalRandom.current().nextInt(1, 6);
        MatcherAssert.assertThat(
            "does not draw every site when there are fewer sites than its quota",
            new Draw(DrawTest.sites(dir, count), ThreadLocalRandom.current().nextLong(), count + 10).cases().size(),
            Matchers.is(count)
        );
    }

    @Test
    void skipsSiteWithoutSource(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "draws a case from a site whose source the library does not hold",
            new Draw(
                new ProbedSites(
                    "Ось 2.0",
                    Collections.singletonList(
                        new ProbedRun(
                            dir,
                            String.format(
                                Locale.ROOT, "11,new,ос.Use,run()V,ос.Fmt,,,,,%d",
                                ThreadLocalRandom.current().nextInt(1, 100_000)
                            )
                        ).run()
                    ),
                    new Code(Collections.emptyList(), new FakeApp(dir)),
                    "ос"
                ),
                ThreadLocalRandom.current().nextLong(),
                3
            ).cases(),
            Matchers.contains(Optional.empty())
        );
    }

    private static Iterable<Site> sites(final Path dir, final int count) throws IOException {
        final String source = String.join(
            "\n",
            "package dr;",
            "final class Fmt {",
            "    int show() {",
            "        return 1;",
            "    }",
            "}",
            "public final class Use {",
            IntStream.range(0, count)
                .mapToObj(index -> String.format("    int m%d() {%n        return new Fmt().show();%n    }", index))
                .collect(Collectors.joining("\n")),
            "}"
        );
        return new ProbedSites(
            "Use 1.0",
            Collections.singletonList(
                new ProbedRun(
                    dir,
                    IntStream.range(0, count)
                        .mapToObj(index -> String.format(Locale.ROOT, "%d,new,dr.Use,m%d()I,dr.Fmt,,,,,%d", index, index, index + 1))
                        .toArray(String[]::new)
                ).run()
            ),
            new Code(
                Collections.singletonList(new CompiledJar(dir, "dr/Use", source).path()),
                new FakeApp(new SourceTree(dir, "dr/Use.java", source).path())
            ),
            "dr"
        );
    }

    private static List<String> ids(final List<Optional<Case>> cases) {
        return cases.stream()
            .map(found -> found.map(item -> item.json("case", "dr")).orElse(""))
            .collect(Collectors.toList());
    }
}
