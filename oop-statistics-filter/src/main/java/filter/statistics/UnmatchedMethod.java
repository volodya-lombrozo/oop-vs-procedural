package filter.statistics;

/**
 * A method that a profile names and that no JAR of its library compiles, whose class tells
 * whether a program generated it while it ran.
 * Apache Derby compiles every SQL statement into a class of its package org.apache.derby.exe
 * and names the class with the letters "ac", a unique identifier of five hexadecimal numbers
 * joined by the letter "x", and a hexadecimal counter.
 * The JDK names every proxy "$Proxy" with a number, and puts the proxy of an interface that
 * is not public into the package of that interface, which may be a package of a library.
 * A method of any other class stays stray, since nothing that we know explains why no JAR
 * compiles it.
 */
final class UnmatchedMethod {

    private final String text;

    UnmatchedMethod(final String text) {
        this.text = text;
    }

    Modifiers modifiers() {
        if (!this.text.matches("[^(]+\\.[^.(]+\\(.*")) {
            throw new IllegalArgumentException(
                String.format("The text '%s' names no method of a class", this.text)
            );
        }
        final String owner = this.text.substring(0, this.text.lastIndexOf('.', this.text.indexOf('(')));
        final Modifiers modifiers;
        if (owner.matches("org\\.apache\\.derby\\.exe\\.ac[0-9a-f]+(x[0-9a-f]+){4}")
            || owner.matches(".+\\.\\$Proxy[0-9]+")) {
            modifiers = new Modifiers(Modifier.NOT_FOUND, Modifier.GENERATED);
        } else {
            modifiers = new Modifiers(Modifier.NOT_FOUND);
        }
        return modifiers;
    }
}
