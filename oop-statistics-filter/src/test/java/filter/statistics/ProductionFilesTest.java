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
}
