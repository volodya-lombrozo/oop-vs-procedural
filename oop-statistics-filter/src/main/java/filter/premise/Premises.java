package filter.premise;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Every premise listed in one text file, one per line, where a line that starts with a hash
 * sign is a comment that names the sentence its premises guard.
 */
public final class Premises implements Premise {

    private final Path file;

    private final Path dir;

    public Premises(final Path file, final Path dir) {
        this.file = file;
        this.dir = dir;
    }

    @Override
    public void affirm() {
        try {
            Files.readAllLines(this.file, StandardCharsets.UTF_8).stream()
                .map(String::trim)
                .filter(line -> !line.isEmpty() && !line.startsWith("#"))
                .forEach(line -> new Inequality(line, this.dir).affirm());
        } catch (final IOException ex) {
            throw new IllegalStateException(String.format("Cannot read the premises in '%s'", this.file), ex);
        }
    }
}
