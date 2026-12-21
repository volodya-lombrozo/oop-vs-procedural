package agent;

import agent.fixture.Herd;
import agent.fixture.Litter;
import agent.fixture.Mega;
import agent.fixture.Mono;
import agent.fixture.Nulls;
import agent.fixture.Statics;
import agent.fixture.Wide;
import java.util.concurrent.ThreadLocalRandom;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

final class ProbedClassTest {

    @Test
    void countsOneReceiverAtMonomorphicSite() {
        final long count = ThreadLocalRandom.current().nextLong(5, 50);
        final Probed probed = new Probed(Mono.class);
        probed.applyAsLong(count);
        MatcherAssert.assertThat(
            "does not count the calls of the only receiver class of a call site",
            Tally.sites().snapshot().rows(),
            Matchers.hasItem(
                Matchers.allOf(
                    Matchers.containsString(
                        String.format(
                            ",interface,%s,applyAsLong(J)J,agent.fixture.Shape,area,(J)J,agent.fixture.Square,",
                            probed.caller()
                        )
                    ),
                    Matchers.endsWith(String.format(",%d", count))
                )
            )
        );
    }

    @Test
    void countsEveryReceiverAtMegamorphicSite() {
        final long count = ThreadLocalRandom.current().nextLong(3, 30) * 3;
        final Probed probed = new Probed(Mega.class);
        probed.applyAsLong(count);
        MatcherAssert.assertThat(
            "does not count the calls of the third receiver class of a call site",
            Tally.sites().snapshot().rows(),
            Matchers.hasItem(
                Matchers.allOf(
                    Matchers.containsString(
                        String.format(",interface,%s,", probed.caller())
                    ),
                    Matchers.containsString(",agent.fixture.Triangle,agent.fixture.Triangle,"),
                    Matchers.endsWith(String.format(",%d", count / 3))
                )
            )
        );
    }

    @Test
    void resolvesInheritedTargetOfEveryReceiver() {
        final Probed probed = new Probed(Herd.class);
        probed.applyAsLong(ThreadLocalRandom.current().nextLong(3, 30));
        MatcherAssert.assertThat(
            "does not resolve the inherited method that a receiver class runs",
            Tally.sites().snapshot().rows(),
            Matchers.hasItem(
                Matchers.containsString(
                    String.format(
                        ",virtual,%s,applyAsLong(J)J,agent.fixture.Animal,sound,()Ljava/lang/String;,agent.fixture.Cow,agent.fixture.Animal,",
                        probed.caller()
                    )
                )
            )
        );
    }

    @Test
    void countsReusedReceiverAsOneInstance() {
        final long count = ThreadLocalRandom.current().nextLong(5, 50);
        final Probed probed = new Probed(Mono.class);
        probed.applyAsLong(count);
        MatcherAssert.assertThat(
            "does not count the calls on one reused receiver as one instance and its reuses",
            Tally.sites().snapshot().rows(),
            Matchers.hasItem(
                Matchers.endsWith(
                    String.format(
                        ",interface,%s,applyAsLong(J)J,agent.fixture.Shape,area,(J)J,agent.fixture.Square,agent.fixture.Square,1,%d,%d",
                        probed.caller(), count - 1, count
                    )
                )
            )
        );
    }

    @Test
    void countsFreshReceiverOfEveryCall() {
        final long count = ThreadLocalRandom.current().nextLong(5, 50);
        final Probed probed = new Probed(Litter.class);
        probed.applyAsLong(count);
        MatcherAssert.assertThat(
            "does not count the fresh receiver of every call as an instance of its own",
            Tally.sites().snapshot().rows(),
            Matchers.hasItem(
                Matchers.endsWith(
                    String.format(
                        ",virtual,%s,applyAsLong(J)J,agent.fixture.Square,area,(J)J,agent.fixture.Square,agent.fixture.Square,%d,0,%d",
                        probed.caller(), count, count
                    )
                )
            )
        );
    }

    @Test
    void countsStaticCalls() {
        final long count = ThreadLocalRandom.current().nextLong(5, 50);
        final Probed probed = new Probed(Statics.class);
        probed.applyAsLong(count);
        MatcherAssert.assertThat(
            "does not count the calls of a static method",
            Tally.sites().snapshot().rows(),
            Matchers.hasItem(
                Matchers.endsWith(
                    String.format(",static,%s,applyAsLong(J)J,java.lang.Long,sum,(JJ)J,,,,,%d", probed.caller(), count)
                )
            )
        );
    }

    @Test
    void countsAllocations() {
        final long count = ThreadLocalRandom.current().nextLong(5, 50);
        final Probed probed = new Probed(Litter.class);
        probed.applyAsLong(count);
        MatcherAssert.assertThat(
            "does not count the objects that a site allocates",
            Tally.sites().snapshot().rows(),
            Matchers.hasItem(
                Matchers.endsWith(
                    String.format(",new,%s,applyAsLong(J)J,agent.fixture.Square,,,,,,,%d", probed.caller(), count)
                )
            )
        );
    }

    @Test
    void keepsArgumentsOfProbedCalls() {
        final long count = ThreadLocalRandom.current().nextLong(5, 50);
        MatcherAssert.assertThat(
            "does not pass the same arguments to a probed call",
            new Probed(Wide.class).applyAsLong(count),
            Matchers.equalTo(new Wide().applyAsLong(count))
        );
    }

    @Test
    void survivesMissingReceivers() {
        final long count = ThreadLocalRandom.current().nextLong(5, 50);
        MatcherAssert.assertThat(
            "does not let a call on a missing receiver fail as it would without probes",
            new Probed(Nulls.class).applyAsLong(count),
            Matchers.equalTo(count)
        );
    }
}
