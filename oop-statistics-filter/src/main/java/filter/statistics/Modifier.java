package filter.statistics;

/**
 * One property of an executed method that tells its kind: its access level, whether it is
 * static, whether it is a constructor or a method that the compiler generated, or that no
 * compiled method matches its text in the profile, and then whether its class is one that
 * a program generated while it ran, or whether a JAR compiles it in a class that no production
 * source of its library declares.
 */
public enum Modifier {

    PRIVATE,

    PACKAGE_PRIVATE,

    PROTECTED,

    PUBLIC,

    INSTANCE,

    STATIC,

    CONSTRUCTOR,

    SYNTHETIC,

    NOT_FOUND,

    GENERATED,

    UNSOURCED,
}
