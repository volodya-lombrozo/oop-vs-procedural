package filter.claim;

/**
 * Calls of one profile that the study leaves out because they enter the proxies that the
 * JDK generates while the program runs, recognized by the names of their classes.
 * A proxy belongs to no library, wherever the JDK puts it: into a package that it numbers,
 * such as jdk.proxy2, or into the package of an interface that is not public, which may be
 * a package of a library.
 */
public final class Proxies implements Claim {

    private final String profile;

    public Proxies(final String profile) {
        this.profile = profile;
    }

    @Override
    public String kind() {
        return "proxy";
    }

    @Override
    public String profile() {
        return this.profile;
    }

    @Override
    public boolean covers(final String method) {
        return new Origin(method).proxy();
    }
}
