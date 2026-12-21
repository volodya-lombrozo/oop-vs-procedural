package filter.statistics;

import filter.claim.Names;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.logging.Logger;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.AnalyzerException;

/**
 * The allocation sites that the classes of a library compile, each in the body of its method
 * under the text with which the agent names that method in a probed run, labelled by what
 * the bytecode does with the object that the site creates, so that the paper can count the
 * objects that a program creates only to call one method on them, as in
 * {@code new Formatter().format(value)}, which a static method would serve without any object.
 *
 * <p>A site is disposable when its object, once the compiler pushed it with a new and copied
 * it with a dup, reaches exactly two instructions: the invokespecial of its constructor and
 * one invokevirtual, invokeinterface, or invokespecial of another method that takes it as the
 * receiver. The arguments of that call may be computed in between, with other objects created
 * and called there. The data flow analysis of ASM follows the object on every path, so the two
 * branches of a conditional whose result receives the call are both disposable. The object
 * lives longer, and the site is kept, when it reaches anything else: a local variable, a field,
 * an array, an argument of any method, a constructor, or an invokedynamic, which is how a bound
 * method reference or a lambda captures it, a return, a throw, a lock, a comparison, a cast, or
 * the read of one of its fields. So is a site whose object reaches no call, such as one created
 * for its constructor alone and dropped with a pop.</p>
 *
 * <p>A site is chained instead when its one call returns the class of the object or the class
 * that the call names, since such a call may return the object itself and pass it on to further
 * calls, as a fluent builder does in {@code new Builder().a().b()} and as the string builder does
 * that the compiler writes for a concatenation of strings before Java 9. This rule also catches
 * calls that return a new object of the same class, such as {@code new BigDecimal(text).add(one)},
 * so it leans towards fewer disposable sites.</p>
 *
 * <p>The bytecode of the site cannot tell what the constructor or the call do with the object
 * inside: a constructor that registers this somewhere, or a call that stores it, keeps it alive
 * though its site is disposable. A method whose data flow ASM cannot follow, which a warning
 * names, gives no sites, so its allocations stay unmatched.</p>
 *
 * <p>Every body keeps the sites that the agent probes, calls of every kind except invokedynamic
 * and allocations, in the order of the bytecode, so that a row of a probed run can be matched
 * with one of them, as {@link ProbedBody} explains. A class that several JARs of the library hold
 * counts once, from the first of them.</p>
 */
public final class DisposableSites {

    private final Iterable<Path> jars;

    private final String[] filters;

    public DisposableSites(final Iterable<Path> jars, final String... filters) {
        this.jars = jars;
        this.filters = filters.clone();
    }

    public Map<String, ProbedBody> sites() {
        final Map<String, ProbedBody> all = new LinkedHashMap<>(0);
        final Set<String> seen = new HashSet<>(0);
        for (final Path jar : this.jars) {
            try (JarFile file = new JarFile(jar.toFile())) {
                for (final JarEntry entry : new ClassEntries(file, Runtime.version().feature()).all()) {
                    final ClassNode node = new ClassNode();
                    try (InputStream input = file.getInputStream(entry)) {
                        new ClassReader(input).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
                    }
                    if (seen.add(node.name) && new Names(this.filters).covers(node.name.replace('/', '.'))) {
                        for (final MethodNode method : node.methods) {
                            this.label(node, method, all);
                        }
                    }
                }
            } catch (final IOException ex) {
                throw new UncheckedIOException(String.format("Cannot read the classes of the JAR '%s'", jar), ex);
            }
        }
        return all;
    }

    private void label(final ClassNode node, final MethodNode method, final Map<String, ProbedBody> all) {
        final List<String> heads = new ArrayList<>(0);
        final Map<Integer, Disposal> labels = new HashMap<>(0);
        final Uses uses = new Uses();
        try {
            if (method.instructions.size() > 0) {
                new Analyzer<>(uses).analyze(node.name, method);
            }
            for (final AbstractInsnNode insn : method.instructions) {
                if (insn.getOpcode() == Opcodes.NEW) {
                    labels.put(heads.size(), uses.disposal((TypeInsnNode) insn));
                    heads.add(String.format("new,%s,,", ((TypeInsnNode) insn).desc.replace('/', '.')));
                } else if (insn.getType() == AbstractInsnNode.METHOD_INSN) {
                    final MethodInsnNode call = (MethodInsnNode) insn;
                    heads.add(
                        String.format(
                            "%s,%s,%s,%s",
                            this.kind(call.getOpcode()), call.owner.replace('/', '.'),
                            call.name, call.desc
                        )
                    );
                }
            }
            if (!labels.isEmpty()) {
                all.put(
                    String.format("%s,%s%s", node.name.replace('/', '.'), method.name, method.desc),
                    new ProbedBody(heads, labels)
                );
            }
        } catch (final AnalyzerException ex) {
            Logger.getLogger(DisposableSites.class.getName()).warning(
                String.format(
                    "Cannot follow the data flow of %s.%s%s, so its allocation sites stay unmatched: %s",
                    node.name, method.name, method.desc, ex.getMessage()
                )
            );
        }
    }

    private String kind(final int opcode) {
        final String kind;
        if (opcode == Opcodes.INVOKEVIRTUAL) {
            kind = "virtual";
        } else if (opcode == Opcodes.INVOKEINTERFACE) {
            kind = "interface";
        } else if (opcode == Opcodes.INVOKESTATIC) {
            kind = "static";
        } else {
            kind = "special";
        }
        return kind;
    }
}
