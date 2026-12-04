package filter.app;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

final class AppGitHubTest {

    @Test
    @Timeout(30)
    void failsWhenCloneOutlivesTimeout() throws IOException {
        try (ServerSocket silent = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
            Assertions.assertThrows(
                IllegalStateException.class,
                () -> new AppGitHub(
                    String.format("http://127.0.0.1:%d/silent.git", silent.getLocalPort()),
                    "v1.0.0",
                    Duration.ofMillis(ThreadLocalRandom.current().nextLong(300, 900))
                ).path(),
                "does not fail when git clone outlives its timeout"
            );
        }
    }
}
