package filter.csv;

import filter.CSV;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public class CSVLocal implements CSV {

    private final Path csv;

    public CSVLocal(final String path) {
        this(Paths.get(path));
    }

    public CSVLocal(final Path dir, final String sub) {
        this(dir.resolve(sub));
    }

    private CSVLocal(final Path path) {
        this.csv = path;
    }

    @Override
    public Reader reader() {
        try {
            return Files.newBufferedReader(this.csv, StandardCharsets.UTF_8);
        } catch (final IOException ex) {
            throw new IllegalStateException(
                String.format("Problem with reading CSV file %s", this.csv),
                ex
            );
        }
    }
}
