package filter.claim;

import java.util.Arrays;

/**
 * Calls of one profile that the study leaves out for one reason, named by its kind, and
 * recognized by the packages that their methods belong to.
 */
public final class Excluded implements Claim {

    private final String kind;

    private final String profile;

    private final String[] prefixes;

    public Excluded(final String kind, final String profile, final String... prefixes) {
        this.kind = kind;
        this.profile = profile;
        this.prefixes = prefixes.clone();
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
        return Arrays.stream(this.prefixes).anyMatch(method::startsWith);
    }
}
