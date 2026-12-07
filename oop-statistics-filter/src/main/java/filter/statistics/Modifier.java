package filter.statistics;

/**
 * One property of an executed method that tells its kind: its access level, whether it is
 * static, whether it is a constructor or a method that the compiler generated, or that no
 * compiled method or more than one with different kinds matches its text in the profile.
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

    AMBIGUOUS,

    NOT_FOUND,
}
