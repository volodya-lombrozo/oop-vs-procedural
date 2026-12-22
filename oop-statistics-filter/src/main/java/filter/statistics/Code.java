package filter.statistics;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.Range;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.BodyDeclaration;
import com.github.javaparser.ast.body.EnumConstantDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import filter.Application;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import org.cactoos.scalar.Sticky;
import org.cactoos.scalar.Unchecked;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.LineNumberNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/**
 * The code of one release of a library, as the JARs that ran and the production sources
 * they were built from, which gives a reader the source of a class whose object a site
 * allocates and the source of the member that allocates it.
 *
 * <p>The bytecode leads to the source: a class names its source file, and the line numbers of
 * its methods tell where in that file its code lies. The source of a class is the smallest
 * declaration of a type, body of an anonymous class, or body of an enum constant that holds
 * every line of its methods, so a nested class comes without its outer class and an anonymous
 * class comes as the expression that creates it. The member that allocates an object is the
 * method, constructor, initializer, or field of a named type that holds the line of a
 * {@code new} of its class in the bytecode of the method, so a lambda or an anonymous class
 * leads to the member that holds it, and a static initializer to the field that it fills.
 * Each source comes with its comment, as the lines of the file show it. A class that no JAR
 * compiles, a class without line numbers or a source file in the production sources, and a
 * member that the bytecode does not show allocating the class give nothing.</p>
 */
public final class Code {

    private final Iterable<Path> jars;

    private final Unchecked<Map<String, Path>> files;

    public Code(final Iterable<Path> jars, final Application sources) {
        this(jars, new Unchecked<>(new Sticky<>(() -> Code.index(sources.path()))));
    }

    private Code(final Iterable<Path> jars, final Unchecked<Map<String, Path>> files) {
        this.jars = jars;
        this.files = files;
    }

    public Optional<String> type(final String name) {
        return this.node(name).flatMap(
            node -> this.source(
                node,
                unit -> {
                    final List<Integer> lines = node.methods.stream()
                        .flatMap(method -> Code.lines(method, insn -> true))
                        .collect(Collectors.toList());
                    final List<Node> nodes = new ArrayList<>(0);
                    if (!lines.isEmpty()) {
                        Code.smallest(
                            unit,
                            candidate -> candidate instanceof TypeDeclaration
                                || candidate instanceof ObjectCreationExpr
                                    && ((ObjectCreationExpr) candidate).getAnonymousClassBody().isPresent()
                                || candidate instanceof EnumConstantDeclaration
                                    && !((EnumConstantDeclaration) candidate).getClassBody().isEmpty(),
                            Collections.min(lines),
                            Collections.max(lines)
                        ).ifPresent(nodes::add);
                    }
                    return nodes;
                }
            )
        );
    }

    public Optional<String> allocation(final String caller, final String method, final String type) {
        return this.node(caller).flatMap(
            node -> this.source(
                node,
                unit -> {
                    final List<Optional<Node>> found = node.methods.stream()
                        .filter(candidate -> method.equals(candidate.name + candidate.desc))
                        .flatMap(
                            candidate -> Code.lines(
                                candidate,
                                insn -> insn.getOpcode() == Opcodes.NEW
                                    && ((TypeInsnNode) insn).desc.equals(type.replace('.', '/'))
                            )
                        )
                        .distinct()
                        .sorted()
                        .map(
                            line -> Code.smallest(
                                unit,
                                candidate -> candidate instanceof BodyDeclaration
                                    && !(candidate instanceof TypeDeclaration)
                                    && candidate.getParentNode().filter(TypeDeclaration.class::isInstance).isPresent(),
                                line,
                                line
                            )
                        )
                        .collect(Collectors.toList());
                    final List<Node> nodes = new ArrayList<>(0);
                    if (found.stream().allMatch(Optional::isPresent)) {
                        found.stream().map(Optional::get).distinct().forEach(nodes::add);
                    }
                    return nodes;
                }
            )
        );
    }

    private Optional<String> source(final ClassNode node, final Function<CompilationUnit, List<Node>> pick) {
        final String folder = node.name.substring(0, node.name.lastIndexOf('/') + 1);
        Optional<String> text = Optional.empty();
        if (node.sourceFile != null && this.files.value().containsKey(folder + node.sourceFile)) {
            final String source = Code.read(this.files.value().get(folder + node.sourceFile));
            final Optional<CompilationUnit> unit = new JavaParser(
                new ParserConfiguration().setLanguageLevel(ParserConfiguration.LanguageLevel.RAW)
            ).parse(source).getResult();
            if (unit.isPresent()) {
                final List<Node> nodes = pick.apply(unit.get());
                if (!nodes.isEmpty()) {
                    final String[] rows = source.split("\\R", -1);
                    text = Optional.of(
                        nodes.stream().map(found -> Code.slice(rows, found)).collect(Collectors.joining("\n\n"))
                    );
                }
            }
        }
        return text;
    }

    private static Stream<Integer> lines(final MethodNode method, final Predicate<AbstractInsnNode> wanted) {
        final List<Integer> lines = new ArrayList<>(0);
        int line = -1;
        for (final AbstractInsnNode insn : method.instructions) {
            if (insn instanceof LineNumberNode) {
                line = ((LineNumberNode) insn).line;
            } else if (line > 0 && insn.getOpcode() >= 0 && wanted.test(insn)) {
                lines.add(line);
            }
        }
        return lines.stream();
    }

    private Optional<ClassNode> node(final String name) {
        final String entry = String.format("%s.class", name.replace('.', '/'));
        Optional<ClassNode> found = Optional.empty();
        for (final Path jar : this.jars) {
            try (JarFile file = new JarFile(jar.toFile())) {
                final JarEntry item = file.getJarEntry(entry);
                if (item != null) {
                    final ClassNode node = new ClassNode();
                    try (InputStream input = file.getInputStream(item)) {
                        new ClassReader(input).accept(node, ClassReader.SKIP_FRAMES);
                    }
                    found = Optional.of(node);
                    break;
                }
            } catch (final IOException ex) {
                throw new UncheckedIOException(String.format("Cannot read the class '%s' from '%s'", name, jar), ex);
            }
        }
        return found;
    }

    private static Optional<Node> smallest(
        final CompilationUnit unit,
        final Predicate<Node> kind,
        final int first,
        final int last
    ) {
        return unit.findAll(Node.class).stream()
            .filter(kind)
            .filter(node -> Code.covers(node, first, last))
            .min(Comparator.comparingInt(node -> node.getRange().map(Range::getLineCount).orElse(Integer.MAX_VALUE)));
    }

    private static boolean covers(final Node node, final int first, final int last) {
        return node.getRange().filter(range -> range.begin.line <= first && range.end.line >= last).isPresent();
    }

    private static String slice(final String[] rows, final Node node) {
        final Range range = node.getRange().get();
        final int begin = node.getComment()
            .flatMap(Node::getRange)
            .map(comment -> Math.min(comment.begin.line, range.begin.line))
            .orElse(range.begin.line);
        return String.join("\n", Arrays.asList(rows).subList(begin - 1, range.end.line));
    }

    private static String read(final Path file) {
        try {
            return new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        } catch (final IOException ex) {
            throw new UncheckedIOException(String.format("Cannot read the source '%s'", file), ex);
        }
    }

    private static Map<String, Path> index(final Path sources) {
        final Map<String, Path> files = new LinkedHashMap<>(0);
        for (final Path file : new ProductionFiles(sources)) {
            final String path = StreamSupport.stream(sources.relativize(file).spliterator(), false)
                .map(Path::toString)
                .collect(Collectors.joining("/"));
            for (int slash = path.indexOf('/'); slash >= 0; slash = path.indexOf('/', slash + 1)) {
                files.putIfAbsent(path.substring(slash + 1), file);
            }
            files.putIfAbsent(path, file);
        }
        return files;
    }
}
