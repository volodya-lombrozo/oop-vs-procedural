package filter.maven;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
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

    @Test
    void resolvesDependencyThatArtifactDeclares(@TempDir final Path dir) throws IOException {
        final Map<String, String> poms = new HashMap<>(0);
        poms.put("qx.vy:core:1.2", "<dependencies><dependency><groupId>org.zed</groupId><artifactId>leaf</artifactId><version>0.3</version></dependency></dependencies>");
        poms.put("org.zed:leaf:0.3", "");
        try (FakeCentral central = new FakeCentral(poms)) {
            central.start();
            MatcherAssert.assertThat(
                "does not resolve the dependency that the POM of an artifact declares",
                new Maven(central.uri(), dir).dependencies("qx.vy", "1.2", "core").stream()
                    .map(path -> path.getFileName().toString())
                    .collect(Collectors.toList()),
                Matchers.contains("leaf-0.3.jar")
            );
        }
    }

    @Test
    void resolvesOptionalAndProvidedDependencies(@TempDir final Path dir) throws IOException {
        final Map<String, String> poms = new HashMap<>(0);
        poms.put("qx.vy:core:1.2", "<dependencies><dependency><groupId>org.zed</groupId><artifactId>opt</artifactId><version>7</version><optional>true</optional></dependency><dependency><groupId>org.zed</groupId><artifactId>prov</artifactId><version>8</version><scope>provided</scope></dependency></dependencies>");
        poms.put("org.zed:opt:7", "");
        poms.put("org.zed:prov:8", "");
        try (FakeCentral central = new FakeCentral(poms)) {
            central.start();
            MatcherAssert.assertThat(
                "does not resolve the optional and the provided dependencies of an artifact",
                new Maven(central.uri(), dir).dependencies("qx.vy", "1.2", "core").stream()
                    .map(path -> path.getFileName().toString())
                    .collect(Collectors.toList()),
                Matchers.containsInAnyOrder("opt-7.jar", "prov-8.jar")
            );
        }
    }

    @Test
    void resolvesDependenciesOfDependencies(@TempDir final Path dir) throws IOException {
        final Map<String, String> poms = new HashMap<>(0);
        poms.put("qx.vy:core:1.2", "<dependencies><dependency><groupId>org.zed</groupId><artifactId>mid</artifactId><version>4</version></dependency></dependencies>");
        poms.put("org.zed:mid:4", "<dependencies><dependency><groupId>org.zed</groupId><artifactId>leaf</artifactId><version>0.3</version></dependency></dependencies>");
        poms.put("org.zed:leaf:0.3", "");
        try (FakeCentral central = new FakeCentral(poms)) {
            central.start();
            MatcherAssert.assertThat(
                "does not resolve what a dependency of an artifact depends on",
                new Maven(central.uri(), dir).dependencies("qx.vy", "1.2", "core").stream()
                    .map(path -> path.getFileName().toString())
                    .collect(Collectors.toList()),
                Matchers.containsInAnyOrder("mid-4.jar", "leaf-0.3.jar")
            );
        }
    }

    @Test
    void skipsTestDependencies(@TempDir final Path dir) throws IOException {
        final Map<String, String> poms = new HashMap<>(0);
        poms.put("qx.vy:core:1.2", "<dependencies><dependency><groupId>org.zed</groupId><artifactId>unit</artifactId><version>5</version><scope>test</scope></dependency><dependency><groupId>org.zed</groupId><artifactId>leaf</artifactId><version>0.3</version></dependency></dependencies>");
        poms.put("org.zed:unit:5", "");
        poms.put("org.zed:leaf:0.3", "");
        try (FakeCentral central = new FakeCentral(poms)) {
            central.start();
            MatcherAssert.assertThat(
                "does not skip the dependency that an artifact needs only for its tests",
                new Maven(central.uri(), dir).dependencies("qx.vy", "1.2", "core").stream()
                    .map(path -> path.getFileName().toString())
                    .collect(Collectors.toList()),
                Matchers.contains("leaf-0.3.jar")
            );
        }
    }

    @Test
    void resolvesDependenciesOfSeveralArtifacts(@TempDir final Path dir) throws IOException {
        final Map<String, String> poms = new HashMap<>(0);
        poms.put("qx.vy:core:1.2", "<dependencies><dependency><groupId>org.zed</groupId><artifactId>leaf</artifactId><version>0.3</version></dependency></dependencies>");
        poms.put("qx.vy:http:1.2", "<dependencies><dependency><groupId>org.zed</groupId><artifactId>wire</artifactId><version>9</version></dependency></dependencies>");
        poms.put("org.zed:leaf:0.3", "");
        poms.put("org.zed:wire:9", "");
        try (FakeCentral central = new FakeCentral(poms)) {
            central.start();
            MatcherAssert.assertThat(
                "does not resolve the dependencies of every artifact of the group",
                new Maven(central.uri(), dir).dependencies("qx.vy", "1.2", "core", "http").stream()
                    .map(path -> path.getFileName().toString())
                    .collect(Collectors.toList()),
                Matchers.containsInAnyOrder("leaf-0.3.jar", "wire-9.jar")
            );
        }
    }

    @Test
    void skipsDependencyThatRepositoryLacks(@TempDir final Path dir) throws IOException {
        final Map<String, String> poms = new HashMap<>(0);
        poms.put("qx.vy:core:1.2", "<dependencies><dependency><groupId>org.zed</groupId><artifactId>gone</artifactId><version>6</version></dependency><dependency><groupId>org.zed</groupId><artifactId>leaf</artifactId><version>0.3</version></dependency></dependencies>");
        poms.put("org.zed:leaf:0.3", "");
        try (FakeCentral central = new FakeCentral(poms)) {
            central.start();
            MatcherAssert.assertThat(
                "does not go on with the other dependencies when the repository lacks one of them",
                new Maven(central.uri(), dir).dependencies("qx.vy", "1.2", "core").stream()
                    .map(path -> path.getFileName().toString())
                    .collect(Collectors.toList()),
                Matchers.contains("leaf-0.3.jar")
            );
        }
    }

    @Test
    void resolvesDependenciesOfArtifactWithProfileForVersionOfJava(@TempDir final Path dir) throws IOException {
        final Map<String, String> poms = new HashMap<>(0);
        poms.put(
            "qx.vy:core:1.2",
            String.join(
                "",
                "<dependencies><dependency><groupId>org.zed</groupId><artifactId>leaf</artifactId><version>0.3</version></dependency></dependencies>",
                "<profiles><profile><id>modern</id><activation><jdk>[9,)</jdk></activation></profile></profiles>"
            )
        );
        poms.put("org.zed:leaf:0.3", "");
        try (FakeCentral central = new FakeCentral(poms)) {
            central.start();
            MatcherAssert.assertThat(
                "does not resolve the dependencies of an artifact whose POM has a profile for a version of Java",
                new Maven(central.uri(), dir).dependencies("qx.vy", "1.2", "core").stream()
                    .map(path -> path.getFileName().toString())
                    .collect(Collectors.toList()),
                Matchers.contains("leaf-0.3.jar")
            );
        }
    }

    @Test
    void failsOnArtifactWithInvalidPom(@TempDir final Path dir) throws IOException {
        final Map<String, String> poms = new HashMap<>(0);
        poms.put("qx.vy:core:1.2", "<dependencies><dependency><groupId>org.zed</groupId><artifactId>leaf</artifactId></dependency></dependencies>");
        try (FakeCentral central = new FakeCentral(poms)) {
            central.start();
            Assertions.assertThrows(
                IllegalStateException.class,
                () -> new Maven(central.uri(), dir).dependencies("qx.vy", "1.2", "core"),
                "does not fail when the POM of the artifact is invalid"
            );
        }
    }

    @Test
    void failsOnArtifactThatRepositoryLacks(@TempDir final Path dir) throws IOException {
        try (FakeCentral central = new FakeCentral(new HashMap<>(0))) {
            central.start();
            Assertions.assertThrows(
                IllegalStateException.class,
                () -> new Maven(central.uri(), dir).dependencies("qx.vy", "1.2", "core"),
                "does not fail when the repository has no POM of the artifact"
            );
        }
    }
}
