package filter.statistics;

import filter.claim.Names;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
 * <p>A site is chained instead when its one call returns a class that the object belongs to:
 * its own class, one of its superclasses or superinterfaces at any depth, or Object, which the
 * erasure of a generic type often leaves. Such a call may return the object itself and pass it
 * on to further calls, as a fluent builder does in {@code new Builder().a().b()}, as a node of
 * a tree does when it returns this from {@code optimize()}, and as the string builder does that
 * the compiler writes for a concatenation of strings before Java 9. The ancestors are looked up
 * in the JARs of the library and of its dependencies, and then in the JDK that runs the filter,
 * and a class that none of them holds ends the search. The rule also catches calls that return
 * another object, such as {@code new BigDecimal(text).add(one)} or a generic {@code get()}, so it
 * leans towards fewer disposable sites.</p>
 *
 * <p>The bytecode of the site alone cannot tell what the constructor or the call do with the
 * object inside: a constructor that registers this somewhere, or a call that stores it, keeps
 * it alive. So a site that the rule above would call disposable is disposable only when the
 * object also stays inside its constructor, its one call, and the finalize method of its class,
 * which the VM may call before it drops the object, at any depth, as {@link Escapes} decides
 * from the bytecode of the library, of its dependencies, and of the JDK. The object leaks, and
 * the site is kept, when a callee that receives it stores it into a field or an array, returns
 * it, throws it, or captures it in a lambda. The site is unresolved instead when
 * a callee cannot be known, such as a method of a class that no JAR holds, a native method, or
 * an interface call of another object that takes the object as an argument, or when the search
 * meets more distinct callees than its bound, which is a thousand unless the caller sets
 * another. Unresolved sites are counted apart, so the disposable ones are a lower bound. A
 * method whose data flow ASM cannot follow, which a warning names, gives no sites, so its
 * allocations stay unmatched.</p>
 *
 * <p>Every body keeps the sites that the agent probes, calls of every kind except invokedynamic
 * and allocations, in the order of the bytecode, so that a row of a probed run can be matched
 * with one of them, as {@link ProbedBody} explains. A class that several JARs of the library hold
 * counts once, from the first of them. The filters choose the classes whose sites count, and
 * every site counts whatever class it allocates, so that {@link StatisticsCaseDisposable} can
 * count apart the disposable sites that allocate a class of the library itself.</p>
 */
public final class DisposableSites {

    private final Iterable<Path> jars;

    private final Iterable<Path> dependencies;

    private final int bound;

    private final String[] filters;

    public DisposableSites(final Iterable<Path> jars, final Iterable<Path> dependencies, final String... filters) {
        this(jars, dependencies, 1000, filters);
    }

    public DisposableSites(
        final Iterable<Path> jars,
        final Iterable<Path> dependencies,
        final int bound,
        final String... filters
    ) {
        this.jars = jars;
        this.dependencies = dependencies;
        this.bound = bound;
        this.filters = filters.clone();
    }

    public Map<String, ProbedBody> sites() {
        final List<JarFile> files = new ArrayList<>(0);
        try {
            final Map<String, JarEntry> entries = new LinkedHashMap<>(0);
            final Map<String, JarFile> owners = new HashMap<>(0);
            final List<String> own = new ArrayList<>(0);
            for (final Path jar : this.jars) {
                own.addAll(this.index(this.open(jar, files), entries, owners));
            }
            for (final Path jar : this.dependencies) {
                this.index(this.open(jar, files), entries, owners);
            }
            final Lineage lineage = new Lineage(entries, owners, new HashMap<>(0));
            final Escapes escapes = new Escapes(new Classpath(entries, owners, new HashMap<>(0)), this.bound);
            final Map<String, ProbedBody> all = new LinkedHashMap<>(0);
            for (final String name : own) {
                if (new Names(this.filters).covers(name.replace('/', '.'))) {
                    final ClassNode node = new ClassNode();
                    try (InputStream input = owners.get(name).getInputStream(entries.get(name))) {
                        new ClassReader(input).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
                    } catch (final IOException ex) {
                        throw new UncheckedIOException(String.format("Cannot read the class '%s'", name), ex);
                    }
                    for (final MethodNode method : node.methods) {
                        this.label(node, method, lineage, escapes, all);
                    }
                }
            }
            return all;
        } finally {
            for (final JarFile file : files) {
                try {
                    file.close();
                } catch (final IOException ex) {
                    throw new UncheckedIOException(String.format("Cannot close the JAR '%s'", file.getName()), ex);
                }
            }
        }
    }

    private List<String> index(
        final JarFile file,
        final Map<String, JarEntry> entries,
        final Map<String, JarFile> owners
    ) {
        final List<String> names = new ArrayList<>(0);
        try {
            for (final JarEntry entry : new ClassEntries(file, Runtime.version().feature()).all()) {
                final String name = entry.getName().replaceFirst("^META-INF/versions/\\d+/", "")
                    .replaceFirst("\\.class$", "");
                if (!entries.containsKey(name)) {
                    entries.put(name, entry);
                    owners.put(name, file);
                    names.add(name);
                }
            }
        } catch (final IOException ex) {
            throw new UncheckedIOException(String.format("Cannot list the classes of '%s'", file.getName()), ex);
        }
        return names;
    }

    private JarFile open(final Path jar, final List<JarFile> files) {
        try {
            final JarFile file = new JarFile(jar.toFile());
            files.add(file);
            return file;
        } catch (final IOException ex) {
            throw new UncheckedIOException(String.format("Cannot open the JAR '%s'", jar), ex);
        }
    }

    private void label(
        final ClassNode node,
        final MethodNode method,
        final Lineage lineage,
        final Escapes escapes,
        final Map<String, ProbedBody> all
    ) {
        final List<String> heads = new ArrayList<>(0);
        final Map<Integer, Disposal> labels = new HashMap<>(0);
        final Uses uses = new Uses();
        try {
            if (method.instructions.size() > 0) {
                new Analyzer<>(uses).analyze(node.name, method);
            }
            for (final AbstractInsnNode insn : method.instructions) {
                if (insn.getOpcode() == Opcodes.NEW) {
                    labels.put(heads.size(), uses.disposal((TypeInsnNode) insn, lineage, escapes));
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
