package filter.premise;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

final class InequalityTest {

    @Test
    void acceptsGeneratedNumberBelowItsBound(@TempDir final Path dir) throws IOException {
        Files.write(
            dir.resolve("ŭ-max.tex"),
            String.format(Locale.ROOT, "%.1f%%", ThreadLocalRandom.current().nextDouble(0, 49))
                .getBytes(StandardCharsets.UTF_8)
        );
        Assertions.assertDoesNotThrow(
            new Inequality("ŭ-max < 50", dir)::affirm,
            "rejects a generated number below its bound"
        );
    }

    @Test
    void rejectsGeneratedNumberAboveItsBound(@TempDir final Path dir) throws IOException {
        Files.write(
            dir.resolve("ŭ-max.tex"),
            String.format(Locale.ROOT, "%.1f%%", ThreadLocalRandom.current().nextDouble(51, 99))
                .getBytes(StandardCharsets.UTF_8)
        );
        Assertions.assertThrows(
            IllegalStateException.class,
            new Inequality("ŭ-max < 50", dir)::affirm,
            "does not reject a generated number above its bound"
        );
    }

    @Test
    void acceptsGeneratedZeroRoundedToOneDecimal(@TempDir final Path dir) throws IOException {
        Files.write(dir.resolve("ż-bytes.tex"), "0.0%\n".getBytes(StandardCharsets.UTF_8));
        Assertions.assertDoesNotThrow(
            new Inequality("ż-bytes == 0", dir)::affirm,
            "rejects a generated zero that is rounded to one decimal"
        );
    }

    @Test
    void rejectsGeneratedFractionAsZero(@TempDir final Path dir) throws IOException {
        Files.write(
            dir.resolve("ż-bytes.tex"),
            String.format(Locale.ROOT, "%.1f%%%n", ThreadLocalRandom.current().nextDouble(0.1, 0.9))
                .getBytes(StandardCharsets.UTF_8)
        );
        Assertions.assertThrows(
            IllegalStateException.class,
            new Inequality("ż-bytes == 0", dir)::affirm,
            "does not reject a generated fraction of a byte as zero"
        );
    }

    @Test
    void explainsBrokenPremiseByGeneratedNumbers(@TempDir final Path dir) throws IOException {
        Files.write(dir.resolve("ĝ-cover.tex"), "4%".getBytes(StandardCharsets.UTF_8));
        Files.write(dir.resolve("ĝ-busy.tex"), "3%\n".getBytes(StandardCharsets.UTF_8));
        MatcherAssert.assertThat(
            "does not explain a broken premise by the numbers that it read",
            Assertions.assertThrows(
                IllegalStateException.class,
                new Inequality("ĝ-cover  <  ĝ-busy", dir)::affirm
            ).getMessage(),
            Matchers.equalTo("Premise 'ĝ-cover  <  ĝ-busy' fails, since it reads '4 < 3'")
        );
    }

    @Test
    void multipliesGeneratedNumber(@TempDir final Path dir) throws IOException {
        Files.write(dir.resolve("ŝ.tex"), "2%".getBytes(StandardCharsets.UTF_8));
        Files.write(dir.resolve("ŧ.tex"), "3%".getBytes(StandardCharsets.UTF_8));
        Assertions.assertThrows(
            IllegalStateException.class,
            new Inequality("ŝ * 2 < ŧ", dir)::affirm,
            "does not multiply a generated number before it compares"
        );
    }

    @Test
    void dividesGeneratedNumber(@TempDir final Path dir) throws IOException {
        Files.write(dir.resolve("ŝ.tex"), "2%".getBytes(StandardCharsets.UTF_8));
        Files.write(dir.resolve("ŧ.tex"), "3%".getBytes(StandardCharsets.UTF_8));
        Assertions.assertThrows(
            IllegalStateException.class,
            new Inequality("ŝ < ŧ / 2", dir)::affirm,
            "does not divide a generated number before it compares"
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {"3 < 4.5", "4 <= 4", "7 > 6.9", "0 >= 0", "17 == 17.0", "2 != 3"})
    void acceptsTrueComparison(final String line, @TempDir final Path dir) {
        Assertions.assertDoesNotThrow(
            new Inequality(line, dir)::affirm,
            "rejects a true comparison"
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {"4.5 < 3", "5 <= 4", "6.9 > 7", "0 >= 1", "17 == 18", "2 != 2"})
    void rejectsFalseComparison(final String line, @TempDir final Path dir) {
        Assertions.assertThrows(
            IllegalStateException.class,
            new Inequality(line, dir)::affirm,
            "does not reject a false comparison"
        );
    }

    @Test
    void rejectsGeneratedTextThatIsNoNumber(@TempDir final Path dir) throws IOException {
        Files.write(dir.resolve("ŵ-name.tex"), "only in Ŵ 1.1.6%".getBytes(StandardCharsets.UTF_8));
        Assertions.assertThrows(
            IllegalStateException.class,
            new Inequality("ŵ-name > 0", dir)::affirm,
            "does not reject a generated text that is no number"
        );
    }

    @Test
    void rejectsMissingFragment(@TempDir final Path dir) {
        Assertions.assertThrows(
            IllegalStateException.class,
            new Inequality("ź-absent < 1", dir)::affirm,
            "does not reject a name that make did not generate"
        );
    }

    @Test
    void rejectsPremiseWithoutComparison(@TempDir final Path dir) {
        Assertions.assertThrows(
            IllegalStateException.class,
            new Inequality("3 4", dir)::affirm,
            "does not reject a premise without a comparison"
        );
    }

    @Test
    void rejectsPremiseWithDanglingOperator(@TempDir final Path dir) {
        Assertions.assertThrows(
            IllegalStateException.class,
            new Inequality("3 * < 4", dir)::affirm,
            "does not reject a premise with an operator that has no operand"
        );
    }
}
