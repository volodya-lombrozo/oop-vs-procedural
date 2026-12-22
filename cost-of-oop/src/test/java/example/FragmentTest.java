package example;

import java.util.Properties;
import java.util.concurrent.ThreadLocalRandom;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

final class FragmentTest {

    @Test
    void printsBytesThatOneIterationAllocates() {
        final long bytes = ThreadLocalRandom.current().nextLong(17L, 9_000L);
        final Properties allocations = new Properties();
        allocations.setProperty(
            "object-oriented-noescape",
            String.valueOf(bytes + 0.0137)
        );
        MatcherAssert.assertThat(
            "does not print the bytes that one iteration of the loop allocates",
            new Fragment(allocations, "bytes-object-oriented-noescape").text(),
            Matchers.equalTo(String.format("%d.0%%%n", bytes))
        );
    }

    @Test
    void printsZeroBytesForHarnessNoise() {
        final Properties allocations = new Properties();
        allocations.setProperty(
            "procedural",
            String.valueOf(ThreadLocalRandom.current().nextDouble(1.0e-7, 4.0e-6))
        );
        MatcherAssert.assertThat(
            "does not round the few bytes of the harness down to zero bytes per iteration",
            new Fragment(allocations, "bytes-procedural").text(),
            Matchers.equalTo("0.0%\n")
        );
    }

    @Test
    void printsMeasuredSetting() {
        final Properties allocations = new Properties();
        allocations.setProperty("jvm", "Zulu 31.0.4 on riscv64");
        MatcherAssert.assertThat(
            "does not print the setting the measurement recorded",
            new Fragment(allocations, "jvm").text(),
            Matchers.equalTo("Zulu 31.0.4 on riscv64%\n")
        );
    }

    @Test
    void escapesUnderscoreOfArchitecture() {
        final Properties allocations = new Properties();
        allocations.setProperty("jvm", "Zulu 19.0.8 (build 19, x86_64)");
        MatcherAssert.assertThat(
            "does not escape the underscore that LaTeX rejects outside of math",
            new Fragment(allocations, "jvm").text(),
            Matchers.equalTo("Zulu 19.0.8 (build 19, x86\\_64)%\n")
        );
    }

    @Test
    void rejectsUnknownName() {
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> new Fragment(new Properties(), "bytes-qwx").text(),
            "does not reject a name the measurement never recorded"
        );
    }
}
