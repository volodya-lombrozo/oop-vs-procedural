package filter.statistics;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class LinesTest {

    @Test
    void countsCodeLines(@TempDir final Path dir) throws IOException {
        final int total = ThreadLocalRandom.current().nextInt(1, 60);
        Files.write(
            Files.createDirectories(dir.resolve("src/main/java/ŝ")).resolve("Ŵ.java"),
            IntStream.range(0, total)
                .mapToObj(i -> String.format("int ŵ%d = %d;", i, i))
                .collect(Collectors.joining("\n"))
                .getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "does not count every line of code",
            new Lines(dir).count(),
            Matchers.equalTo((long) total)
        );
    }

    @Test
    void skipsCommentsAndBlankLines(@TempDir final Path dir) throws IOException {
        Files.write(
            Files.createDirectories(dir.resolve("main/ж")).resolve("Ё.java"),
            "/**\n * Ёж.\n */\nclass Ё { // ü\n\n  // ö\n  /* ä */ int q;\n  /* ß\n  */\n}\n"
                .getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "counts a comment or a blank line as code",
            new Lines(dir).count(),
            Matchers.equalTo(3L)
        );
    }

    @Test
    void skipsTests(@TempDir final Path dir) throws IOException {
        Files.write(
            Files.createDirectories(dir.resolve("src/test/java/ŷ")).resolve("ŶTest.java"),
            "class ŶTest {\n}\n".getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "counts the lines of tests",
            new Lines(dir).count(),
            Matchers.equalTo(0L)
        );
    }
}
