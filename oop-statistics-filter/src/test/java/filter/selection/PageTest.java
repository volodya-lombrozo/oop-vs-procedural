package filter.selection;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

final class PageTest {

    @Test
    void readsBody() throws IOException {
        final HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext(
            "/",
            exchange -> {
                final byte[] body = "{\"ŝtars\":7}".getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(200, body.length);
                try (OutputStream out = exchange.getResponseBody()) {
                    out.write(body);
                }
            }
        );
        server.start();
        try {
            MatcherAssert.assertThat(
                "does not read the body of the page",
                new Page(
                    URI.create(String.format("http://127.0.0.1:%d/repos/ŵ", server.getAddress().getPort()))
                ).text(),
                Matchers.equalTo("{\"ŝtars\":7}")
            );
        } finally {
            server.stop(0);
        }
    }

    @Test
    void rejectsMissingPage() throws IOException {
        final HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext(
            "/",
            exchange -> {
                exchange.sendResponseHeaders(404, -1);
                exchange.close();
            }
        );
        server.start();
        try {
            final Page page = new Page(
                URI.create(String.format("http://127.0.0.1:%d/nö", server.getAddress().getPort()))
            );
            Assertions.assertThrows(
                IllegalStateException.class,
                page::text,
                "does not reject a page that the server does not find"
            );
        } finally {
            server.stop(0);
        }
    }
}
