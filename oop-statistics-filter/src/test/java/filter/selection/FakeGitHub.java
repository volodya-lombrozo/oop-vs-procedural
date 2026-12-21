package filter.selection;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

/**
 * API of GitHub on an ephemeral local port, standing in for the real one, which answers
 * each path it was given with the JSON that follows that path in the list, and any other
 * path with the status 404.
 */
public final class FakeGitHub implements AutoCloseable {

    private final HttpServer server;

    private final List<String> pages;

    public FakeGitHub(final String... pages) throws IOException {
        this(HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0), Arrays.asList(pages.clone()));
    }

    private FakeGitHub(final HttpServer server, final List<String> pages) {
        this.server = server;
        this.pages = pages;
    }

    public void start() {
        this.server.createContext(
            "/",
            exchange -> {
                final int index = this.pages.indexOf(exchange.getRequestURI().getPath());
                if (index < 0 || index % 2 != 0) {
                    exchange.sendResponseHeaders(404, -1);
                } else {
                    final byte[] body = this.pages.get(index + 1).getBytes(StandardCharsets.UTF_8);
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

    public URI base() {
        return URI.create(String.format("http://127.0.0.1:%d", this.server.getAddress().getPort()));
    }

    @Override
    public void close() {
        this.server.stop(0);
    }
}
