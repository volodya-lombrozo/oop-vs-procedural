package filter.premise;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class PremisesTest {

    @Test
    void skipsCommentsAndBlankLines(@TempDir final Path dir) throws IOException {
        final Path file = dir.resolve("þremises.txt");
        Files.write(file, "# ŵ-absent < 0\n\n   \n  # 1 > 2\n".getBytes(StandardCharsets.UTF_8));
        Assertions.assertDoesNotThrow(
            new Premises(file, dir)::affirm,
            "affirms a comment or a blank line as a premise"
        );
    }

    @Test
    void rejectsBrokenPremiseAmongHeldOnes(@TempDir final Path dir) throws IOException {
        final Path file = dir.resolve("þremises.txt");
        Files.write(dir.resolve("ň-count.tex"), "30%".getBytes(StandardCharsets.UTF_8));
        Files.write(file, "# ň\nň-count > 7\nň-count < 29\n2 != 3\n".getBytes(StandardCharsets.UTF_8));
        Assertions.assertThrows(
            IllegalStateException.class,
            new Premises(file, dir)::affirm,
            "does not reject a broken premise among the ones that hold"
        );
    }

    @Test
    void rejectsMissingFile(@TempDir final Path dir) {
        Assertions.assertThrows(
            IllegalStateException.class,
            new Premises(dir.resolve("ăbsent.txt"), dir)::affirm,
            "does not reject a file of premises that does not exist"
        );
    }
}
