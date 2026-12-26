package filter;

import filter.csv.CSVLocal;
import filter.selection.CachedPage;
import filter.selection.Listing;
import filter.selection.Page;
import filter.selection.Pick;
import filter.selection.Retried;
import filter.selection.Snapshot;
import java.io.IOException;
import java.io.Writer;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;

/**
 * Command line entry that measures every picked framework against the criteria of the
 * paper, taking its stars, its forks, and the day when its repository was created from the
 * snapshot of GitHub that we keep under version control, its listing from the curated list
 * at the commit that the snapshot names, which it downloads only once, with a few attempts,
 * and keeps in a local cache, and its age on the day of the first profile that we recorded, and writes one row
 * per framework into a CSV file.
 */
public final class FilterSelection {

    public static void main(final String[] args) throws IOException {
        final LocalDate profiled = LocalDate.of(2023, 5, 3);
        final Snapshot snapshot = new Snapshot(new CSVLocal(args[0]));
        final Listing listing = new Listing(
            new CachedPage(
                new Retried(
                    new Page(
                        URI.create(
                            String.format(
                                "https://raw.githubusercontent.com/akullpp/awesome-java/%s/README.md",
                                snapshot.commit()
                            )
                        )
                    ),
                    3,
                    Duration.ofSeconds(10)
                ),
                String.format("awesome-java-%s.md", snapshot.commit())
            ).text()
        );
        try (Writer writer = Files.newBufferedWriter(Paths.get(args[1]), StandardCharsets.UTF_8);
            CSVPrinter printer = new CSVPrinter(
                writer,
                CSVFormat.RFC4180.withHeader(
                    "Framework", "Stars", "Forks", "Lines", "Created", "Listed", "Fetched", "Pinned", "Profiled"
                )
            )) {
            for (final Pick pick : new Picks()) {
                final List<String> cells = new ArrayList<>(pick.cells(listing, snapshot));
                cells.add(profiled.toString());
                printer.printRecord(cells);
            }
        }
    }
}
