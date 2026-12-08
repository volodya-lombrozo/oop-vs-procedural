package filter.premise;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiPredicate;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * A premise that compares two sides, each a product or a quotient of numbers,
 * where a number is either written in the premise or named after the LaTeX fragment that
 * the build generated for the paper, without the percent sign that ends the fragment.
 */
public final class Inequality implements Premise {

    private final String line;

    private final Path dir;

    public Inequality(final String line, final Path dir) {
        this.line = line;
        this.dir = dir;
    }

    @Override
    public void affirm() {
        final Map<String, BiPredicate<Double, Double>> comparisons = new HashMap<>(0);
        comparisons.put("<", (left, right) -> left < right);
        comparisons.put("<=", (left, right) -> left <= right);
        comparisons.put(">", (left, right) -> left > right);
        comparisons.put(">=", (left, right) -> left >= right);
        comparisons.put("==", (left, right) -> left.doubleValue() == right.doubleValue());
        comparisons.put("!=", (left, right) -> left.doubleValue() != right.doubleValue());
        final List<String> tokens = Arrays.asList(this.line.trim().split("\\s+"));
        final List<Integer> at = IntStream.range(0, tokens.size())
            .filter(idx -> comparisons.containsKey(tokens.get(idx)))
            .boxed()
            .collect(Collectors.toList());
        if (at.size() != 1) {
            throw new IllegalStateException(
                String.format("Premise '%s' holds no single comparison", this.line)
            );
        }
        final List<String> left = tokens.subList(0, at.get(0));
        final List<String> right = tokens.subList(at.get(0) + 1, tokens.size());
        if (!comparisons.get(tokens.get(at.get(0))).test(this.value(left), this.value(right))) {
            throw new IllegalStateException(
                String.format(
                    "Premise '%s' fails, since it reads '%s %s %s'",
                    this.line, this.reading(left), tokens.get(at.get(0)), this.reading(right)
                )
            );
        }
    }

    private double value(final List<String> side) {
        if (side.size() % 2 == 0) {
            throw new IllegalStateException(
                String.format("Premise '%s' lacks an operand next to an operator", this.line)
            );
        }
        double result = this.number(side.get(0));
        for (int idx = 1; idx < side.size(); idx += 2) {
            if ("*".equals(side.get(idx))) {
                result *= this.number(side.get(idx + 1));
            } else if ("/".equals(side.get(idx))) {
                result /= this.number(side.get(idx + 1));
            } else {
                throw new IllegalStateException(
                    String.format(
                        "Premise '%s' joins numbers with '%s', which is neither '*' nor '/'",
                        this.line, side.get(idx)
                    )
                );
            }
        }
        return result;
    }

    private String reading(final List<String> side) {
        return IntStream.range(0, side.size())
            .mapToObj(idx -> idx % 2 == 0 ? this.text(side.get(idx)) : side.get(idx))
            .collect(Collectors.joining(" "));
    }

    private double number(final String token) {
        try {
            return Double.parseDouble(this.text(token));
        } catch (final NumberFormatException ex) {
            throw new IllegalStateException(
                String.format(
                    "Premise '%s' reads '%s' for '%s', which is no number",
                    this.line, this.text(token), token
                ),
                ex
            );
        }
    }

    private String text(final String token) {
        if (token.matches("-?[0-9]+(\\.[0-9]+)?")) {
            return token;
        }
        final Path path = this.dir.resolve(String.format("%s.tex", token));
        try {
            return new String(Files.readAllBytes(path), StandardCharsets.UTF_8)
                .trim()
                .replaceAll("%$", "")
                .trim();
        } catch (final IOException ex) {
            throw new IllegalStateException(
                String.format("Premise '%s' cannot read '%s', which make generates", this.line, path),
                ex
            );
        }
    }
}
