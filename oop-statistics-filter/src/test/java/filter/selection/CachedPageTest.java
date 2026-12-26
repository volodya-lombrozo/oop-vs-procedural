package filter.selection;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class CachedPageTest {

    @Test
    void readsTextOfOriginWhenFileIsAbsent(@TempDir final Path dir) {
        MatcherAssert.assertThat(
            "does not read the text of the origin when the file is absent",
            new CachedPage(() -> "## Ŵeb\n* [Ĵoob](https://ĵ.example)\n", dir.resolve("ä7c.md")).text(),
            Matchers.equalTo("## Ŵeb\n* [Ĵoob](https://ĵ.example)\n")
        );
    }

    @Test
    void keepsTextOfOriginInFile(@TempDir final Path dir) throws IOException {
        final Path file = dir.resolve("q9/ž.md");
        new CachedPage(() -> "* [Ŝpark](https://ŝ.example) — μ\n", file).text();
        MatcherAssert.assertThat(
            "does not keep the text of the origin in the file",
            new String(Files.readAllBytes(file), StandardCharsets.UTF_8),
            Matchers.equalTo("* [Ŝpark](https://ŝ.example) — μ\n")
        );
    }

    @Test
    void readsFileWithoutOriginWhenFileExists(@TempDir final Path dir) throws IOException {
        final Path file = Files.write(dir.resolve("3fö.md"), "## Ŧools\n".getBytes(StandardCharsets.UTF_8));
        MatcherAssert.assertThat(
            "does not read the file without the origin when the file exists",
            new CachedPage(
                () -> {
                    throw new IllegalStateException("The origin was read although the file exists");
                },
                file
            ).text(),
            Matchers.equalTo("## Ŧools\n")
        );
    }

    @Test
    void leavesNoFileWhenOriginFails(@TempDir final Path dir) {
        final Path file = dir.resolve("e5ŋ.md");
        try {
            new CachedPage(
                () -> {
                    throw new IllegalStateException("The page answers with the status 503");
                },
                file
            ).text();
        } catch (final IllegalStateException ex) {
        }
        MatcherAssert.assertThat(
            "does not leave the directory empty when the origin fails",
            dir.toFile().list(),
            Matchers.emptyArray()
        );
    }
}
