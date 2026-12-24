package filter.statistics;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

final class ProductionFilesTest {

    @Test
    void walksFilesInOrderOfTheirPaths(@TempDir final Path dir) throws IOException {
        final List<Path> written = new ArrayList<>(0);
        for (int idx = ThreadLocalRandom.current().nextInt(40, 90); idx > 0; --idx) {
            written.add(
                Files.createFile(
                    Files.createDirectories(dir.resolve(UUID.randomUUID().toString().substring(0, 5)))
                        .resolve(String.format("Ж%s.java", UUID.randomUUID()))
                )
            );
        }
        final List<Path> walked = new ArrayList<>(0);
        new ProductionFiles(dir).forEach(walked::add);
        MatcherAssert.assertThat(
            "does not walk the source files in the order of their paths",
            walked,
            Matchers.equalTo(written.stream().sorted().collect(Collectors.toList()))
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {"log4j-perf", "http-server-tck", "spring-boot-docs", "framework-docs", "buildSrc"})
    void skipsModuleThatTheLibraryDoesNotShip(final String module, @TempDir final Path dir) throws IOException {
        final Path file = Files.createFile(
            Files.createDirectories(
                dir.resolve(String.format("ж%s/%s/src/main/java/org/ǅ", UUID.randomUUID(), module))
            ).resolve(String.format("Ф%s.java", UUID.randomUUID().toString().substring(0, 6)))
        );
        MatcherAssert.assertThat(
            String.format("keeps a file of the module '%s', which its library does not ship", module),
            new ProductionFiles(dir),
            Matchers.not(Matchers.hasItem(file))
        );
    }

    @Test
    void keepsModuleWhoseNameOnlyStartsWithThatOfOneNotShipped(@TempDir final Path dir) throws IOException {
        final Path file = Files.createFile(
            Files.createDirectories(
                dir.resolve(String.format("spring-boot-docs-ǆ%s/src/main/java/org/x", UUID.randomUUID()))
            ).resolve(String.format("Ꙋ%s.java", UUID.randomUUID().toString().substring(0, 8)))
        );
        MatcherAssert.assertThat(
            "drops a file of a module whose name only starts with that of a module not shipped",
            new ProductionFiles(dir),
            Matchers.hasItem(file)
        );
    }
}
