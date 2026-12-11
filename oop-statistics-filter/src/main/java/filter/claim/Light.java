package filter.claim;

/**
 * Calls of a library that the study leaves out because its program entered too few of its
 * methods, although the library makes enough calls to claim a part of the profile.
 */
public final class Light implements Claim {

    private final Claim library;

    public Light(final Claim library) {
        this.library = library;
    }

    @Override
    public String kind() {
        return "light";
    }

    @Override
    public String profile() {
        return this.library.profile();
    }

    @Override
    public boolean covers(final String method) {
        return this.library.covers(method);
    }
}
