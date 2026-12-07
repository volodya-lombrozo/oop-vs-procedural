package filter.maven;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.file.Path;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class MavenJarsTest {

    @Test
    void yieldsJarOfEveryArtifactAtTheSameVersion(@TempDir final Path dir) throws IOException {
        final HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext(
            "/ab/cd/",
            exchange -> {
                exchange.sendResponseHeaders(200, 1);
                try (OutputStream out = exchange.getResponseBody()) {
                    out.write(7);
                }
            }
        );
        server.start();
        try {
            MatcherAssert.assertThat(
                "does not yield the JAR of every artifact at the same version",
                StreamSupport.stream(
                    new MavenJars(
                        new Maven(URI.create(String.format("http://localhost:%d/", server.getAddress().getPort())), dir),
                        "ab.cd",
                        "3.1.4",
                        "лес-core",
                        "лес-http"
                    ).spliterator(),
                    false
                ).map(path -> path.getFileName().toString()).collect(Collectors.toList()),
                Matchers.contains("лес-core-3.1.4.jar", "лес-http-3.1.4.jar")
            );
        } finally {
            server.stop(0);
        }
    }
}
