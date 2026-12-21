package filter.runs;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class RemovalTest {

    @Test
    void sharesBytesThatEscapeAnalysisRemoves(@TempDir final Path dir) throws IOException {
        RemovalTest.write(dir, "wïth-1", 600, 3);
        RemovalTest.write(dir, "wïthout-1", 1000, 4);
        MatcherAssert.assertThat(
            "does not share the bytes per request that escape analysis removes",
            new Cell(
                new Removal("", new Series(dir, "wïth", 1), new Series(dir, "wïthout", 1)).cells(),
                "Removed Bytes, %"
            ).value(),
            Matchers.equalTo("20.0000")
        );
    }

    @Test
    void sharesRemovedBytesBetweenMeansOfRuns(@TempDir final Path dir) throws IOException {
        RemovalTest.write(dir, "wïth-1", 600, 3);
        RemovalTest.write(dir, "wïth-2", 1400, 5);
        RemovalTest.write(dir, "wïthout-1", 1200, 4);
        RemovalTest.write(dir, "wïthout-2", 680, 2);
        MatcherAssert.assertThat(
            "does not compare the mean bytes per request of the runs with escape analysis and without it",
            new Cell(
                new Removal("", new Series(dir, "wïth", 2), new Series(dir, "wïthout", 2)).cells(),
                "Removed Bytes, %"
            ).value(),
            Matchers.equalTo("25.0000")
        );
    }

    @Test
    void findsLeastThatRunsAllowEscapeAnalysisToRemove(@TempDir final Path dir) throws IOException {
        RemovalTest.write(dir, "wïth-1", 600, 3);
        RemovalTest.write(dir, "wïth-2", 1400, 5);
        RemovalTest.write(dir, "wïthout-1", 1200, 4);
        RemovalTest.write(dir, "wïthout-2", 680, 2);
        MatcherAssert.assertThat(
            "does not compare the heaviest run with escape analysis with the lightest run without it",
            new Cell(
                new Removal("", new Series(dir, "wïth", 2), new Series(dir, "wïthout", 2)).cells(),
                "Least Removed Bytes, %"
            ).value(),
            Matchers.equalTo("6.6667")
        );
    }

    @Test
    void findsMostThatRunsAllowEscapeAnalysisToRemove(@TempDir final Path dir) throws IOException {
        RemovalTest.write(dir, "wïth-1", 600, 3);
        RemovalTest.write(dir, "wïth-2", 1400, 5);
        RemovalTest.write(dir, "wïthout-1", 1200, 4);
        RemovalTest.write(dir, "wïthout-2", 680, 2);
        MatcherAssert.assertThat(
            "does not compare the lightest run with escape analysis with the heaviest run without it",
            new Cell(
                new Removal("", new Series(dir, "wïth", 2), new Series(dir, "wïthout", 2)).cells(),
                "Most Removed Bytes, %"
            ).value(),
            Matchers.equalTo("41.1765")
        );
    }

    @Test
    void averagesBytesOfRunsWithEscapeAnalysis(@TempDir final Path dir) throws IOException {
        RemovalTest.write(dir, "wïth-1", 600, 3);
        RemovalTest.write(dir, "wïth-2", 1400, 5);
        RemovalTest.write(dir, "wïthout-1", 1200, 4);
        RemovalTest.write(dir, "wïthout-2", 680, 2);
        MatcherAssert.assertThat(
            "does not average the bytes per request over the runs with escape analysis",
            new Cell(
                new Removal("", new Series(dir, "wïth", 2), new Series(dir, "wïthout", 2)).cells(),
                "Bytes On"
            ).value(),
            Matchers.equalTo(240L)
        );
    }

    @Test
    void averagesRequestsOfRunsWithoutEscapeAnalysis(@TempDir final Path dir) throws IOException {
        RemovalTest.write(dir, "wïth-1", 600, 3);
        RemovalTest.write(dir, "wïth-2", 1400, 5);
        RemovalTest.write(dir, "wïthout-1", 1200, 4);
        RemovalTest.write(dir, "wïthout-2", 680, 2);
        MatcherAssert.assertThat(
            "does not average the requests over the runs without escape analysis",
            new Cell(
                new Removal("", new Series(dir, "wïth", 2), new Series(dir, "wïthout", 2)).cells(),
                "Requests Off"
            ).value(),
            Matchers.equalTo(3L)
        );
    }

    @Test
    void namesColumnsAfterItsCompiler(@TempDir final Path dir) throws IOException {
        RemovalTest.write(dir, "wïth-1", 600, 3);
        RemovalTest.write(dir, "wïth-2", 1400, 5);
        RemovalTest.write(dir, "wïthout-1", 1200, 4);
        RemovalTest.write(dir, "wïthout-2", 680, 2);
        MatcherAssert.assertThat(
            "does not start the names of its columns with the name of its compiler",
            new Cell(
                new Removal("Grål ", new Series(dir, "wïth", 2), new Series(dir, "wïthout", 2)).cells(),
                "Grål Most Removed Bytes, %"
            ).value(),
            Matchers.equalTo("41.1765")
        );
    }

    @Test
    void averagesBytesThatEscapeAnalysisKeeps(@TempDir final Path dir) throws IOException {
        RemovalTest.write(dir, "wïth-1", 600, 3);
        RemovalTest.write(dir, "wïth-2", 1400, 5);
        MatcherAssert.assertThat(
            "does not average the bytes per request that the runs with escape analysis kept",
            new Removal("", new Series(dir, "wïth", 2), new Series(dir, "wïthout", 2)).kept(),
            Matchers.closeTo(240.0, 0.001)
        );
    }

    private static void write(final Path dir, final String mode, final long bytes, final int requests)
        throws IOException {
        Files.write(
            dir.resolve(String.format("%s.window.csv", mode)),
            String.format("start,stop,bytes\n1000,2000,%d\n", bytes).getBytes(StandardCharsets.UTF_8)
        );
        final StringBuilder jtl = new StringBuilder("timeStamp,success\n");
        for (int idx = 0; idx < requests; ++idx) {
            jtl.append(1000 + idx).append(",true\n");
        }
        Files.write(dir.resolve(String.format("%s.jtl", mode)), jtl.toString().getBytes(StandardCharsets.UTF_8));
    }
}
