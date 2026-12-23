package filter.statistics;

/**
 * What the bytecode of an instance method with a body tells about its need for an object:
 * it loads this or locks it, it never loads this but overrides or implements another
 * method, a class of its own library overrides it or inherits it to implement an interface,
 * it is a hook of serialization, such as readResolve, which the JDK ignores when it is static,
 * its class is an inner, local, or anonymous class compiled for a release of Java before 16,
 * which cannot declare a static method, its ancestors or those of a class that inherits it
 * cannot all be found, or nothing of these, so that it is a candidate for a static method;
 * or else that no production source of its library declares its class, such as a class that
 * a tool generated at build time, so that its bytecode tells nothing about a decision of a
 * developer.
 */
public enum Selflessness {
    BOUND,
    OVERRIDING,
    OVERRIDDEN,
    HOOK,
    INNER,
    UNRESOLVED,
    SELFLESS,
    UNSOURCED
}
