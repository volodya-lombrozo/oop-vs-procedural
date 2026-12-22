package filter.statistics;

import filter.app.FakeApp;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.StreamSupport;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.json.JSONObject;
import org.json.JSONStringer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class ProbedSitesTest {

    @Test
    void sumsAllocationsOfSiteOverRuns(@TempDir final Path dir) throws IOException {
        final int first = ThreadLocalRandom.current().nextInt(1, 100_000);
        final int second = ThreadLocalRandom.current().nextInt(1, 100_000);
        final JSONStringer json = new JSONStringer();
        json.object();
        new ProbedSites(
            "Ось 2.0",
            Arrays.asList(
                new ProbedRun(
                    Files.createTempDirectory(dir, "a"),
                    String.format(Locale.ROOT, "11,new,ос.Use,run()V,ос.Fmt,,,,,%d", first)
                ).run(),
                new ProbedRun(
                    Files.createTempDirectory(dir, "b"),
                    String.format(Locale.ROOT, "907,new,ос.Use,run()V,ос.Fmt,,,,,%d", second)
                ).run()
            ),
            new Code(Collections.emptyList(), new FakeApp(dir)),
            "ос"
        ).iterator().next().print(json);
        MatcherAssert.assertThat(
            "does not sum the allocations of one site over all probed runs",
            new JSONObject(json.endObject().toString()).getLong("site-allocations"),
            Matchers.is((long) first + second)
        );
    }

    @Test
    void leavesOutAllocationsOfClassesOutsideLibrary(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "keeps a site that allocates a class of another library or of the JDK",
            StreamSupport.stream(
                new ProbedSites(
                    "Mill 3.1",
                    Collections.singletonList(
                        new ProbedRun(
                            dir,
                            String.format(
                                Locale.ROOT, "17,new,fb.Mill,grind(I)I,java.lang.StringBuilder,,,,,%d",
                                ThreadLocalRandom.current().nextInt(1, 100_000)
                            )
                        ).run()
                    ),
                    new Code(Collections.emptyList(), new FakeApp(dir)),
                    "fb"
                ).spliterator(),
                false
            ).count(),
            Matchers.is(0L)
        );
    }

    @Test
    void leavesOutSitesOfCallersOutsideLibrary(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "keeps a site whose method belongs to another library",
            StreamSupport.stream(
                new ProbedSites(
                    "Mill 3.1",
                    Collections.singletonList(
                        new ProbedRun(
                            dir,
                            String.format(
                                Locale.ROOT, "17,new,zz.Other,grind(I)I,fb.Fmt,,,,,%d",
                                ThreadLocalRandom.current().nextInt(1, 100_000)
                            )
                        ).run()
                    ),
                    new Code(Collections.emptyList(), new FakeApp(dir)),
                    "fb"
                ).spliterator(),
                false
            ).count(),
            Matchers.is(0L)
        );
    }

    @Test
    void mergesRowsOfOneSiteFromSeveralRuns(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not merge the rows that several runs leave for one site into one site",
            StreamSupport.stream(
                new ProbedSites(
                    "Mill 3.1",
                    Arrays.asList(
                        new ProbedRun(Files.createTempDirectory(dir, "a"), "5,new,fb.Mill,go()V,fb.Fmt,,,,,3").run(),
                        new ProbedRun(Files.createTempDirectory(dir, "b"), "77,new,fb.Mill,go()V,fb.Fmt,,,,,9").run()
                    ),
                    new Code(Collections.emptyList(), new FakeApp(dir)),
                    "fb"
                ).spliterator(),
                false
            ).count(),
            Matchers.is(1L)
        );
    }

    @Test
    void countsCallsOnObjectsOfAllocatedClass(@TempDir final Path dir) throws IOException {
        final int count = ThreadLocalRandom.current().nextInt(1, 100_000);
        final JSONStringer json = new JSONStringer();
        json.object();
        new ProbedSites(
            "Mill 3.1",
            Collections.singletonList(
                new ProbedRun(
                    dir,
                    "17,new,fb.Mill,grind(I)I,fb.Fmt,,,,,4",
                    String.format(
                        Locale.ROOT,
                        "18,virtual,fb.Other,show()V,fb.Base,show,(I)Ljava/lang/String;,fb.Fmt,fb.Base,%d",
                        count
                    ),
                    "19,virtual,fb.Other,show()V,fb.Base,show,(I)Ljava/lang/String;,fb.Pad,fb.Base,5"
                ).run()
            ),
            new Code(Collections.emptyList(), new FakeApp(dir)),
            "fb"
        ).iterator().next().print(json);
        MatcherAssert.assertThat(
            "does not count the calls that the runs made on the objects of the allocated class",
            json.endObject().toString(),
            Matchers.containsString(
                String.format(
                    Locale.ROOT, "\"class-calls\":[{\"method\":\"show(I)Ljava/lang/String;\",\"calls\":%d}]", count
                )
            )
        );
    }

    @Test
    void countsObjectsOfClassFromAllSites(@TempDir final Path dir) throws IOException {
        final int first = ThreadLocalRandom.current().nextInt(1, 100_000);
        final int second = ThreadLocalRandom.current().nextInt(1, 100_000);
        final JSONStringer json = new JSONStringer();
        json.object();
        new ProbedSites(
            "Mill 3.1",
            Collections.singletonList(
                new ProbedRun(
                    dir,
                    String.format(Locale.ROOT, "3,new,fb.Mill,a()V,fb.Fmt,,,,,%d", first),
                    String.format(Locale.ROOT, "9,new,fb.Pod,b()V,fb.Fmt,,,,,%d", second)
                ).run()
            ),
            new Code(Collections.emptyList(), new FakeApp(dir)),
            "fb"
        ).iterator().next().print(json);
        MatcherAssert.assertThat(
            "does not count the objects of the class that all sites allocated",
            new JSONObject(json.endObject().toString()).getLong("class-objects"),
            Matchers.is((long) first + second)
        );
    }

    @Test
    void countsObjectsOfClassFromCallersOutsideLibrary(@TempDir final Path dir) throws IOException {
        final int inside = ThreadLocalRandom.current().nextInt(1, 100_000);
        final int outside = ThreadLocalRandom.current().nextInt(1, 100_000);
        final JSONStringer json = new JSONStringer();
        json.object();
        new ProbedSites(
            "Mill 3.2",
            Collections.singletonList(
                new ProbedRun(
                    dir,
                    String.format(Locale.ROOT, "5,new,fb.Mill,a()V,fb.Fmt,,,,,%d", inside),
                    String.format(Locale.ROOT, "6,new,зз.Out,b()V,fb.Fmt,,,,,%d", outside)
                ).run()
            ),
            new Code(Collections.emptyList(), new FakeApp(dir)),
            "fb"
        ).iterator().next().print(json);
        MatcherAssert.assertThat(
            "does not count the objects of the class that callers outside the library allocated",
            new JSONObject(json.endObject().toString()).getLong("class-objects"),
            Matchers.is((long) inside + outside)
        );
    }
}
