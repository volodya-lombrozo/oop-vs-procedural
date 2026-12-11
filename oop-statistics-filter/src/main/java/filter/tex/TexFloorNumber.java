package filter.tex;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * One number about the floor of distinct methods, found by its name, that the paper inputs
 * in its text: the methods that the floor demands, the libraries that it drops, the fewest
 * methods that a library above it entered, or one of the numbers behind the answers of the
 * paper under another floor, such as "floor-0-megamorphic" for the largest megamorphic share
 * of a library when the study keeps them all.
 */
public final class TexFloorNumber implements Tex {

    private final Floor floor;

    private final Answers answers;

    private final String name;

    public TexFloorNumber(final Floor floor, final Answers answers, final String name) {
        this.floor = floor;
        this.answers = answers;
        this.name = name;
    }

    @Override
    public String text() {
        final Map<String, Supplier<String>> numbers = new LinkedHashMap<>(0);
        numbers.put("floor-methods", () -> String.valueOf(this.floor.methods()));
        numbers.put("floor-dropped", () -> String.valueOf(this.floor.dropped().size()));
        numbers.put(
            "floor-fewest",
            () -> String.valueOf(
                this.floor.kept().stream()
                    .mapToLong(lib -> lib.count("Distinct Methods"))
                    .min()
                    .getAsLong()
            )
        );
        final Matcher other = Pattern.compile("floor-(\\d+)-([a-z]+)").matcher(this.name);
        if (other.matches()) {
            final Map<String, String> under = this.answers.under(Long.parseLong(other.group(1)));
            if (under.containsKey(other.group(2))) {
                numbers.put(this.name, () -> under.get(other.group(2)));
            }
        }
        if (!numbers.containsKey(this.name)) {
            throw new IllegalArgumentException(
                String.format("There is no number '%s' about the floor of distinct methods", this.name)
            );
        }
        return String.format("%s%%%n", numbers.get(this.name).get());
    }
}
