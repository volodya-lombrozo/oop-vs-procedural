package agent;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import org.objectweb.asm.Type;

/**
 * The class that declares the method which a call runs on a receiver class: the nearest
 * class up the hierarchy of the receiver that declares the method, or else the interface
 * that gives it by default, or a question mark when no class or interface declares it or
 * the JVM cannot link one of them.
 */
final class Target {

    private final Class<?> receiver;

    private final String method;

    Target(final Class<?> receiver, final String method) {
        this.receiver = receiver;
        this.method = method;
    }

    String name() {
        String name = "?";
        try {
            for (Class<?> type = this.receiver; type != null && "?".equals(name); type = type.getSuperclass()) {
                if (this.declares(type, false)) {
                    name = type.getName();
                }
            }
            final Deque<Class<?>> queue = new ArrayDeque<>(0);
            for (Class<?> type = this.receiver; type != null; type = type.getSuperclass()) {
                queue.addAll(Arrays.asList(type.getInterfaces()));
            }
            while ("?".equals(name) && !queue.isEmpty()) {
                final Class<?> face = queue.poll();
                if (this.declares(face, true)) {
                    name = face.getName();
                }
                queue.addAll(Arrays.asList(face.getInterfaces()));
            }
        } catch (final LinkageError ex) {
            name = "?";
        }
        return name;
    }

    private boolean declares(final Class<?> type, final boolean defaults) {
        return Arrays.stream(type.getDeclaredMethods())
            .filter(candidate -> !Modifier.isStatic(candidate.getModifiers()))
            .filter(candidate -> !defaults || candidate.isDefault())
            .anyMatch(candidate -> this.method.equals(Target.signature(candidate)));
    }

    private static String signature(final Method candidate) {
        return candidate.getName() + Type.getMethodDescriptor(candidate);
    }
}
