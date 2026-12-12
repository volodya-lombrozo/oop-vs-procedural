package filter.runs;

import filter.csv.Sheet;
import filter.tex.Libraries;
import filter.tex.TexAllocationRows;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class AllocationTest {

    @Test
    void sharesBytesThatEscapeAnalysisRemoves(@TempDir final Path dir) throws IOException {
        AllocationTest.write(dir, "plain-1", 600, 3);
        AllocationTest.write(dir, "noescape-1", 1000, 4);
        AllocationTest.write(dir, "probed-1", 5, 1);
        AllocationTest.sites(dir, "probed-1", "0,new,a.B,m()V,a.C,,,,,9\n");
        MatcherAssert.assertThat(
            "does not share the bytes per request that escape analysis removes",
            new Cell(new Allocation(
                "quiet-fox",
                new Series(dir, "plain", 1),
                new Series(dir, "noescape", 1),
                new Series(dir, "probed", 1)
            ).cells(), "Removed Bytes, %").value(),
            Matchers.equalTo("20.0000")
        );
    }

    @Test
    void sharesRemovedBytesBetweenMeansOfRuns(@TempDir final Path dir) throws IOException {
        AllocationTest.write(dir, "plain-1", 600, 3);
        AllocationTest.write(dir, "plain-2", 1400, 5);
        AllocationTest.write(dir, "noescape-1", 1200, 4);
        AllocationTest.write(dir, "noescape-2", 680, 2);
        AllocationTest.write(dir, "probed-1", 5, 1);
        AllocationTest.sites(dir, "probed-1", "0,new,a.B,m()V,a.C,,,,,9\n");
        MatcherAssert.assertThat(
            "does not compare the mean bytes per request of the runs with escape analysis and without it",
            new Cell(new Allocation(
                "pale-ibis",
                new Series(dir, "plain", 2),
                new Series(dir, "noescape", 2),
                new Series(dir, "probed", 1)
            ).cells(), "Removed Bytes, %").value(),
            Matchers.equalTo("25.0000")
        );
    }

    @Test
    void findsLeastThatRunsAllowEscapeAnalysisToRemove(@TempDir final Path dir) throws IOException {
        AllocationTest.write(dir, "plain-1", 600, 3);
        AllocationTest.write(dir, "plain-2", 1400, 5);
        AllocationTest.write(dir, "noescape-1", 1200, 4);
        AllocationTest.write(dir, "noescape-2", 680, 2);
        AllocationTest.write(dir, "probed-1", 5, 1);
        AllocationTest.sites(dir, "probed-1", "0,new,a.B,m()V,a.C,,,,,9\n");
        MatcherAssert.assertThat(
            "does not compare the heaviest run with escape analysis with the lightest run without it",
            new Cell(new Allocation(
                "pale-ibis",
                new Series(dir, "plain", 2),
                new Series(dir, "noescape", 2),
                new Series(dir, "probed", 1)
            ).cells(), "Least Removed Bytes, %").value(),
            Matchers.equalTo("6.6667")
        );
    }

    @Test
    void findsMostThatRunsAllowEscapeAnalysisToRemove(@TempDir final Path dir) throws IOException {
        AllocationTest.write(dir, "plain-1", 600, 3);
        AllocationTest.write(dir, "plain-2", 1400, 5);
        AllocationTest.write(dir, "noescape-1", 1200, 4);
        AllocationTest.write(dir, "noescape-2", 680, 2);
        AllocationTest.write(dir, "probed-1", 5, 1);
        AllocationTest.sites(dir, "probed-1", "0,new,a.B,m()V,a.C,,,,,9\n");
        MatcherAssert.assertThat(
            "does not compare the lightest run with escape analysis with the heaviest run without it",
            new Cell(new Allocation(
                "pale-ibis",
                new Series(dir, "plain", 2),
                new Series(dir, "noescape", 2),
                new Series(dir, "probed", 1)
            ).cells(), "Most Removed Bytes, %").value(),
            Matchers.equalTo("41.1765")
        );
    }

    @Test
    void dividesAllocationsOfProgramByRequests(@TempDir final Path dir) throws IOException {
        AllocationTest.write(dir, "plain-1", 600, 3);
        AllocationTest.write(dir, "noescape-1", 1000, 4);
        AllocationTest.write(dir, "probed-1", 5, 2);
        AllocationTest.sites(
            dir, "probed-1",
            "0,new,a.B,m()V,a.C,,,,,9\n1,new,ж.B,m()V,a.C,,,,,13\n2,static,a.B,m()V,a.C,f,()V,,,50\n"
        );
        MatcherAssert.assertThat(
            "does not divide all allocations of the program by the requests that it served",
            new Cell(new Allocation(
                "loud-owl",
                new Series(dir, "plain", 1),
                new Series(dir, "noescape", 1),
                new Series(dir, "probed", 1)
            ).cells(), "Allocations per Request").value(),
            Matchers.equalTo(11L)
        );
    }

    @Test
    void averagesAllocationsOverProbedRuns(@TempDir final Path dir) throws IOException {
        AllocationTest.write(dir, "plain-1", 600, 3);
        AllocationTest.write(dir, "noescape-1", 1000, 4);
        AllocationTest.write(dir, "probed-1", 5, 2);
        AllocationTest.sites(dir, "probed-1", "0,new,a.B,m()V,a.C,,,,,22\n");
        AllocationTest.write(dir, "probed-2", 5, 3);
        AllocationTest.sites(dir, "probed-2", "0,new,a.B,m()V,a.C,,,,,57\n");
        MatcherAssert.assertThat(
            "does not average the allocations per request over the probed runs",
            new Cell(new Allocation(
                "loud-owl",
                new Series(dir, "plain", 1),
                new Series(dir, "noescape", 1),
                new Series(dir, "probed", 2)
            ).cells(), "Allocations per Request").value(),
            Matchers.equalTo(15L)
        );
    }

    @Test
    void namesColumnsThatTableOfAllocationsFinds(@TempDir final Path dir) throws IOException {
        AllocationTest.write(dir, "plain-1", 600, 3);
        AllocationTest.write(dir, "plain-2", 1400, 5);
        AllocationTest.write(dir, "noescape-1", 1200, 4);
        AllocationTest.write(dir, "noescape-2", 680, 2);
        AllocationTest.write(dir, "probed-1", 5, 2);
        AllocationTest.sites(dir, "probed-1", "0,new,a.B,m()V,a.C,,,,,34\n");
        MatcherAssert.assertThat(
            "does not name its columns as the table of allocations asks for them",
            new TexAllocationRows(
                new Libraries(
                    new Sheet(
                        new Allocation(
                            "mossy-ørn",
                            new Series(dir, "plain", 2),
                            new Series(dir, "noescape", 2),
                            new Series(dir, "probed", 1)
                        )
                    )
                )
            ).text(),
            Matchers.containsString("mossy-ørn & 4 & 240 & 3 & 320 & 25.0 & 6.7 & 41.2 & 17 \\\\")
        );
    }

    private static void sites(final Path dir, final String mode, final String rows) throws IOException {
        Files.write(
            dir.resolve(String.format("%s.sites.csv", mode)),
            String.format("site,kind,caller,method,owner,name,descriptor,receiver,target,calls\n%s", rows)
                .getBytes(StandardCharsets.UTF_8)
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
