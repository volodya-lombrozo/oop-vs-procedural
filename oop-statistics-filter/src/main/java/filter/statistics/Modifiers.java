package filter.statistics;

import java.util.Arrays;
import java.util.Collection;
import java.util.EnumSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.EqualsAndHashCode;

/**
 * The kind of an executed method, as the set of its modifiers.
 */
@EqualsAndHashCode
public final class Modifiers {

    private final Collection<Modifier> modifiers;

    Modifiers(Modifier... modifiers) {
        this(Arrays.asList(modifiers));
    }

    Modifiers(final Modifiers origin, final Modifier extra) {
        this(Stream.concat(origin.modifiers.stream(), Stream.of(extra)).collect(Collectors.toList()));
    }

    Modifiers(final Collection<Modifier> modifiers) {
        this.modifiers = EnumSet.copyOf(modifiers);
    }

    boolean isInstancePrivate() {
        return this.modifiers.contains(Modifier.PRIVATE)
            && this.modifiers.contains(Modifier.INSTANCE);
    }

    boolean isInstancePackage() {
        return this.modifiers.contains(Modifier.PACKAGE_PRIVATE)
            && this.modifiers.contains(Modifier.INSTANCE);
    }

    boolean isInstanceProtected() {
        return this.modifiers.contains(Modifier.PROTECTED)
            && this.modifiers.contains(Modifier.INSTANCE);
    }

    boolean isInstancePublic() {
        return this.modifiers.contains(Modifier.PUBLIC)
            && this.modifiers.contains(Modifier.INSTANCE);
    }

    boolean isStaticPrivate() {
        return this.modifiers.contains(Modifier.PRIVATE)
            && this.modifiers.contains(Modifier.STATIC);
    }

    boolean isStaticPackagePrivate() {
        return this.modifiers.contains(Modifier.PACKAGE_PRIVATE)
            && this.modifiers.contains(Modifier.STATIC);
    }

    boolean isStaticProtected() {
        return this.modifiers.contains(Modifier.PROTECTED)
            && this.modifiers.contains(Modifier.STATIC);
    }

    boolean isStaticPublic() {
        return this.modifiers.contains(Modifier.PUBLIC)
            && this.modifiers.contains(Modifier.STATIC);
    }

    boolean isConstructor() {
        return this.modifiers.contains(Modifier.CONSTRUCTOR);
    }

    boolean isSynthetic() {
        return this.modifiers.contains(Modifier.SYNTHETIC);
    }

    boolean isNotFound() {
        return this.modifiers.contains(Modifier.NOT_FOUND);
    }

    boolean isUnsourced() {
        return this.modifiers.contains(Modifier.UNSOURCED);
    }

    boolean isStray() {
        return this.modifiers.contains(Modifier.NOT_FOUND)
            && !this.modifiers.contains(Modifier.GENERATED);
    }
}
