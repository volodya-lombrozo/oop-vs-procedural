package filter.statistics;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.StreamSupport;

/**
 * Non-commenting lines of the production Java sources of one project: every line that
 * keeps some text once its comments and blanks are gone, while a comment marker inside a
 * string literal still counts as a marker.
 */
public final class Lines {

    private final Path sources;

    public Lines(final Path sources) {
        this.sources = sources;
    }

    public long count() {
        return StreamSupport.stream(new ProductionFiles(this.sources).spliterator(), false)
            .mapToLong(file -> this.code(this.read(file)))
            .sum();
    }

    private long code(final List<String> lines) {
        long total = 0;
        boolean block = false;
        for (final String line : lines) {
            final StringBuilder text = new StringBuilder(line.length());
            int pos = 0;
            while (pos < line.length()) {
                if (block) {
                    final int end = line.indexOf("*/", pos);
                    if (end < 0) {
                        pos = line.length();
                    } else {
                        block = false;
                        pos = end + 2;
                    }
                } else if (line.startsWith("/*", pos)) {
                    block = true;
                    pos += 2;
                } else if (line.startsWith("//", pos)) {
                    pos = line.length();
                } else {
                    text.append(line.charAt(pos));
                    pos += 1;
                }
            }
            if (!text.toString().trim().isEmpty()) {
                total += 1;
            }
        }
        return total;
    }

    private List<String> read(final Path file) {
        try {
            return Files.readAllLines(file, StandardCharsets.ISO_8859_1);
        } catch (final IOException ex) {
            throw new IllegalStateException(String.format("Cannot read the source %s", file), ex);
        }
    }
}
