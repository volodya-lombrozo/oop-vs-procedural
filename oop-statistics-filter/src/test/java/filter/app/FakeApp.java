package filter.app;

import filter.Application;
import java.nio.file.Path;

/**
 * An application whose sources lie in the given directory, standing in for one that we
 * would download, with no repository and no version to tell.
 */
public final class FakeApp implements Application {

    private final Path sources;

    public FakeApp(final Path sources) {
        this.sources = sources;
    }

    @Override
    public Path path() {
        return this.sources;
    }

    @Override
    public String githubUrl() {
        throw new UnsupportedOperationException("A fake application has no repository");
    }

    @Override
    public String version() {
        throw new UnsupportedOperationException("A fake application has no version");
    }
}
