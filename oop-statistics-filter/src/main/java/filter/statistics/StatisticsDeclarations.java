package filter.statistics;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ParseResult;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.ConstructorDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import filter.Statistics;
import filter.csv.CSVCell;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/**
 * Methods and constructors that the developers of one library declared in its production
 * sources, counted by kind: static methods, private instance methods, other instance methods,
 * and constructors.
 *
 * <p>Every declaration is a decision of a developer, unlike a count of executed calls,
 * which depends on the workload. Sources in directories named after tests, benchmarks,
 * demos, or examples are not production code and stay out of the count.</p>
 */
public final class StatisticsDeclarations implements Statistics {

    private final Path sources;

    private final String[] filters;

    public StatisticsDeclarations(final Path sources, final String... filters) {
        this.sources = sources;
        this.filters = filters;
    }

    @Override
    public List<CSVCell> cells() {
        final Map<String, Long> counts = this.kinds()
            .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
        final List<String> kinds = Arrays.asList(
            "Static Methods", "Instance Private Methods", "Instance Other Methods", "Constructors"
        );
        final long total = kinds.stream().mapToLong(kind -> counts.getOrDefault(kind, 0L)).sum();
        final List<CSVCell> cells = new ArrayList<>(0);
        kinds.forEach(kind -> cells.add(new CSVCell(kind, counts.getOrDefault(kind, 0L))));
        cells.add(new CSVCell("Unparsed Files", counts.getOrDefault("Unparsed Files", 0L)));
        kinds.forEach(
            kind -> cells.add(
                new CSVCell(
                    String.format("%s, %%", kind),
                    String.format(
                        Locale.ROOT, "%.4f", 100.0 * counts.getOrDefault(kind, 0L) / Math.max(total, 1L)
                    )
                )
            )
        );
        return cells;
    }

    private Stream<String> kinds() {
        final JavaParser parser = new JavaParser(
            new ParserConfiguration().setLanguageLevel(ParserConfiguration.LanguageLevel.RAW)
        );
        try (Stream<Path> files = Files.walk(this.sources)) {
            return files
                .filter(Files::isRegularFile)
                .filter(path -> path.toString().endsWith(".java"))
                .filter(this::production)
                .flatMap(path -> this.kinds(parser, path))
                .collect(Collectors.toList())
                .stream();
        } catch (final IOException ex) {
            throw new IllegalStateException(
                String.format("Cannot walk the sources in '%s'", this.sources), ex
            );
        }
    }

    private Stream<String> kinds(final JavaParser parser, final Path path) {
        final ParseResult<CompilationUnit> result;
        try {
            result = parser.parse(path);
        } catch (final IOException ex) {
            throw new IllegalStateException(String.format("Cannot read the source '%s'", path), ex);
        }
        final Stream<String> kinds;
        if (result.isSuccessful() && result.getResult().isPresent()) {
            kinds = this.kinds(result.getResult().get());
        } else {
            Logger.getLogger("PARSER").warning(
                () -> String.format("Cannot parse the source '%s': %s", path, result.getProblems())
            );
            kinds = Stream.of("Unparsed Files");
        }
        return kinds;
    }

    private Stream<String> kinds(final CompilationUnit unit) {
        final String pkg = unit.getPackageDeclaration()
            .map(declaration -> declaration.getNameAsString())
            .orElse("");
        final Stream<String> kinds;
        if (Arrays.stream(this.filters).anyMatch(f -> pkg.equals(f) || pkg.startsWith(f + "."))) {
            kinds = Stream.concat(
                unit.findAll(MethodDeclaration.class).stream().map(this::kind),
                unit.findAll(ConstructorDeclaration.class).stream().map(ctor -> "Constructors")
            );
        } else {
            kinds = Stream.empty();
        }
        return kinds;
    }

    private String kind(final MethodDeclaration method) {
        final String kind;
        if (method.isStatic()) {
            kind = "Static Methods";
        } else if (method.isPrivate()) {
            kind = "Instance Private Methods";
        } else {
            kind = "Instance Other Methods";
        }
        return kind;
    }

    private boolean production(final Path file) {
        final Path dirs = this.sources.relativize(file).getParent();
        return dirs == null || StreamSupport.stream(dirs.spliterator(), false)
            .map(dir -> dir.toString().toLowerCase(Locale.ROOT))
            .noneMatch(dir -> dir.matches(".*(test|bench|jmh|demo|example).*"));
    }
}
