package filter.selection;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Random;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

final class GitHubTest {

    @Test
    void readsPageUnderItsAddress() throws IOException {
        final String json = String.format("{\"ŝ\":%d}", new Random().nextInt(90_000));
        try (FakeGitHub fake = new FakeGitHub("/repos/ŵ/ÿ", json)) {
            fake.start();
            MatcherAssert.assertThat(
                "does not read the page at the path under its address",
                new GitHub(fake.base(), "").page("/repos/ŵ/ÿ").text(),
                Matchers.equalTo(json)
            );
        }
    }

    @Test
    void sendsToken() throws IOException {
        final String token = Long.toHexString(new Random().nextLong());
        final HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext(
            "/",
            exchange -> {
                final byte[] body = String.valueOf(exchange.getRequestHeaders().getFirst("Authorization"))
                    .getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(200, body.length);
                try (OutputStream out = exchange.getResponseBody()) {
                    out.write(body);
                }
            }
        );
        server.start();
        try {
            MatcherAssert.assertThat(
                "does not send its token with the request",
                new GitHub(
                    URI.create(String.format("http://127.0.0.1:%d", server.getAddress().getPort())),
                    token
                ).page("/ũser").text(),
                Matchers.equalTo(String.format("Bearer %s", token))
            );
        } finally {
            server.stop(0);
        }
    }
}
