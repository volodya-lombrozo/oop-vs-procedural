package filter.runs;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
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
}
