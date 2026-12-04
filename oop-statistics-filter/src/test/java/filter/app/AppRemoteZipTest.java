package filter.app;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

final class AppRemoteZipTest {

    @Test
    @Timeout(30)
    void failsWhenDownloadOutlivesTimeout() throws IOException {
        try (ServerSocket silent = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
            Assertions.assertThrows(
                IllegalStateException.class,
                () -> new AppRemoteZip(
                    String.format("http://127.0.0.1:%d/sources.zip", silent.getLocalPort()),
                    "https://github.com/example/silent.git",
                    "0.0.1",
                    Duration.ofMillis(ThreadLocalRandom.current().nextLong(300, 900))
                ).path(),
                "does not fail when the archive download outlives its timeout"
            );
        }
    }
}
