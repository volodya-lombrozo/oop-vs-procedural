package filter;

import filter.app.AppGitHub;
import filter.app.CachedApp;
import filter.maven.MavenJars;
import java.util.Collections;
import java.util.Iterator;

/**
 * Libraries that a profile observed above the threshold of calls but the study leaves
 * out, measured all the same so that the paper can report why: the library of Dropwizard,
 * whose called methods the parser mostly cannot find in its sources.
 */
final class Dropped implements Iterable<Framework> {

    @Override
    public Iterator<Framework> iterator() {
        return Collections.singletonList(
            new Framework(
                "Dropwizard 4.0.1",
                "dropwizard/method-list-cpu.csv",
                new Release(
                    new CachedApp(
                        new AppGitHub(
                            "https://github.com/dropwizard/dropwizard.git",
                            "v4.0.1"
                        )
                    ),
                    new MavenJars(
                        "io.dropwizard",
                        "4.0.1",
                        "dropwizard-configuration",
                        "dropwizard-core",
                        "dropwizard-health",
                        "dropwizard-jackson",
                        "dropwizard-jersey",
                        "dropwizard-jetty",
                        "dropwizard-lifecycle",
                        "dropwizard-logging",
                        "dropwizard-metrics",
                        "dropwizard-request-logging",
                        "dropwizard-servlets",
                        "dropwizard-util",
                        "dropwizard-validation"
                    )
                ),
                "io.dropwizard"
            )
        ).iterator();
    }
}
