package filter.claim;

/**
 * Calls of one profile that the study leaves out because they enter the proxies that the
 * JDK generates while the program runs, recognized by the packages of these proxies.
 * The JDK numbers such a package right after the letters "jdk.proxy", as in jdk.proxy1 or
 * jdk.proxy2, so no name of a package stands for all of them, and this is the one part of
 * a profile that the study recognizes by the first letters of a name, not by a name in full.
 * A proxy that the JDK puts into any other package stays out of this part.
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
        return method.startsWith("jdk.proxy");
    }
}
