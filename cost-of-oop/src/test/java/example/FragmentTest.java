package example;

import java.util.Properties;
import java.util.concurrent.ThreadLocalRandom;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

final class FragmentTest {

    @Test
    void printsRatioOfObjectsToProcedures() {
        final double procedural = ThreadLocalRandom.current().nextDouble(7.0, 91.0);
        final Properties timings = new Properties();
        timings.setProperty("procedural", String.valueOf(procedural));
        timings.setProperty("object-oriented", String.valueOf(procedural * 2.7));
        MatcherAssert.assertThat(
            "does not print how many times the objects run slower",
            new Fragment(timings, "ratio").text(),
            Matchers.equalTo("2.7%\n")
        );
    }

    @Test
    void printsRatioWithoutEscapeAnalysis() {
        final double procedural = ThreadLocalRandom.current().nextDouble(3.0, 57.0);
        final Properties timings = new Properties();
        timings.setProperty("procedural-noescape", String.valueOf(procedural));
        timings.setProperty("object-oriented-noescape", String.valueOf(procedural * 4.3));
        MatcherAssert.assertThat(
            "does not print the ratio measured without escape analysis",
            new Fragment(timings, "ratio-noescape").text(),
            Matchers.equalTo("4.3%\n")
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
            () -> new Fragment(new Properties(), "qwx-ratio").text(),
            "does not reject a name the measurement never recorded"
        );
    }
}
