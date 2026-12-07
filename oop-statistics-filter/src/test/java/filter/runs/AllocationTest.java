package filter.runs;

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
        AllocationTest.write(dir, "plain", 600, 3);
        AllocationTest.write(dir, "noescape", 1000, 4);
        AllocationTest.write(dir, "probed", 5, 1);
        Files.write(
            dir.resolve("probed.sites.csv"),
            "site,kind,caller,method,owner,name,descriptor,receiver,target,calls\n0,new,a.B,m()V,a.C,,,,,9\n"
                .getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "does not share the bytes per request that escape analysis removes",
            new Cell(new Allocation(
                "quiet-fox",
                new Run(dir, "plain"),
                new Run(dir, "noescape"),
                new Run(dir, "probed")
            ).cells(), "Removed Bytes, %").value(),
            Matchers.equalTo("20.0000")
        );
    }

    @Test
    void dividesAllocationsOfProgramByRequests(@TempDir final Path dir) throws IOException {
        AllocationTest.write(dir, "plain", 600, 3);
        AllocationTest.write(dir, "noescape", 1000, 4);
        AllocationTest.write(dir, "probed", 5, 2);
        Files.write(
            dir.resolve("probed.sites.csv"),
            "site,kind,caller,method,owner,name,descriptor,receiver,target,calls\n0,new,a.B,m()V,a.C,,,,,9\n1,new,ж.B,m()V,a.C,,,,,13\n2,static,a.B,m()V,a.C,f,()V,,,50\n"
                .getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "does not divide all allocations of the program by the requests that it served",
            new Cell(new Allocation(
                "loud-owl",
                new Run(dir, "plain"),
                new Run(dir, "noescape"),
                new Run(dir, "probed")
            ).cells(), "Allocations per Request").value(),
            Matchers.equalTo(11L)
        );
    }

    private static void write(final Path dir, final String mode, final long bytes, final int requests)
        throws IOException {
        Files.write(
            dir.resolve(String.format("%s.window.csv", mode)),
            String.format("start,stop,bytes\n1000,2000,%d\n", bytes).getBytes(StandardCharsets.UTF_8)
        );
        final StringBuilder jtl = new StringBuilder("timeStamp,elapsed\n");
        for (int idx = 0; idx < requests; ++idx) {
            jtl.append(1000 + idx).append(",1\n");
        }
        Files.write(dir.resolve(String.format("%s.jtl", mode)), jtl.toString().getBytes(StandardCharsets.UTF_8));
    }
}
