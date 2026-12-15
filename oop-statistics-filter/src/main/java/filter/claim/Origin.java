package filter.claim;

/**
 * The class that a text of a profile names, alone or in front of one of its methods, which
 * tells whether the JDK generated it as a proxy while the program ran.
 * The JDK names every proxy "$Proxy" with a number and puts it into a package that it
 * numbers, such as jdk.proxy2, or into the package of an interface that is not public,
 * which may be a package of a library or no package at all.
 * A class of a library that is nested and named alike follows the name of its outer class,
 * not a dot, and the JDK generates neither nested classes nor lambdas for a proxy, so a
 * name that goes on after the number is not that of a proxy.
 */
public final class Origin {

    private final String text;

    public Origin(final String text) {
        this.text = text;
    }

    public boolean proxy() {
        return this.text.matches("([^(]*\\.)?\\$Proxy[0-9]+(\\.[^.(]+\\(.*)?");
    }
}
