package filter.runs;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Random;
import java.util.stream.Collectors;
import java.util.stream.LongStream;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class RunTest {

    @Test
    void countsRequestsInsideWindow(@TempDir final Path dir) throws IOException {
        final long inside = new Random().nextInt(50) + 1;
        Files.write(
            dir.resolve("plain.window.csv"),
            "start,stop,bytes\n1796609869000,1796609879000,77\n".getBytes(StandardCharsets.UTF_8)
        );
        Files.write(
            dir.resolve("plain.jtl"),
            LongStream.range(0, inside)
                .mapToObj(idx -> String.format("%d,5,GET,200,OK,User 1-1,text,true,,9,0,1,1,null,5,0,0", 1796609869000L + idx))
                .collect(
                    Collectors.joining(
                        "\n",
                        "timeStamp,elapsed,label,responseCode,responseMessage,threadName,dataType,success,failureMessage,bytes,sentBytes,grpThreads,allThreads,URL,Latency,IdleTime,Connect\n1796609868999,5,GET,200,OK,User 1-1,text,true,,9,0,1,1,null,5,0,0\n",
                        "\n1796609879001,5,GET,200,OK,User 1-1,text,true,,9,0,1,1,null,5,0,0\n"
                    )
                )
                .getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "does not count only the requests that started inside the window",
            new Run(dir, "plain").requests(),
            Matchers.equalTo(inside)
        );
    }

    @Test
    void readsAllocatedBytesOfWindow(@TempDir final Path dir) throws IOException {
        final long bytes = new Random().nextInt(Integer.MAX_VALUE) + 1L;
        Files.write(
            dir.resolve("noescape.window.csv"),
            String.format("start,stop,bytes\n5,9,%d\n", bytes).getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "does not read the bytes that the program allocated in the window",
            new Run(dir, "noescape").bytes(),
            Matchers.equalTo(bytes)
        );
    }

    @Test
    void rejectsRunWithoutRequests(@TempDir final Path dir) throws IOException {
        Files.write(
            dir.resolve("probed.window.csv"),
            "start,stop,bytes\n100,200,3\n".getBytes(StandardCharsets.UTF_8)
        );
        Files.write(
            dir.resolve("probed.jtl"),
            "timeStamp,elapsed\n300,1\n".getBytes(StandardCharsets.UTF_8)
        );
        final Run run = new Run(dir, "probed");
        Assertions.assertThrows(
            IllegalStateException.class,
            run::requests,
            "does not reject a run whose program served no request inside the window"
        );
    }

    @Test
    void measuresChangeOfResponseSizeBetweenEndsOfWindow(@TempDir final Path dir) throws IOException {
        final int early = new Random().nextInt(900) + 100;
        final int late = early + new Random().nextInt(900) + 1;
        Files.write(
            dir.resolve("traced-3.window.csv"),
            "start,stop,bytes\n5000,6000,1\n".getBytes(StandardCharsets.UTF_8)
        );
        Files.write(
            dir.resolve("traced-3.jtl"),
            String.format(
                "timeStamp,label,bytes\n4999,GET,77777\n5000,GET,%d\n5099,GET,%d\n5100,GET,88888\n5900,GET,99999\n5901,GET,%d\n6000,GET,%d\n6001,GET,66666\n",
                early - 7, early + 7, late + 13, late - 13
            ).getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "does not compare the mean sizes of responses in the first and the last tenth of the window",
            new Run(dir, "traced-3").drift(),
            Matchers.closeTo(100.0 * (late - early) / early, 1.0e-9)
        );
    }

    @Test
    void measuresShrinkingResponsesAsDrift(@TempDir final Path dir) throws IOException {
        final int late = new Random().nextInt(900) + 100;
        Files.write(
            dir.resolve("plain.window.csv"),
            "start,stop,bytes\n0,100,1\n".getBytes(StandardCharsets.UTF_8)
        );
        Files.write(
            dir.resolve("plain.jtl"),
            String.format(Locale.ROOT, "timeStamp,label,bytes\n3,ŝelect,%d\n97,ŝelect,%d\n", late * 4, late)
                .getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "does not report responses that shrink as a change of their size",
            new Run(dir, "plain").drift(),
            Matchers.closeTo(75.0, 1.0e-9)
        );
    }

    @Test
    void takesLargestChangeAmongLabels(@TempDir final Path dir) throws IOException {
        final int size = new Random().nextInt(900) + 100;
        Files.write(
            dir.resolve("probed.window.csv"),
            "start,stop,bytes\n0,1000,1\n".getBytes(StandardCharsets.UTF_8)
        );
        Files.write(
            dir.resolve("probed.jtl"),
            String.format(
                "timeStamp,label,bytes\n10,list,%d\n20,show,%d\n30,edit,%d\n950,list,%d\n960,show,%d\n970,edit,%d\n",
                size, size, 50_000, size, size * 3, 50_000
            ).getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "does not take the label whose responses changed their size the most",
            new Run(dir, "probed").drift(),
            Matchers.closeTo(200.0, 1.0e-9)
        );
    }

    @Test
    void seesNoDriftInResponsesWithoutBody(@TempDir final Path dir) throws IOException {
        Files.write(
            dir.resolve("noescape.window.csv"),
            "start,stop,bytes\n0,50,1\n".getBytes(StandardCharsets.UTF_8)
        );
        Files.write(
            dir.resolve("noescape.jtl"),
            "timeStamp,label,bytes\n1,Produce,0\n2,Produce,0\n48,Produce,0\n".getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "does not report zero for responses that carry no body at either end of the window",
            new Run(dir, "noescape").drift(),
            Matchers.equalTo(0.0)
        );
    }

    @Test
    void rejectsRunWithNoLabelAtBothEndsOfWindow(@TempDir final Path dir) throws IOException {
        Files.write(
            dir.resolve("plain.window.csv"),
            "start,stop,bytes\n0,1000,1\n".getBytes(StandardCharsets.UTF_8)
        );
        Files.write(
            dir.resolve("plain.jtl"),
            "timeStamp,label,bytes\n10,first,40\n500,first,40\n990,last,40\n".getBytes(StandardCharsets.UTF_8)
        );
        final Run run = new Run(dir, "plain");
        Assertions.assertThrows(
            IllegalStateException.class,
            run::drift,
            "does not reject a run where no kind of request shows at both ends of the window"
        );
    }
}
