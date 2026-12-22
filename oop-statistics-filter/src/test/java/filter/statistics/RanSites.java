package filter.statistics;

import filter.app.FakeApp;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/**
 * Allocation sites of one library that ran in a probed run, some of them allocating a class
 * whose source the library holds and the others a class that no JAR compiles, written into
 * a temporary directory, as a fixture for the tests that draw cases from sites.
 */
public final class RanSites {

    private final Path dir;

    private final int sourced;

    private final int bare;

    public RanSites(final Path dir, final int sourced, final int bare) {
        this.dir = dir;
        this.sourced = sourced;
        this.bare = bare;
    }

    public List<Site> list() throws IOException {
        final Path home = Files.createTempDirectory(this.dir, "sites");
        final String source = String.join(
            "\n",
            "package dr;",
            "final class Fmt {",
            "    int show() {",
            "        return 1;",
            "    }",
            "}",
            "public final class Use {",
            IntStream.range(0, this.sourced)
                .mapToObj(index -> String.format("    int m%d() {%n        return new Fmt().show();%n    }", index))
                .collect(Collectors.joining("\n")),
            "}"
        );
        return StreamSupport.stream(
            new ProbedSites(
                "Use 1.0",
                Collections.singletonList(
                    new ProbedRun(
                        Files.createTempDirectory(home, "run"),
                        Stream.concat(
                            IntStream.range(0, this.sourced).mapToObj(
                                index -> String.format(Locale.ROOT, "%d,new,dr.Use,m%d()I,dr.Fmt,,,,,%d", index, index, index + 1)
                            ),
                            IntStream.range(0, this.bare).mapToObj(
                                index -> String.format(Locale.ROOT, "%d,new,dr.Use,g%d()V,dr.Gone,,,,,%d", index, index, index + 1)
                            )
                        ).toArray(String[]::new)
                    ).run()
                ),
                new Code(
                    Collections.singletonList(new CompiledJar(home, "dr/Use", source).path()),
                    new FakeApp(new SourceTree(home, "dr/Use.java", source).path())
                ),
                "dr"
            ).spliterator(),
            false
        ).collect(Collectors.toList());
    }
}
