package filter.maven;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Collections;
import java.util.List;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import org.apache.maven.repository.internal.MavenRepositorySystemUtils;
import org.eclipse.aether.ConfigurationProperties;
import org.eclipse.aether.DefaultRepositorySystemSession;
import org.eclipse.aether.RepositorySystem;
import org.eclipse.aether.artifact.DefaultArtifact;
import org.eclipse.aether.collection.CollectRequest;
import org.eclipse.aether.repository.LocalRepository;
import org.eclipse.aether.repository.RemoteRepository;
import org.eclipse.aether.resolution.ArtifactDescriptorException;
import org.eclipse.aether.resolution.ArtifactDescriptorRequest;
import org.eclipse.aether.resolution.ArtifactDescriptorResult;
import org.eclipse.aether.resolution.ArtifactResult;
import org.eclipse.aether.resolution.DependencyRequest;
import org.eclipse.aether.resolution.DependencyResolutionException;
import org.eclipse.aether.supplier.RepositorySystemSupplier;
import org.eclipse.aether.util.repository.SimpleArtifactDescriptorPolicy;

/**
 * A remote Maven repository mirrored in a local directory,
 * from which every JAR is downloaded only once.
 * It also resolves what artifacts need in order to compile: the dependencies that their
 * POMs declare, the optional and the provided ones included, with everything that these
 * depend on.
 */
public final class Maven {

    private final URI remote;

    private final Path local;

    public Maven() {
        this(
            URI.create("https://repo1.maven.org/maven2/"),
            Paths.get(System.getProperty("user.home"), ".cache", "oop-filter-cache", "maven")
        );
    }

    public Maven(final URI remote, final Path local) {
        this.remote = remote;
        this.local = local;
    }

    public Path jar(final String group, final String artifact, final String version) {
        final String relative = String.format(
            "%s/%s/%s/%s-%s.jar", group.replace('.', '/'), artifact, version, artifact, version
        );
        final Path path = this.local.resolve(relative);
        if (!Files.exists(path)) {
            try {
                Files.createDirectories(path.getParent());
                final HttpURLConnection connection = (HttpURLConnection) new URL(
                    this.remote.resolve(new URI(null, null, relative, null)).toASCIIString()
                ).openConnection();
                connection.setConnectTimeout(30_000);
                connection.setReadTimeout(120_000);
                if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) {
                    throw new IllegalStateException(
                        String.format(
                            "Maven repository %s answered %d for %s",
                            this.remote, connection.getResponseCode(), relative
                        )
                    );
                }
                final Path part = Files.createTempFile(path.getParent(), artifact, ".part");
                try (InputStream input = connection.getInputStream()) {
                    Files.copy(input, part, StandardCopyOption.REPLACE_EXISTING);
                }
                Files.move(part, path, StandardCopyOption.ATOMIC_MOVE);
            } catch (final IOException | URISyntaxException ex) {
                throw new IllegalStateException(
                    String.format("Cannot download %s from Maven repository %s", relative, this.remote), ex
                );
            }
        }
        return path;
    }

    public List<Path> dependencies(final String group, final String version, final String... artifacts) {
        final RepositorySystem system = new RepositorySystemSupplier().get();
        final DefaultRepositorySystemSession session = MavenRepositorySystemUtils.newSession();
        session.setSystemProperties(System.getProperties());
        session.setConfigProperty(ConfigurationProperties.CONNECT_TIMEOUT, 30_000);
        session.setConfigProperty(ConfigurationProperties.REQUEST_TIMEOUT, 120_000);
        session.setLocalRepositoryManager(
            system.newLocalRepositoryManager(session, new LocalRepository(this.local.toFile()))
        );
        final List<RemoteRepository> remotes = Collections.singletonList(
            new RemoteRepository.Builder("central", "default", this.remote.toString()).build()
        );
        final CollectRequest request = new CollectRequest().setRepositories(remotes);
        for (final String artifact : artifacts) {
            try {
                final ArtifactDescriptorResult descriptor = system.readArtifactDescriptor(
                    new DefaultRepositorySystemSession(session)
                        .setArtifactDescriptorPolicy(new SimpleArtifactDescriptorPolicy(false, false)),
                    new ArtifactDescriptorRequest(new DefaultArtifact(group, artifact, "jar", version), remotes, null)
                );
                descriptor.getDependencies().stream()
                    .filter(dependency -> !"test".equals(dependency.getScope()))
                    .filter(dependency -> !"system".equals(dependency.getScope()))
                    .forEach(request::addDependency);
                descriptor.getManagedDependencies().forEach(request::addManagedDependency);
            } catch (final ArtifactDescriptorException ex) {
                throw new IllegalStateException(
                    String.format(
                        "Cannot read the POM of %s:%s:%s in Maven repository %s",
                        group, artifact, version, this.remote
                    ),
                    ex
                );
            }
        }
        List<ArtifactResult> results;
        try {
            results = system.resolveDependencies(session, new DependencyRequest(request, null))
                .getArtifactResults();
        } catch (final DependencyResolutionException ex) {
            Logger.getLogger("MAVEN").warning(
                () -> String.format(
                    "Cannot resolve some dependencies of %s:%s:%s in Maven repository %s: %s",
                    group, String.join(",", artifacts), version, this.remote, ex.getMessage()
                )
            );
            results = ex.getResult().getArtifactResults();
        }
        return results.stream()
            .filter(ArtifactResult::isResolved)
            .map(result -> result.getArtifact().getFile().toPath())
            .filter(path -> path.toString().endsWith(".jar"))
            .sorted()
            .collect(Collectors.toList());
    }
}
