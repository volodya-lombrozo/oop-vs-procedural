package filter.statistics;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class UnsourcedClassesTest {

    @Test
    void namesClassThatNoProductionSourceDeclares(@TempDir final Path dir) throws IOException {
        final String name = String.format("HikariProxy%d", ThreadLocalRandom.current().nextInt(1, 100_000));
        final String source = "package qa; public class Связь { public int open(int x) { return x; } }";
        MatcherAssert.assertThat(
            "does not name a class that no production source declares",
            new UnsourcedClasses(
                Arrays.asList(
                    new CompiledJar(dir, "qa/Связь", source).path(),
                    new CompiledJar(
                        dir, String.format("qa/%s", name), String.format("package qa; final class %s { }", name)
                    ).path()
                ),
                new SourceTree(dir, "qa/Связь.java", source).path()
            ).names(),
            Matchers.contains(String.format("qa.%s", name))
        );
    }

    @Test
    void leavesOutNestedClassWhoseFileHasSource(@TempDir final Path dir) throws IOException {
        final String source = "package qb; final class Ящик { static final class Крышка { } }";
        final List<Path> jars = Collections.singletonList(new CompiledJar(dir, "qb/Ящик", source).path());
        MatcherAssert.assertThat(
            "names a nested class whose file has a production source",
            new UnsourcedClasses(jars, new SourceTree(dir, "qb/Ящик.java", source).path()).names(),
            Matchers.empty()
        );
    }

    @Test
    void rejectsJarsWhoseClassesAllLackSource(@TempDir final Path dir) throws IOException {
        final UnsourcedClasses classes = new UnsourcedClasses(
            Collections.singletonList(
                new CompiledJar(dir, "qc/Колесо", "package qc; final class Колесо { }").path()
            ),
            new SourceTree(dir, "other/Thing.java", "package other; class Thing { }").path()
        );
        Assertions.assertThrows(
            IllegalStateException.class,
            classes::names,
            "does not reject JARs whose classes no production source declares"
        );
    }
}
