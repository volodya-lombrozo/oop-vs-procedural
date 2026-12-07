package filter.maven;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

/**
 * A remote Maven repository mirrored in a local directory,
 * from which every JAR is downloaded only once.
 */
public final class Maven {

    private final URI remote;

    private final Path local;

    public Maven() {
        this(
            URI.create("https://repo1.maven.org/maven2/"),
            Paths.get(System.getProperty("user.home"), ".cache", "oop-filter-cache", "maven")
        );
    }

    public Maven(final URI remote, final Path local) {
        this.remote = remote;
        this.local = local;
    }

    public Path jar(final String group, final String artifact, final String version) {
        final String relative = String.format(
            "%s/%s/%s/%s-%s.jar", group.replace('.', '/'), artifact, version, artifact, version
        );
        final Path path = this.local.resolve(relative);
        if (!Files.exists(path)) {
            try {
                Files.createDirectories(path.getParent());
                final HttpURLConnection connection = (HttpURLConnection) new URL(
                    this.remote.resolve(new URI(null, null, relative, null)).toASCIIString()
                ).openConnection();
                connection.setConnectTimeout(30_000);
                connection.setReadTimeout(120_000);
                if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) {
                    throw new IllegalStateException(
                        String.format(
                            "Maven repository %s answered %d for %s",
                            this.remote, connection.getResponseCode(), relative
                        )
                    );
                }
                final Path part = Files.createTempFile(path.getParent(), artifact, ".part");
                try (InputStream input = connection.getInputStream()) {
                    Files.copy(input, part, StandardCopyOption.REPLACE_EXISTING);
                }
                Files.move(part, path, StandardCopyOption.ATOMIC_MOVE);
            } catch (final IOException | URISyntaxException ex) {
                throw new IllegalStateException(
                    String.format("Cannot download %s from Maven repository %s", relative, this.remote), ex
                );
            }
        }
        return path;
    }
}
