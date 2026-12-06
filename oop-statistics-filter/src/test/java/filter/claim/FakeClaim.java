package filter.claim;

/**
 * Claim over the methods of one package of one profile, of any kind, for tests.
 */
public final class FakeClaim implements Claim {

    private final String kind;

    private final String profile;

    private final String prefix;

    public FakeClaim(final String kind, final String profile, final String prefix) {
        this.kind = kind;
        this.profile = profile;
        this.prefix = prefix;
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
        return method.startsWith(this.prefix);
    }
}
