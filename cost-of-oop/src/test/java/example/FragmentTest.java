package example;

import java.util.Properties;
import java.util.concurrent.ThreadLocalRandom;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

final class FragmentTest {

    @Test
    void printsMegabytesThatLoopAllocates() {
        final long megabytes = ThreadLocalRandom.current().nextLong(300L, 9_000L);
        final Properties allocations = new Properties();
        allocations.setProperty(
            "object-oriented-noescape",
            String.valueOf(megabytes * 1.0e6 + 611.18)
        );
        MatcherAssert.assertThat(
            "does not print the megabytes that one call of the loop allocates",
            new Fragment(allocations, "megabytes-object-oriented-noescape").text(),
            Matchers.equalTo(String.format("%d.0%%%n", megabytes))
        );
    }

    @Test
    void printsZeroMegabytesForHarnessNoise() {
        final Properties allocations = new Properties();
        allocations.setProperty(
            "procedural",
            String.valueOf(ThreadLocalRandom.current().nextDouble(120.0, 480.0))
        );
        MatcherAssert.assertThat(
            "does not round the few bytes of the harness down to zero megabytes",
            new Fragment(allocations, "megabytes-procedural").text(),
            Matchers.equalTo("0.0%\n")
        );
    }

    @Test
    void printsMeasuredSetting() {
        final Properties timings = new Properties();
        timings.setProperty("jvm", "Zulu 31.0.4 on riscv64");
        MatcherAssert.assertThat(
            "does not print the setting the measurement recorded",
            new Fragment(timings, "jvm").text(),
            Matchers.equalTo("Zulu 31.0.4 on riscv64%\n")
        );
    }

    @Test
    void escapesUnderscoreOfArchitecture() {
        final Properties timings = new Properties();
        timings.setProperty("jvm", "Zulu 19.0.8 (build 19, x86_64)");
        MatcherAssert.assertThat(
            "does not escape the underscore that LaTeX rejects outside of math",
            new Fragment(timings, "jvm").text(),
            Matchers.equalTo("Zulu 19.0.8 (build 19, x86\\_64)%\n")
        );
    }

    @Test
    void rejectsUnknownName() {
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> new Fragment(new Properties(), "megabytes-qwx").text(),
            "does not reject a name the measurement never recorded"
        );
    }
}
