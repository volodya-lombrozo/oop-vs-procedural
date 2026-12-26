package filter.tex;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Macro with rows of the table that repeats some numbers behind the answers of the paper
 * under several floors of distinct methods, one row for each floor, so that a reader sees
 * what the floor of the study decides and what it does not.
 * The table names the numbers that it shows, in the order of its columns, and a name that
 * the answers do not know breaks the build.
 */
public final class TexFloorRows implements Tex {

    private final Answers answers;

    private final List<String> columns;

    private final long[] floors;

    public TexFloorRows(final Answers answers, final List<String> columns, final long... floors) {
        this.answers = answers;
        this.columns = List.copyOf(columns);
        this.floors = floors.clone();
    }

    @Override
    public String text() {
        return Arrays.stream(this.floors)
            .mapToObj(floor -> String.format(Locale.ROOT, "%d & %s \\\\%n", floor, this.row(this.answers.under(floor))))
            .collect(Collectors.joining("", "\\newcommand{\\floorRows}{%\n", "}\n"));
    }

    private String row(final Map<String, String> numbers) {
        return this.columns.stream().map(column -> this.cell(numbers, column)).collect(Collectors.joining(" & "));
    }

    private String cell(final Map<String, String> numbers, final String column) {
        if (!numbers.containsKey(column)) {
            throw new IllegalArgumentException(
                String.format("There is no number '%s' among the answers under a floor", column)
            );
        }
        return numbers.get(column);
    }
}
