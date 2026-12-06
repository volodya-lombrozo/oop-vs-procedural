package filter;

import filter.app.AppGitHub;
import filter.app.CachedApp;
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
                new CachedApp(
                    new AppGitHub(
                        "https://github.com/dropwizard/dropwizard.git",
                        "v4.0.1"
                    )
                ),
                "io.dropwizard"
            )
        ).iterator();
    }
}
