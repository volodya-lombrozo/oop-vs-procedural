package filter.statistics;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.ThreadLocalRandom;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class SourceIndexTest {

    @Test
    void findsFileByTailOfItsPath(@TempDir final Path dir) throws IOException {
        final String name = String.format("Фон%d", ThreadLocalRandom.current().nextInt(1, 100_000));
        final Path file = this.file(dir, String.format("core/src/main/java/org/x/%s.java", name));
        MatcherAssert.assertThat(
            "does not find the file by the package and the name that a class gives",
            new SourceIndex(dir).files().get(String.format("org/x/%s.java", name)),
            Matchers.equalTo(file)
        );
    }

    @Test
    void dropsTailThatTwoFilesShare(@TempDir final Path dir) throws IOException {
        final String name = String.format("Тень%d", ThreadLocalRandom.current().nextInt(1, 100_000));
        this.file(dir, String.format("a-mod/src/main/java/org/x/%s.java", name));
        this.file(dir, String.format("b-mod/src/main/java/org/x/%s.java", name));
        MatcherAssert.assertThat(
            "gives one of two files that share the tail of their paths",
            new SourceIndex(dir).files(),
            Matchers.not(Matchers.hasKey(String.format("org/x/%s.java", name)))
        );
    }

    @Test
    void dropsTailThatThreeFilesShare(@TempDir final Path dir) throws IOException {
        final String name = String.format("Луч%d", ThreadLocalRandom.current().nextInt(1, 100_000));
        this.file(dir, String.format("a/org/y/%s.java", name));
        this.file(dir, String.format("b/org/y/%s.java", name));
        this.file(dir, String.format("c/org/y/%s.java", name));
        MatcherAssert.assertThat(
            "gives one of three files that share the tail of their paths",
            new SourceIndex(dir).files(),
            Matchers.not(Matchers.hasKey(String.format("org/y/%s.java", name)))
        );
    }

    @Test
    void keepsLongerTailWhenShorterOneIsShared(@TempDir final Path dir) throws IOException {
        final String name = String.format("Пар%d", ThreadLocalRandom.current().nextInt(1, 100_000));
        final Path file = this.file(dir, String.format("one/org/p/%s.java", name));
        this.file(dir, String.format("two/org/q/%s.java", name));
        MatcherAssert.assertThat(
            "does not find the file by its package when another package holds a file of the same name",
            new SourceIndex(dir).files().get(String.format("org/p/%s.java", name)),
            Matchers.equalTo(file)
        );
    }

    @Test
    void leavesTestFilesOut(@TempDir final Path dir) throws IOException {
        final String name = String.format("Сон%d", ThreadLocalRandom.current().nextInt(1, 100_000));
        this.file(dir, String.format("src/test/java/org/t/%s.java", name));
        MatcherAssert.assertThat(
            "indexes a file of the tests",
            new SourceIndex(dir).files(),
            Matchers.not(Matchers.hasKey(String.format("org/t/%s.java", name)))
        );
    }

    @Test
    void keepsTailThatTwoFilesShareAmongTails(@TempDir final Path dir) throws IOException {
        final String name = String.format("Мох%d", ThreadLocalRandom.current().nextInt(1, 100_000));
        this.file(dir, String.format("a-mod/src/main/java/org/z/%s.java", name));
        this.file(dir, String.format("b-mod/src/main/java/org/z/%s.java", name));
        MatcherAssert.assertThat(
            "drops a tail that two files share from the tails of the sources",
            new SourceIndex(dir).tails(),
            Matchers.hasItem(String.format("org/z/%s.java", name))
        );
    }

    @Test
    void leavesTestFilesOutOfTails(@TempDir final Path dir) throws IOException {
        final String name = String.format("Сок%d", ThreadLocalRandom.current().nextInt(1, 100_000));
        this.file(dir, String.format("src/test/java/org/u/%s.java", name));
        MatcherAssert.assertThat(
            "gives a tail of a file of the tests",
            new SourceIndex(dir).tails(),
            Matchers.not(Matchers.hasItem(String.format("org/u/%s.java", name)))
        );
    }

    private Path file(final Path dir, final String path) throws IOException {
        final Path file = dir.resolve(path);
        Files.createDirectories(file.getParent());
        Files.write(file, "class X {}".getBytes(StandardCharsets.UTF_8));
        return file;
    }
}
