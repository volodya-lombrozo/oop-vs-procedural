package filter.claim;

/**
 * Calls of one profile that the study leaves out for one reason, named by its kind, and
 * recognized by the packages and the classes that their methods belong to, named in full.
 * A package that only starts with one of these names stays in the profile, since the names
 * mean here the same classes that they mean to a library that the study analyzes.
 * A proxy that the JDK generates in one of these packages stays out as well, since the
 * study leaves all proxies out for a reason of their own.
 */
public final class Excluded implements Claim {

    private final String kind;

    private final String profile;

    private final Names names;

    public Excluded(final String kind, final String profile, final String... names) {
        this(kind, profile, new Names(names));
    }

    public Excluded(final String kind, final String profile, final Names names) {
        this.kind = kind;
        this.profile = profile;
        this.names = names;
    }

    @Override
    public String kind() {
        return this.kind;
    }

    @Override
    public String profile() {
        return this.profile;
    }

    @Override
    public boolean covers(final String method) {
        return this.names.covers(method);
    }
}
