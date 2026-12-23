package filter.statistics;

import filter.claim.Names;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.logging.Logger;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * The instance methods with a body that the classes of a library compile, each under the
 * text with which the agent names it in a profile, labelled by what their bytecode tells
 * about their need for an object, so that the paper can count the methods that never load
 * this, override nothing, are overridden by no class of the library, and are neither hooks of
 * serialization, nor methods of inner classes compiled before Java 16, nor undecided for a
 * missing ancestor, which makes them candidates for static methods.
 *
 * <p>Constructors, static initializers, static, abstract, and native methods, and the
 * synthetic and bridge methods that the compiler writes, are not decisions of a developer
 * about an object, so they stay out. A method that loads this, which is local variable zero
 * of an instance method, uses its object, and so does a synchronized method, which locks it
 * without loading it.</p>
 *
 * <p>A method that never loads this may still need its object to be dispatched. It overrides
 * or implements another method when a proper superclass or superinterface of its class, at
 * any depth, declares an instance method that is not private, with the same name and the same
 * descriptor, which is how the JVM selects methods, and a method that is package-private
 * counts only from a class of the same package. A generic or covariant override has another
 * descriptor than the method it overrides, but the compiler then writes a bridge in the same
 * class that calls it, so a method that a bridge of its class calls overrides another as
 * well. A method that a class of the library overrides, by the same rules, must also stay an
 * instance method, such as an empty hook that a subclass fills. So must a method that a class
 * of the library inherits from a proper superclass, at any depth, and that implements for that
 * class an instance method of one of its superinterfaces, at any depth, with the same name and
 * descriptor, or that a bridge of that class calls, since the class needs it to be dispatched,
 * and only the nearest declaration up the superclasses counts. A bridge that calls a method
 * with its own name and descriptor, which the compiler writes into a public class for a public
 * method that it inherits from a package-private superclass, only widens access, so it is not
 * a declaration of the class, and the method counts as inherited. Classes outside the library
 * may override its methods too, but no bytecode of ours tells which, so they do not count.</p>
 *
 * <p>Serialization calls a few methods of a serializable class by reflection on an object and
 * ignores them when they are static, as ObjectStreamClass of the JDK looks them up, so a method
 * that never loads this, overrides nothing, and is overridden by nothing, but is such a hook,
 * counts as a hook, apart from the selfless ones, even in an inner class before Java 16, since
 * it could not be static in any release. The hooks are writeReplace and readResolve, with no
 * parameters and the return type Object, at any access, and the private writeObject,
 * readObject, and readObjectNoData, with an ObjectOutputStream, an ObjectInputStream, and no
 * parameter, returning void. The class must be serializable through one of its ancestors that
 * were found, and it must be neither an interface, whose methods serialization never looks up,
 * nor an enum, which serialization writes by name, and the last three count only when it is
 * neither externalizable nor a record. When an ancestor is missing and such a method is not
 * known to be a hook, it counts as unresolved, even when it is private. A hook that the class
 * inherits from a superclass that is not serializable does not count, since no bytecode of the
 * superclass tells it.</p>
 *
 * <p>Before JEP 395, an inner class could not declare a static method, so a method that never
 * loads this, overrides nothing, and is overridden by nothing, but belongs to an inner, local,
 * or anonymous class whose class file has a major version below 60, which is Java 16, counts
 * as inner, apart from the selfless ones, and so does such a method when it is private or its
 * ancestors cannot all be found. The class is inner when the inner classes attribute of its
 * own class file holds an entry for it without the static flag, or an entry without an outer
 * class or a simple name, which marks a local or an anonymous class, whatever its flags, since
 * such a class could not declare a static method before Java 16 even in a static context. A
 * static nested class can always declare a static method, and so can any inner class from
 * version 60.</p>
 *
 * <p>A default method of an interface counts like a method of a class, so it is selfless when
 * it never loads this and no class of the library overrides it, even though a static method of
 * an interface cannot be called through an instance and so its callers would have to name the
 * interface.</p>
 *
 * <p>The ancestors of a class are looked up in the JARs of the library first, then in the
 * JARs of its dependencies, and then in the JDK that runs the filter, which is the JDK that
 * ran the profiles, never in the classpath of the filter itself. When an ancestor is missing
 * from all of them, a method that is not private, overrides nothing that was found, is
 * overridden by nothing, and is neither a hook nor inner may still override a method of the
 * missing class, so it counts as unresolved, apart from the selfless ones, and a warning names
 * the missing class. For the same reason, when an ancestor of a class of the library is
 * missing, a public instance method that the class inherits from a proper superclass, by its
 * nearest declaration, may implement a method of the missing class for it, so it counts as
 * unresolved too. A private method overrides nothing, so it needs no ancestors, unless it has
 * the name and descriptor of a hook.</p>
 */
public final class SelflessMethods {

    private final Iterable<Path> jars;

    private final Iterable<Path> dependencies;

    private final String[] filters;

    public SelflessMethods(final Iterable<Path> jars, final Iterable<Path> dependencies, final String... filters) {
        this.jars = jars;
        this.dependencies = dependencies;
        this.filters = filters.clone();
    }

    public Map<String, Selflessness> methods() {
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
            own.removeIf(name -> !new Names(this.filters).covers(name.replace('/', '.')));
            final Map<String, Optional<ClassNode>> headers = new HashMap<>(0);
            final Set<String> overridden = new HashSet<>(0);
            final Set<String> exposed = new HashSet<>(0);
            for (final String name : own) {
                final ClassNode child = this.read(entries.get(name), owners.get(name), ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
                final Set<String> missing = new HashSet<>(0);
                final List<ClassNode> ancestors = this.ancestors(child, entries, owners, headers, missing);
                for (final ClassNode ancestor : ancestors) {
                    for (final MethodNode method : ancestor.methods) {
                        if (this.overrides(child, ancestor, method)) {
                            overridden.add(new CompiledMethod(ancestor.name, method.access, method.name, method.desc).signature());
                        }
                    }
                }
                overridden.addAll(this.inherited(child, ancestors, entries, owners, headers));
                if (!missing.isEmpty() && (child.access & Opcodes.ACC_INTERFACE) == 0) {
                    exposed.addAll(this.exposed(child, entries, owners, headers));
                }
            }
            final Map<String, Selflessness> all = new HashMap<>(0);
            for (final String name : own) {
                final ClassNode node = this.read(entries.get(name), owners.get(name), ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
                final Set<String> bridged = this.bridged(node);
                for (final MethodNode method : node.methods) {
                    if (this.candidate(method)) {
                        final String signature = new CompiledMethod(node.name, method.access, method.name, method.desc).signature();
                        all.put(signature, this.label(node, method, bridged, overridden.contains(signature), exposed.contains(signature), entries, owners, headers));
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

    private Selflessness label(
        final ClassNode node,
        final MethodNode method,
        final Set<String> bridged,
        final boolean overridden,
        final boolean exposed,
        final Map<String, JarEntry> entries,
        final Map<String, JarFile> owners,
        final Map<String, Optional<ClassNode>> headers
    ) {
        final Selflessness label;
        if ((method.access & Opcodes.ACC_SYNCHRONIZED) != 0 || this.loads(method)) {
            label = Selflessness.BOUND;
        } else {
            final boolean open = (method.access & Opcodes.ACC_PRIVATE) == 0;
            final Set<String> missing = new HashSet<>(0);
            final List<ClassNode> ancestors = this.ancestors(node, entries, owners, headers, missing);
            final boolean overriding = open && (
                bridged.contains(method.name + method.desc) || ancestors.stream().anyMatch(
                    ancestor -> ancestor.methods.stream().anyMatch(
                        other -> other.name.equals(method.name) && other.desc.equals(method.desc)
                            && this.overrides(node, ancestor, other)
                    )
                )
            );
            if (overriding) {
                label = Selflessness.OVERRIDING;
            } else if (open && overridden) {
                label = Selflessness.OVERRIDDEN;
            } else if (this.hook(node, method, ancestors)) {
                label = Selflessness.HOOK;
            } else if (this.inner(node)) {
                label = Selflessness.INNER;
            } else if ((open || this.hooked(method)) && (exposed || !missing.isEmpty())) {
                label = Selflessness.UNRESOLVED;
            } else {
                label = Selflessness.SELFLESS;
            }
        }
        return label;
    }

    private boolean hook(final ClassNode node, final MethodNode method, final List<ClassNode> ancestors) {
        final Set<String> names = new HashSet<>(0);
        ancestors.forEach(ancestor -> names.add(ancestor.name));
        final boolean serializable = (node.access & Opcodes.ACC_INTERFACE) == 0
            && names.contains("java/io/Serializable") && !names.contains("java/lang/Enum");
        final boolean custom = !names.contains("java/io/Externalizable") && !"java/lang/Record".equals(node.superName);
        return serializable && this.hooked(method)
            && ("()Ljava/lang/Object;".equals(method.desc) || custom);
    }

    private boolean hooked(final MethodNode method) {
        final boolean replacing = "()Ljava/lang/Object;".equals(method.desc)
            && ("writeReplace".equals(method.name) || "readResolve".equals(method.name));
        final boolean streaming = "writeObject(Ljava/io/ObjectOutputStream;)V".equals(method.name + method.desc)
            || "readObject(Ljava/io/ObjectInputStream;)V".equals(method.name + method.desc)
            || "readObjectNoData()V".equals(method.name + method.desc);
        return replacing || streaming && (method.access & Opcodes.ACC_PRIVATE) != 0;
    }

    private boolean inner(final ClassNode node) {
        return (node.version & 0xFFFF) < Opcodes.V16 && node.innerClasses.stream().anyMatch(
            entry -> entry.name.equals(node.name)
                && (entry.outerName == null || entry.innerName == null || (entry.access & Opcodes.ACC_STATIC) == 0)
        );
    }

    private boolean candidate(final MethodNode method) {
        return (method.access & (Opcodes.ACC_STATIC | Opcodes.ACC_ABSTRACT | Opcodes.ACC_NATIVE
            | Opcodes.ACC_SYNTHETIC | Opcodes.ACC_BRIDGE)) == 0
            && !"<init>".equals(method.name) && !"<clinit>".equals(method.name);
    }

    private boolean loads(final MethodNode method) {
        final Instructions body = new Instructions();
        method.accept(body);
        return body.self();
    }

    private Set<String> bridged(final ClassNode node) {
        final Set<String> bridged = new HashSet<>(0);
        for (final MethodNode bridge : node.methods) {
            if ((bridge.access & Opcodes.ACC_BRIDGE) != 0) {
                final Instructions body = new Instructions();
                bridge.accept(body);
                body.invoked().stream()
                    .filter(call -> call.startsWith(String.format("%s.%s(", node.name, bridge.name)))
                    .map(call -> call.substring(node.name.length() + 1))
                    .forEach(bridged::add);
            }
        }
        return bridged;
    }

    private Set<String> inherited(
        final ClassNode child,
        final List<ClassNode> ancestors,
        final Map<String, JarEntry> entries,
        final Map<String, JarFile> owners,
        final Map<String, Optional<ClassNode>> headers
    ) {
        final Set<String> wanted = new HashSet<>(0);
        if ((child.access & Opcodes.ACC_INTERFACE) == 0) {
            for (final ClassNode ancestor : ancestors) {
                if ((ancestor.access & Opcodes.ACC_INTERFACE) != 0) {
                    ancestor.methods.stream()
                        .filter(method -> (method.access & (Opcodes.ACC_STATIC | Opcodes.ACC_PRIVATE)) == 0)
                        .forEach(method -> wanted.add(method.name + method.desc));
                }
            }
            for (final MethodNode bridge : child.methods) {
                if ((bridge.access & Opcodes.ACC_BRIDGE) != 0 && !this.relays(bridge)) {
                    final Instructions body = new Instructions();
                    bridge.accept(body);
                    body.invoked().stream()
                        .map(call -> call.substring(call.indexOf('.') + 1))
                        .filter(call -> call.startsWith(String.format("%s(", bridge.name)))
                        .forEach(wanted::add);
                }
            }
            child.methods.stream().filter(method -> !this.relays(method))
                .forEach(method -> wanted.remove(method.name + method.desc));
        }
        final Set<String> found = new HashSet<>(0);
        for (final String method : wanted) {
            final Predicate<MethodNode> same = other -> method.equals(other.name + other.desc)
                && (other.access & (Opcodes.ACC_STATIC | Opcodes.ACC_PRIVATE | Opcodes.ACC_BRIDGE)) == 0;
            Optional<ClassNode> parent = this.parent(child, entries, owners, headers);
            while (parent.isPresent() && parent.get().methods.stream().noneMatch(same)) {
                parent = this.parent(parent.get(), entries, owners, headers);
            }
            parent.ifPresent(
                owner -> owner.methods.stream().filter(same).forEach(
                    other -> found.add(new CompiledMethod(owner.name, other.access, other.name, other.desc).signature())
                )
            );
        }
        return found;
    }

    private Set<String> exposed(
        final ClassNode child,
        final Map<String, JarEntry> entries,
        final Map<String, JarFile> owners,
        final Map<String, Optional<ClassNode>> headers
    ) {
        final Set<String> seen = new HashSet<>(0);
        child.methods.stream().filter(method -> !this.relays(method))
            .forEach(method -> seen.add(method.name + method.desc));
        final Set<String> found = new HashSet<>(0);
        Optional<ClassNode> parent = this.parent(child, entries, owners, headers);
        while (parent.isPresent()) {
            final ClassNode owner = parent.get();
            for (final MethodNode method : owner.methods) {
                if ((method.access & Opcodes.ACC_BRIDGE) == 0 && seen.add(method.name + method.desc)
                    && (method.access & (Opcodes.ACC_STATIC | Opcodes.ACC_PUBLIC)) == Opcodes.ACC_PUBLIC) {
                    found.add(new CompiledMethod(owner.name, method.access, method.name, method.desc).signature());
                }
            }
            parent = this.parent(owner, entries, owners, headers);
        }
        return found;
    }

    private Optional<ClassNode> parent(
        final ClassNode node,
        final Map<String, JarEntry> entries,
        final Map<String, JarFile> owners,
        final Map<String, Optional<ClassNode>> headers
    ) {
        return Optional.ofNullable(node.superName).flatMap(name -> this.header(name, entries, owners, headers));
    }

    private boolean overrides(final ClassNode child, final ClassNode ancestor, final MethodNode method) {
        final boolean accessible;
        if ((method.access & (Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED)) != 0) {
            accessible = true;
        } else {
            accessible = this.pkg(child.name).equals(this.pkg(ancestor.name));
        }
        return accessible
            && (method.access & (Opcodes.ACC_STATIC | Opcodes.ACC_PRIVATE)) == 0
            && !"<init>".equals(method.name) && !"<clinit>".equals(method.name)
            && child.methods.stream().anyMatch(
                own -> own.name.equals(method.name) && own.desc.equals(method.desc)
                    && (own.access & (Opcodes.ACC_STATIC | Opcodes.ACC_PRIVATE)) == 0
                    && !this.relays(own)
            );
    }

    private boolean relays(final MethodNode method) {
        final Instructions body = new Instructions();
        method.accept(body);
        return (method.access & Opcodes.ACC_BRIDGE) != 0
            && body.invoked().stream().anyMatch(call -> call.endsWith(String.format(".%s%s", method.name, method.desc)));
    }

    private String pkg(final String name) {
        return name.substring(0, Math.max(name.lastIndexOf('/'), 0));
    }

    private List<ClassNode> ancestors(
        final ClassNode node,
        final Map<String, JarEntry> entries,
        final Map<String, JarFile> owners,
        final Map<String, Optional<ClassNode>> headers,
        final Set<String> missing
    ) {
        final List<ClassNode> found = new ArrayList<>(0);
        final Set<String> seen = new HashSet<>(0);
        final Deque<String> queue = new ArrayDeque<>(0);
        if (node.superName != null) {
            queue.add(node.superName);
        }
        queue.addAll(node.interfaces);
        while (!queue.isEmpty()) {
            final String name = queue.poll();
            if (!seen.add(name)) {
                continue;
            }
            final Optional<ClassNode> header = this.header(name, entries, owners, headers);
            if (header.isPresent()) {
                found.add(header.get());
                if (header.get().superName != null) {
                    queue.add(header.get().superName);
                }
                queue.addAll(header.get().interfaces);
            } else {
                missing.add(name);
            }
        }
        return found;
    }

    private Optional<ClassNode> header(
        final String name,
        final Map<String, JarEntry> entries,
        final Map<String, JarFile> owners,
        final Map<String, Optional<ClassNode>> headers
    ) {
        if (!headers.containsKey(name)) {
            final int flags = ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES;
            Optional<ClassNode> header = Optional.empty();
            if (entries.containsKey(name)) {
                header = Optional.of(this.read(entries.get(name), owners.get(name), flags));
            } else {
                try (InputStream input = ClassLoader.getPlatformClassLoader().getResourceAsStream(name + ".class")) {
                    if (input != null) {
                        final ClassNode node = new ClassNode();
                        new ClassReader(input).accept(node, flags);
                        header = Optional.of(node);
                    }
                } catch (final IOException ex) {
                    throw new UncheckedIOException(String.format("Cannot read the class '%s' of the JDK", name), ex);
                }
            }
            if (!header.isPresent()) {
                Logger.getLogger(SelflessMethods.class.getName()).warning(
                    () -> String.format(
                        "No JAR of the library under %s, of its dependencies, or of the JDK holds the ancestor class %s",
                        this.filters[0], name
                    )
                );
            }
            headers.put(name, header);
        }
        return headers.get(name);
    }

    private ClassNode read(final JarEntry entry, final JarFile file, final int flags) {
        final ClassNode node = new ClassNode();
        try (InputStream input = file.getInputStream(entry)) {
            new ClassReader(input).accept(node, flags);
        } catch (final IOException ex) {
            throw new UncheckedIOException(
                String.format("Cannot read the class '%s' of '%s'", entry.getName(), file.getName()), ex
            );
        }
        return node;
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
}
