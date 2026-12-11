package filter.selection;

import java.net.URI;

/**
 * REST API of GitHub at its address, which gives the page at a path as it stands right
 * now, asked with a bearer token when one is given.
 */
public final class GitHub {

    private final URI base;

    private final String token;

    public GitHub(final URI base, final String token) {
        this.base = base;
        this.token = token;
    }

    public Page page(final String path) {
        return new Page(URI.create(String.format("%s%s", this.base, path)), this.token);
    }
}
