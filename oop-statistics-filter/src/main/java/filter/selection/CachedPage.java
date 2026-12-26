package filter.selection;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

/**
 * Text of a page that never changes, such as a file at a pinned commit, kept in a local file
 * after the first read, so that the origin is read only while the file is absent; the file
 * appears in one atomic move, so an interrupted read leaves no truncated copy behind.
 */
public final class CachedPage implements Text {

    private final Text origin;

    private final Path file;

    public CachedPage(final Text origin, final String name) {
        this(origin, Paths.get(System.getProperty("user.home"), ".cache", "oop-filter-cache", "pages", name));
    }

    public CachedPage(final Text origin, final Path file) {
        this.origin = origin;
        this.file = file;
    }

    @Override
    public String text() {
        try {
            if (!Files.exists(this.file)) {
                final byte[] body = this.origin.text().getBytes(StandardCharsets.UTF_8);
                Files.createDirectories(this.file.toAbsolutePath().getParent());
                final Path part = Files.createTempFile(this.file.toAbsolutePath().getParent(), "page", ".part");
                try {
                    Files.write(part, body);
                    Files.move(part, this.file, StandardCopyOption.ATOMIC_MOVE);
                } finally {
                    Files.deleteIfExists(part);
                }
            }
            return new String(Files.readAllBytes(this.file), StandardCharsets.UTF_8);
        } catch (final IOException ex) {
            throw new IllegalStateException(String.format("Cannot keep the page in %s", this.file), ex);
        }
    }
}
