package filter.maven;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class MavenTest {

    @Test
    void downloadsJarFromItsPathInRepository(@TempDir final Path dir) throws IOException {
        final byte[] body = new byte[ThreadLocalRandom.current().nextInt(1, 5000)];
        ThreadLocalRandom.current().nextBytes(body);
        final HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext(
            "/maven2/io/ёлка/шар/4.2.0/шар-4.2.0.jar",
            exchange -> {
                exchange.sendResponseHeaders(200, body.length);
                try (OutputStream out = exchange.getResponseBody()) {
                    out.write(body);
                }
            }
        );
        server.start();
        try {
            MatcherAssert.assertThat(
                "does not download the bytes of the JAR from its path in the repository",
                Files.readAllBytes(
                    new Maven(
                        URI.create(String.format("http://localhost:%d/maven2/", server.getAddress().getPort())),
                        dir
                    ).jar("io.ёлка", "шар", "4.2.0")
                ),
                Matchers.equalTo(body)
            );
        } finally {
            server.stop(0);
        }
    }

    @Test
    void downloadsEveryJarOnlyOnce(@TempDir final Path dir) throws IOException {
        final AtomicInteger hits = new AtomicInteger();
        final HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext(
            "/org/kq/vw/0.9/vw-0.9.jar",
            exchange -> {
                hits.incrementAndGet();
                exchange.sendResponseHeaders(200, 3);
                try (OutputStream out = exchange.getResponseBody()) {
                    out.write(new byte[] {1, 2, 3});
                }
            }
        );
        server.start();
        try {
            final Maven maven = new Maven(
                URI.create(String.format("http://localhost:%d/", server.getAddress().getPort())), dir
            );
            maven.jar("org.kq", "vw", "0.9");
            maven.jar("org.kq", "vw", "0.9");
            MatcherAssert.assertThat(
                "downloads a JAR again, although the local directory already holds it",
                hits.get(),
                Matchers.equalTo(1)
            );
        } finally {
            server.stop(0);
        }
    }

    @Test
    void failsOnMissingJar(@TempDir final Path dir) throws IOException {
        final HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.start();
        try {
            final Maven maven = new Maven(
                URI.create(String.format("http://localhost:%d/", server.getAddress().getPort())), dir
            );
            MatcherAssert.assertThat(
                "does not fail when the repository has no such JAR",
                Assertions.assertThrows(
                    IllegalStateException.class,
                    () -> maven.jar("xx.yy", "zz", "1.0")
                ).getMessage(),
                Matchers.containsString("zz-1.0.jar")
            );
        } finally {
            server.stop(0);
        }
    }
}
