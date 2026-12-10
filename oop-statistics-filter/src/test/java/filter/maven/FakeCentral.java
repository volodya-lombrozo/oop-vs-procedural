package filter.maven;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * A Maven repository served over HTTP on the loopback interface, which holds a POM and
 * a JAR for every artifact that a test gives to it together with the rest of its POM,
 * such as the dependencies that it declares, as a fixture for the tests of resolution.
 */
final class FakeCentral implements AutoCloseable {

    private final HttpServer server;

    private final Map<String, String> poms;

    FakeCentral(final Map<String, String> poms) throws IOException {
        this(HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0), poms);
    }

    FakeCentral(final HttpServer server, final Map<String, String> poms) {
        this.server = server;
        this.poms = poms;
    }

    URI uri() {
        return URI.create(String.format("http://localhost:%d/", this.server.getAddress().getPort()));
    }

    void start() {
        this.server.createContext(
            "/",
            exchange -> {
                final byte[] body = this.poms.entrySet().stream()
                    .filter(
                        entry -> exchange.getRequestURI().getPath().equals(
                            String.format("/%s.pom", this.path(entry.getKey()))
                        ) || exchange.getRequestURI().getPath().equals(
                            String.format("/%s.jar", this.path(entry.getKey()))
                        )
                    )
                    .map(
                        entry -> String.format(
                            "<project><modelVersion>4.0.0</modelVersion><groupId>%s</groupId><artifactId>%s</artifactId><version>%s</version>%s</project>",
                            entry.getKey().split(":")[0],
                            entry.getKey().split(":")[1],
                            entry.getKey().split(":")[2],
                            entry.getValue()
                        ).getBytes(StandardCharsets.UTF_8)
                    )
                    .findFirst()
                    .orElse(new byte[0]);
                if (body.length == 0) {
                    exchange.sendResponseHeaders(404, -1);
                } else {
                    exchange.sendResponseHeaders(200, body.length);
                    try (OutputStream out = exchange.getResponseBody()) {
                        out.write(body);
                    }
                }
                exchange.close();
            }
        );
        this.server.start();
    }

    @Override
    public void close() {
        this.server.stop(0);
    }

    private String path(final String coordinates) {
        return String.format(
            "%s/%s/%s/%s-%s",
            coordinates.split(":")[0].replace('.', '/'),
            coordinates.split(":")[1],
            coordinates.split(":")[2],
            coordinates.split(":")[1],
            coordinates.split(":")[2]
        );
    }
}
