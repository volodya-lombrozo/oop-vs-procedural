package filter.statistics;

import java.io.IOException;
import java.io.StringReader;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class StatisticsCaseWithModifiersTest {

    @Test
    void countsCallsOfStaticMethodByItsBytecode(@TempDir final Path dir) throws IOException {
        final int count = ThreadLocalRandom.current().nextInt(1, 100_000);
        MatcherAssert.assertThat(
            "does not count the calls of a generic static method that the JAR compiles",
            new StatisticsCaseWithModifiers(
                "Хвоя 1.0",
                () -> new StringReader(
                    String.format(
                        Locale.ROOT,
                        "\"Method\",\"Time (ms)\",\"Avg. Time (ms)\",\"Own Time (ms)\",\"Count\"%n\"bz.Pine.first(List) Pine.java\",\"1\",\"1\",\"0\",\"%d\"%n",
                        count
                    )
                ),
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "bz/Pine",
                        "package bz; final class Pine { static <T> T first(java.util.List<T> all) { return all.get(0); } }"
                    ).path()
                ),
                "bz"
            ).cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem(String.format("Static Package-Private Methods=%d", count))
        );
    }

    @Test
    void countsCallsMissingFromBytecodeAsNotFound(@TempDir final Path dir) throws IOException {
        final int count = ThreadLocalRandom.current().nextInt(1, 100_000);
        MatcherAssert.assertThat(
            "does not count the calls of a method that no JAR compiles as not found",
            new StatisticsCaseWithModifiers(
                "Мох 2.1",
                () -> new StringReader(
                    String.format(
                        Locale.ROOT,
                        "\"Method\",\"Time (ms)\",\"Avg. Time (ms)\",\"Own Time (ms)\",\"Count\"%n\"cy.Moss$$Proxy.grow() Moss.java\",\"1\",\"1\",\"0\",\"%d\"%n",
                        count
                    )
                ),
                Collections.singletonList(
                    new CompiledJar(dir, "cy/Moss", "package cy; class Moss { void grow() {} }").path()
                ),
                "cy"
            ).cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem(String.format("Not Found Methods=%d", count))
        );
    }

    @Test
    void countsQuieterOfTwoRowsWithSameTextAsBridge(@TempDir final Path dir) throws IOException {
        final int bridge = ThreadLocalRandom.current().nextInt(1, 50_000);
        MatcherAssert.assertThat(
            "does not count the quieter of two rows with the text of a method and its bridge as synthetic",
            new StatisticsCaseWithModifiers(
                "Чаша 0.4",
                () -> new StringReader(
                    String.format(
                        Locale.ROOT,
                        "\"Method\",\"Time (ms)\",\"Avg. Time (ms)\",\"Own Time (ms)\",\"Count\"%n\"tu.Cup.get() Cup.java\",\"1\",\"1\",\"0\",\"%d\"%n\"tu.Cup.get() Cup.java\",\"1\",\"1\",\"0\",\"%d\"%n",
                        bridge,
                        bridge + ThreadLocalRandom.current().nextInt(1, 50_000)
                    )
                ),
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "tu/Cup",
                        "package tu; final class Cup implements java.util.function.Supplier<String> { public String get() { return \"\"; } }"
                    ).path()
                ),
                "tu"
            ).cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem(String.format("Synthetic Methods=%d", bridge))
        );
    }
}
