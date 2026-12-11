package filter.maven;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.Iterator;

/**
 * The JARs of several artifacts that one group releases at one version,
 * such as the modules of a library, taken from a Maven repository,
 * which also knows the JARs that these artifacts depend on.
 */
public final class MavenJars implements Modules {

    private final Maven maven;

    private final String group;

    private final String version;

    private final String[] artifacts;

    public MavenJars(final String group, final String version, final String... artifacts) {
        this(new Maven(), group, version, artifacts);
    }

    public MavenJars(final Maven maven, final String group, final String version, final String... artifacts) {
        this.maven = maven;
        this.group = group;
        this.version = version;
        this.artifacts = artifacts.clone();
    }

    @Override
    public Iterator<Path> iterator() {
        return Arrays.stream(this.artifacts)
            .map(artifact -> this.maven.jar(this.group, artifact, this.version))
            .iterator();
    }

    @Override
    public Iterable<Path> dependencies() {
        return () -> this.maven.dependencies(this.group, this.version, this.artifacts).iterator();
    }
}
