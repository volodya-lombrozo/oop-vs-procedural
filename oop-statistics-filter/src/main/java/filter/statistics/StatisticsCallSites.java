package filter.statistics;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ParseResult;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.ast.AccessSpecifier;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.resolution.TypeSolver;
import com.github.javaparser.resolution.declarations.ResolvedMethodDeclaration;
import com.github.javaparser.resolution.declarations.ResolvedReferenceTypeDeclaration;
import com.github.javaparser.symbolsolver.JavaSymbolSolver;
import com.github.javaparser.symbolsolver.cache.GuavaCache;
import com.github.javaparser.symbolsolver.javaparsermodel.JavaParserFacade;
import com.github.javaparser.symbolsolver.resolution.typesolvers.CombinedTypeSolver;
import com.github.javaparser.symbolsolver.resolution.typesolvers.JarTypeSolver;
import com.github.javaparser.symbolsolver.resolution.typesolvers.JavaParserTypeSolver;
import com.github.javaparser.symbolsolver.resolution.typesolvers.ReflectionTypeSolver;
import com.google.common.cache.CacheBuilder;
import filter.Statistics;
import filter.claim.Names;
import filter.csv.CSVCell;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/**
 * Call sites that the developers of one library wrote in its production sources, counted
 * by the kind of the method or constructor that each of them reaches.
 *
 * <p>A declaration count tells how many static methods developers wrote, and a count of
 * executed calls tells how often a workload ran them. A count of call sites tells how often
 * developers wrote a call to them. The kind of a call is a property of its target, so every
 * call is resolved to its declaration over the JDK, all production sources of the checkout,
 * and the JARs of the dependencies, where the sources win over the JARs. Calls that reach
 * a declaration outside the packages and classes of the library, or one that only a JAR
 * holds, are counted apart, and so are calls that cannot be resolved.</p>
 */
public final class StatisticsCallSites implements Statistics {

    private static final List<String> KINDS = Arrays.asList(
        "Static Methods", "Instance Private Methods", "Instance Other Methods", "Constructors"
    );

    private final Path sources;

    private final Iterable<Path> jars;

    private final String[] filters;

    public StatisticsCallSites(final Path sources, final String... filters) {
        this(sources, Collections.emptyList(), filters);
    }

    public StatisticsCallSites(
        final Path sources,
        final Iterable<Path> jars,
        final String... filters
    ) {
        this.sources = sources;
        this.jars = jars;
        this.filters = filters;
    }

    @Override
    public List<CSVCell> cells() {
        final Map<String, Long> counts = this.kinds()
            .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
        final long inside = StatisticsCallSites.KINDS.stream()
            .mapToLong(kind -> counts.getOrDefault(kind, 0L))
            .sum();
        final long all = inside + counts.getOrDefault("Outside Calls", 0L)
            + counts.getOrDefault("Unresolved Calls", 0L);
        final List<CSVCell> cells = new ArrayList<>(0);
        StatisticsCallSites.KINDS.forEach(
            kind -> cells.add(new CSVCell(kind, counts.getOrDefault(kind, 0L)))
        );
        Stream.of("Outside Calls", "Unresolved Calls", "Unparsed Files").forEach(
            kind -> cells.add(new CSVCell(kind, counts.getOrDefault(kind, 0L)))
        );
        StatisticsCallSites.KINDS.forEach(
            kind -> cells.add(
                new CSVCell(
                    String.format("%s, %%", kind),
                    this.percent(counts.getOrDefault(kind, 0L), inside)
                )
            )
        );
        cells.add(
            new CSVCell(
                "Unresolved Calls, %",
                this.percent(counts.getOrDefault("Unresolved Calls", 0L), all)
            )
        );
        return cells;
    }

    private String percent(final long part, final long whole) {
        return String.format(Locale.ROOT, "%.4f", 100.0 * part / Math.max(whole, 1L));
    }

    private Stream<String> kinds() {
        final JavaParser plain = new JavaParser(
            new ParserConfiguration().setLanguageLevel(ParserConfiguration.LanguageLevel.RAW)
        );
        final Map<Path, Optional<String>> packages = new LinkedHashMap<>(0);
        new ProductionFiles(this.sources).forEach(path -> packages.put(path, this.pkg(plain, path)));
        final CombinedTypeSolver solver = new CombinedTypeSolver(
            CombinedTypeSolver.ExceptionHandlers.IGNORE_NONE,
            Collections.singletonList(new ReflectionTypeSolver()),
            new GuavaCache<>(CacheBuilder.newBuilder().maximumSize(1000L).build())
        );
        packages.entrySet().stream()
            .filter(entry -> entry.getValue().isPresent())
            .map(entry -> this.root(entry.getKey(), entry.getValue().get()))
            .filter(Optional::isPresent)
            .map(Optional::get)
            .distinct()
            .forEach(
                root -> solver.add(
                    new JavaParserTypeSolver(
                        root,
                        new ParserConfiguration()
                            .setLanguageLevel(ParserConfiguration.LanguageLevel.RAW),
                        1000L
                    )
                )
            );
        StreamSupport.stream(this.jars.spliterator(), false)
            .sorted()
            .forEach(jar -> solver.add(this.dependency(jar)));
        final JavaParser resolving = new JavaParser(
            new ParserConfiguration()
                .setLanguageLevel(ParserConfiguration.LanguageLevel.RAW)
                .setSymbolResolver(new JavaSymbolSolver(solver))
        );
        final List<String> all = packages.entrySet().stream()
            .flatMap(
                entry -> {
                    final Stream<String> kinds;
                    if (entry.getValue().isPresent()) {
                        kinds = this.kinds(resolving, entry.getKey());
                    } else {
                        kinds = Stream.of("Unparsed Files");
                    }
                    return kinds;
                }
            )
            .collect(Collectors.toList());
        JavaParserFacade.clearInstances();
        return all.stream();
    }

    private TypeSolver dependency(final Path jar) {
        try {
            return new JarTypeSolver(jar);
        } catch (final IOException ex) {
            throw new IllegalStateException(String.format("Cannot read the JAR '%s'", jar), ex);
        }
    }

    private Optional<String> pkg(final JavaParser parser, final Path path) {
        final ParseResult<CompilationUnit> result = this.parse(parser, path);
        final Optional<String> pkg;
        if (result.isSuccessful() && result.getResult().isPresent()) {
            pkg = Optional.of(
                result.getResult().get().getPackageDeclaration()
                    .map(declaration -> declaration.getNameAsString())
                    .orElse("")
            );
        } else {
            Logger.getLogger("PARSER").warning(
                () -> String.format("Cannot parse the source '%s': %s", path, result.getProblems())
            );
            pkg = Optional.empty();
        }
        return pkg;
    }

    private Optional<Path> root(final Path file, final String pkg) {
        Path dir = file.getParent();
        final List<String> parts = new ArrayList<>(Arrays.asList(pkg.split("\\.")));
        if (pkg.isEmpty()) {
            parts.clear();
        }
        while (!parts.isEmpty() && dir != null
            && dir.getFileName().toString().equals(parts.get(parts.size() - 1))) {
            parts.remove(parts.size() - 1);
            dir = dir.getParent();
        }
        final Optional<Path> root;
        if (parts.isEmpty() && dir != null) {
            root = Optional.of(dir);
        } else {
            root = Optional.empty();
        }
        return root;
    }

    private Stream<String> kinds(final JavaParser parser, final Path path) {
        return this.parse(parser, path).getResult().get().getTypes().stream()
            .filter(type -> type.getFullyQualifiedName().filter(new Names(this.filters)::covers).isPresent())
            .flatMap(
                type -> Stream.concat(
                    type.findAll(MethodCallExpr.class).stream()
                        .map(call -> this.kind(path, call, () -> this.kind(call.resolve()))),
                    type.findAll(ObjectCreationExpr.class).stream()
                        .map(
                            creation -> this.kind(
                                path,
                                creation,
                                () -> this.own(creation.resolve().declaringType())
                                    ? "Constructors"
                                    : "Outside Calls"
                            )
                        )
                )
            );
    }

    private String kind(final Path path, final Node call, final Supplier<String> resolution) {
        String kind;
        try {
            kind = resolution.get();
        } catch (final StackOverflowError ex) {
            Logger.getLogger("SOLVER").warning(
                () -> String.format(
                    "The solver overflowed the stack on the call at %s:%s",
                    path,
                    call.getBegin()
                        .map(pos -> String.format("%d:%d", pos.line, pos.column))
                        .orElse("?")
                )
            );
            kind = "Unresolved Calls";
        } catch (final RuntimeException ex) {
            kind = "Unresolved Calls";
        }
        return kind;
    }

    private String kind(final ResolvedMethodDeclaration method) {
        final String kind;
        if (!this.own(method.declaringType())) {
            kind = "Outside Calls";
        } else if (method.isStatic()) {
            kind = "Static Methods";
        } else if (method.accessSpecifier() == AccessSpecifier.PRIVATE) {
            kind = "Instance Private Methods";
        } else {
            kind = "Instance Other Methods";
        }
        return kind;
    }

    private boolean own(final ResolvedReferenceTypeDeclaration type) {
        return new Names(this.filters).covers(type.getQualifiedName()) && type.toAst().isPresent();
    }

    private ParseResult<CompilationUnit> parse(final JavaParser parser, final Path path) {
        try {
            return parser.parse(path);
        } catch (final IOException ex) {
            throw new IllegalStateException(String.format("Cannot read the source '%s'", path), ex);
        }
    }
}
