package agent;

import java.util.List;
import java.util.function.Supplier;

/**
 * The counts of sites or methods, copied in one quick pass when a window closes, each
 * waiting to become one row of CSV, so that the calls which the program keeps making
 * while the agent resolves targets and formats the rows cannot change them.
 */
final class Snapshot {

    private final List<Supplier<String>> rows;

    Snapshot(final List<Supplier<String>> rows) {
        this.rows = List.copyOf(rows);
    }

    List<String> rows() {
        return this.rows.stream().map(Supplier::get).toList();
    }
}
