package filter.runs;

import filter.csv.CSVCell;
import java.util.List;

/**
 * The value of the one cell with a given header in a row of cells, as a fixture for the
 * tests of rows.
 */
final class Cell {

    private final List<CSVCell> cells;

    private final String header;

    Cell(final List<CSVCell> cells, final String header) {
        this.cells = cells;
        this.header = header;
    }

    Object value() {
        return this.cells.stream()
            .filter(cell -> this.header.equals(cell.header()))
            .findFirst()
            .orElseThrow(() -> new IllegalStateException(String.format("There is no cell '%s'", this.header)))
            .value();
    }
}
