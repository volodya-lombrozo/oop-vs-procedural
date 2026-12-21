package filter;

import filter.selection.GitHub;
import filter.selection.Pin;
import filter.selection.Refresh;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.ZoneOffset;

/**
 * Command line entry that asks the API of GitHub today, with the token in GITHUB_TOKEN
 * when one is set, about every picked framework and about the commit at which we pinned
 * the curated list, and replaces the snapshot file with the answers only when all of them
 * have arrived.
 */
public final class FilterSnapshot {

    public static void main(final String[] args) throws IOException {
        Files.write(
            Paths.get(args[0]),
            new Refresh(
                new Picks(),
                new Pin("akullpp/awesome-java", "8b98acd63ae33e0d8ae8bc413284ef38795aee0d"),
                new GitHub(
                    URI.create("https://api.github.com"),
                    System.getenv().getOrDefault("GITHUB_TOKEN", "")
                ),
                LocalDate.now(ZoneOffset.UTC)
            ).text().getBytes(StandardCharsets.UTF_8)
        );
    }
}
