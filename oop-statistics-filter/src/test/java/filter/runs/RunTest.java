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
    void rejectsWindowThatHoldsFailedRequest(@TempDir final Path dir) throws IOException {
        final long start = 1796609869000L + new Random().nextInt(9000);
        Files.write(
            dir.resolve("noescape-2.window.csv"),
            String.format("start,stop,bytes\n%d,%d,41\n", start, start + 700).getBytes(StandardCharsets.UTF_8)
        );
        Files.write(
            dir.resolve("noescape-2.jtl"),
            String.format(
                "timeStamp,elapsed,label,responseCode,responseMessage,threadName,dataType,success,failureMessage,bytes,sentBytes,grpThreads,allThreads,URL,Latency,IdleTime,Connect\n%d,5,Find owner,200,OK,User 1-1,text,true,,9,0,1,1,null,5,0,0\n%d,7,Add pet,200,OK,User 1-2,text,false,Test failed: code expected to equal 302,311,0,1,1,null,7,0,0\n%d,4,Find owner,200,OK,User 1-1,text,true,,9,0,1,1,null,4,0,0\n",
                start + 13, start + 1 + new Random().nextInt(600), start + 699
            ).getBytes(StandardCharsets.UTF_8)
        );
        final Run run = new Run(dir, "noescape-2");
        Assertions.assertThrows(
            IllegalStateException.class,
            run::requests,
            "does not reject a run with a request that failed inside the window, among those that succeeded"
        );
    }

    @Test
    void countsRequestsWhenFailedOnesStayOutsideWindow(@TempDir final Path dir) throws IOException {
        final long inside = new Random().nextInt(40) + 2;
        Files.write(
            dir.resolve("probed-3.window.csv"),
            "start,stop,bytes\n1796904988009,1796904989313,5\n".getBytes(StandardCharsets.UTF_8)
        );
        Files.write(
            dir.resolve("probed-3.jtl"),
            LongStream.range(0, inside)
                .mapToObj(idx -> String.format("%d,3,Select row,200,OK,User 1-4,text,true,,11,0,2,2,null,3,0,1", 1796904988009L + idx * 31))
                .collect(
                    Collectors.joining(
                        "\n",
                        "timeStamp,elapsed,label,responseCode,responseMessage,threadName,dataType,success,failureMessage,bytes,sentBytes,grpThreads,allThreads,URL,Latency,IdleTime,Connect\n1796904988008,90,Select row,503,Service Unavailable,User 1-4,text,false,,0,0,2,2,null,90,0,88\n",
                        "\n1796904989314,2,Select row,Non HTTP response code: java.net.ConnectException,Connection refused,User 1-4,text,false,,2743,0,2,2,null,0,0,2\n"
                    )
                )
                .getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "does not count the requests of a window when a request failed before it and another after it",
            new Run(dir, "probed-3").requests(),
            Matchers.equalTo(inside)
        );
    }

    @Test
    void namesFailedRequestAndFileThatHoldsIt(@TempDir final Path dir) throws IOException {
        final String label = String.format("Ŝanĝi vicon %d", new Random().nextInt(9000));
        Files.write(
            dir.resolve("traced-4.window.csv"),
            "start,stop,bytes\n6100,6900,17\n".getBytes(StandardCharsets.UTF_8)
        );
        Files.write(
            dir.resolve("traced-4.jtl"),
            String.format(
                "timeStamp,elapsed,label,responseCode,responseMessage,threadName,dataType,success,failureMessage,bytes,sentBytes,grpThreads,allThreads,URL,Latency,IdleTime,Connect\n6105,2,Legi vicon,200,OK,User 1-1,text,true,,9,0,1,1,null,2,0,0\n6888,8,%s,500,Server Error,User 1-3,text,false,,740,0,1,1,null,8,0,0\n",
                label
            ).getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "does not name the request that failed and the file that holds its sample",
            Assertions.assertThrows(
                IllegalStateException.class,
                new Run(dir, "traced-4")::requests
            ).getMessage(),
            Matchers.equalTo(
                String.format("The request '%s' failed inside the window of %s", label, dir.resolve("traced-4.jtl"))
            )
        );
    }

    @Test
    void measuresChangeOfResponseSizeBetweenHalvesOfWindow(@TempDir final Path dir) throws IOException {
        final int early = new Random().nextInt(900) + 100;
        final int late = early + new Random().nextInt(900) + 1;
        Files.write(
            dir.resolve("traced-3.window.csv"),
            "start,stop,bytes\n5000,6000,1\n".getBytes(StandardCharsets.UTF_8)
        );
        Files.write(
            dir.resolve("traced-3.jtl"),
            String.format(
                "timeStamp,label,bytes\n4999,GET,77777\n5000,GET,%d\n5499,GET,%d\n5500,GET,%d\n6000,GET,%d\n6001,GET,66666\n",
                early - 7, early + 7, late + 13, late - 13
            ).getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "does not compare the mean sizes of responses in the two halves of the window",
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
    void addsUpMeanSizesOfLabels(@TempDir final Path dir) throws IOException {
        final int size = new Random().nextInt(900) + 100;
        Files.write(
            dir.resolve("probed.window.csv"),
            "start,stop,bytes\n0,1000,1\n".getBytes(StandardCharsets.UTF_8)
        );
        Files.write(
            dir.resolve("probed.jtl"),
            String.format(
                "timeStamp,label,bytes\n10,list,%d\n20,show,%d\n30,edit,%d\n40,edit,%d\n950,list,%d\n960,show,%d\n970,edit,%d\n",
                size, size, size * 8, size * 8, size, size * 3, size * 8
            ).getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "does not weigh every label once, by the mean size of its responses",
            new Run(dir, "probed").drift(),
            Matchers.closeTo(20.0, 1.0e-9)
        );
    }

    @Test
    void skipsLabelThatShowsInOneHalfOnly(@TempDir final Path dir) throws IOException {
        final int size = (new Random().nextInt(900) + 100) * 10;
        Files.write(
            dir.resolve("plain.window.csv"),
            "start,stop,bytes\n0,1000,1\n".getBytes(StandardCharsets.UTF_8)
        );
        Files.write(
            dir.resolve("plain.jtl"),
            String.format(
                "timeStamp,label,bytes\n10,first,40\n20,both,%d\n900,both,%d\n990,last,99999\n",
                size, size + size / 10
            ).getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "does not skip the labels that show in one half of the window only",
            new Run(dir, "plain").drift(),
            Matchers.closeTo(10.0, 1.0e-9)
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
            "does not report zero for responses that carry no body in either half of the window",
            new Run(dir, "noescape").drift(),
            Matchers.equalTo(0.0)
        );
    }

    @Test
    void rejectsRunWithNoLabelInBothHalvesOfWindow(@TempDir final Path dir) throws IOException {
        Files.write(
            dir.resolve("plain.window.csv"),
            "start,stop,bytes\n0,1000,1\n".getBytes(StandardCharsets.UTF_8)
        );
        Files.write(
            dir.resolve("plain.jtl"),
            "timeStamp,label,bytes\n10,first,40\n400,first,40\n990,last,40\n".getBytes(StandardCharsets.UTF_8)
        );
        final Run run = new Run(dir, "plain");
        Assertions.assertThrows(
            IllegalStateException.class,
            run::drift,
            "does not reject a run where no kind of request shows in both halves of the window"
        );
    }
}
