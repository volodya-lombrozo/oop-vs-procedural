package filter.workload;

import java.util.Arrays;

/**
 * The workload of one program, read from its JMeter plan and its profile, where the
 * requests it served are the calls of the methods that handle one request each.
 */
public final class ProfiledWorkload implements Workload {

    private final String program;

    private final Plan plan;

    private final Profile profile;

    private final String[] handlers;

    public ProfiledWorkload(
        final String program,
        final Plan plan,
        final Profile profile,
        final String... handlers
    ) {
        this.program = program;
        this.plan = plan;
        this.profile = profile;
        this.handlers = handlers.clone();
    }

    @Override
    public String program() {
        return this.program;
    }

    @Override
    public String request() {
        return this.plan.request();
    }

    @Override
    public int threads() {
        return this.plan.threads();
    }

    @Override
    public int pause() {
        return this.plan.pause();
    }

    @Override
    public long methods() {
        return this.profile.methods();
    }

    @Override
    public long served() {
        return Arrays.stream(this.handlers).mapToLong(this.profile::calls).sum();
    }
}
