package filter.tex;

import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * Macro with rows of the table that repeats the numbers behind the answers of the paper
 * under several floors of distinct methods, one row for each floor, so that a reader sees
 * what the floor of the study decides and what it does not.
 */
public final class TexFloorRows implements Tex {

    private final Answers answers;

    private final long[] floors;

    public TexFloorRows(final Answers answers, final long... floors) {
        this.answers = answers;
        this.floors = floors.clone();
    }

    @Override
    public String text() {
        return Arrays.stream(this.floors)
            .mapToObj(
                floor -> String.format(
                    "%d & %s \\\\%n",
                    floor,
                    String.join(" & ", this.answers.under(floor).values())
                )
            )
            .collect(Collectors.joining("", "\\newcommand{\\floorRows}{%\n", "}\n"));
    }
}
