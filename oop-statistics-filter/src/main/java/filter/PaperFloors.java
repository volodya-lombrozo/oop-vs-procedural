package filter;

import filter.csv.CSVLocal;
import filter.tex.Answers;
import filter.tex.Floor;
import filter.tex.Libraries;
import filter.tex.Tex;
import filter.tex.TexFloorNumber;
import filter.tex.TexFloorRows;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

/**
 * Command line entry that writes into one LaTeX fragment of the paper either a number about
 * the floor of distinct methods, found by its name, or the rows of the table that repeats
 * the numbers that the text of the paper reads under other floors, which are the libraries
 * that stay, their largest megamorphic share, the libraries with a static majority, and the
 * largest static share of executed calls, without the floor, under half of it, under the floor
 * itself, under twice the floor, and under four times the floor.
 */
public final class PaperFloors {

    public static void main(final String[] args) throws IOException {
        final Libraries executed = new Libraries(new CSVLocal(args[2]));
        final Floor floor = new Floor(executed);
        final Answers answers = new Answers(
            new Libraries(new CSVLocal(args[1])),
            executed,
            new Libraries(new CSVLocal(args[3])),
            new Libraries(new CSVLocal(args[4]))
        );
        final Tex tex;
        if ("floor-rows".equals(args[0])) {
            tex = new TexFloorRows(
                answers,
                List.of("libraries", "megamorphic", "majority", "top"),
                0L,
                floor.methods() / 2L,
                floor.methods(),
                2L * floor.methods(),
                4L * floor.methods()
            );
        } else {
            tex = new TexFloorNumber(floor, answers, args[0]);
        }
        Files.write(Paths.get(args[5]), tex.text().getBytes(StandardCharsets.UTF_8));
    }
}
