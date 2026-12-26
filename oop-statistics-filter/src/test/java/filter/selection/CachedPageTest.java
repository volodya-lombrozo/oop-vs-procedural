package filter.selection;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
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
        Assertions.assertThrows(
            IllegalStateException.class,
            new CachedPage(
                () -> {
                    throw new IllegalStateException("The page answers with the status 503");
                },
                dir.resolve("e5ŋ.md")
            )::text,
            "does not fail when the origin fails"
        );
        MatcherAssert.assertThat(
            "does not leave the directory empty when the origin fails",
            dir.toFile().list(),
            Matchers.emptyArray()
        );
    }

    @Test
    void leavesNoPartFileWhenMoveFails(@TempDir final Path dir) {
        final Path file = dir.resolve("ŧ4k.md");
        Assertions.assertThrows(
            IllegalStateException.class,
            new CachedPage(
                () -> {
                    try {
                        Files.write(
                            Files.createDirectories(file).resolve("ŷ.txt"),
                            "ŝ".getBytes(StandardCharsets.UTF_8)
                        );
                    } catch (final IOException ex) {
                        throw new IllegalStateException("Cannot block the move into the file", ex);
                    }
                    return "## Ĝraphs\n* [Ĵung](https://ĵ.example)\n";
                },
                file
            )::text,
            "does not fail when the move into the file fails"
        );
        MatcherAssert.assertThat(
            "does not leave the directory free of temporary files when the move fails",
            dir.toFile().list((parent, name) -> name.endsWith(".part")),
            Matchers.emptyArray()
        );
    }
}
