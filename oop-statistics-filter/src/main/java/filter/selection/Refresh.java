package filter.selection;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;

/**
 * Text of a new snapshot, which asks the API of GitHub about the commit of the curated
 * list and about every picked framework, stamps each answer with the day it was given, and
 * exists only when all of them have arrived.
 */
public final class Refresh {

    private final Iterable<Pick> picks;

    private final Pin pin;

    private final GitHub github;

    private final LocalDate day;

    public Refresh(final Iterable<Pick> picks, final Pin pin, final GitHub github, final LocalDate day) {
        this.picks = picks;
        this.pin = pin;
        this.github = github;
        this.day = day;
    }

    public String text() {
        final List<String> pinned = this.pin.answer(this.github);
        final StringBuilder text = new StringBuilder(0);
        try (CSVPrinter printer = new CSVPrinter(
            text,
            CSVFormat.RFC4180.withRecordSeparator('\n').withHeader(
                "Repository", "Stars", "Forks", "Created", "Fetched", "Commit", "Pinned"
            )
        )) {
            for (final Pick pick : this.picks) {
                final List<String> cells = new ArrayList<>(pick.answer(this.github));
                cells.add(this.day.toString());
                cells.addAll(pinned);
                printer.printRecord(cells);
            }
        } catch (final IOException ex) {
            throw new IllegalStateException("Cannot print the CSV of the snapshot", ex);
        }
        return text.toString();
    }
}
