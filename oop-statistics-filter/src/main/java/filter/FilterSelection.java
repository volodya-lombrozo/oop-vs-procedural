package filter;

import filter.selection.Listing;
import filter.selection.Page;
import filter.selection.Pick;
import java.io.IOException;
import java.io.Writer;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.json.JSONObject;

/**
 * Command line entry that measures every picked framework against the criteria of the
 * paper, taking its stars and forks from GitHub today, its listing from the curated
 * list at a pinned commit, and its age on the day of the first profile that we recorded,
 * and writes one row per framework into a CSV file.
 */
public final class FilterSelection {

    public static void main(final String[] args) throws IOException {
        final String commit = "8b98acd63ae33e0d8ae8bc413284ef38795aee0d";
        final LocalDate profiled = LocalDate.of(2023, 5, 3);
        final String token = System.getenv().getOrDefault("GITHUB_TOKEN", "");
        final Listing listing = new Listing(
            new Page(
                URI.create(
                    String.format("https://raw.githubusercontent.com/akullpp/awesome-java/%s/README.md", commit)
                )
            ).text()
        );
        final LocalDate pinned = OffsetDateTime.parse(
            new JSONObject(
                new Page(
                    URI.create(String.format("https://api.github.com/repos/akullpp/awesome-java/commits/%s", commit)),
                    token
                ).text()
            ).getJSONObject("commit").getJSONObject("committer").getString("date")
        ).toLocalDate();
        try (Writer writer = Files.newBufferedWriter(Paths.get(args[0]), StandardCharsets.UTF_8);
            CSVPrinter printer = new CSVPrinter(
                writer,
                CSVFormat.RFC4180.withHeader(
                    "Framework", "Stars", "Forks", "Lines", "Created", "Listed", "Fetched", "Pinned", "Profiled"
                )
            )) {
            for (final Pick pick : new Picks()) {
                final List<String> cells = new ArrayList<>(pick.cells(listing, token));
                cells.add(LocalDate.now().toString());
                cells.add(pinned.toString());
                cells.add(profiled.toString());
                printer.printRecord(cells);
            }
        }
    }
}
