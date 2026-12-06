package filter.workload;

/**
 * The workload of one program, read from its JMeter plan and its profile, where the
 * requests it served are the calls of the method that handles one request.
 */
public final class ProfiledWorkload implements Workload {

    private final String program;

    private final Plan plan;

    private final Profile profile;

    private final String handler;

    public ProfiledWorkload(
        final String program,
        final Plan plan,
        final Profile profile,
        final String handler
    ) {
        this.program = program;
        this.plan = plan;
        this.profile = profile;
        this.handler = handler;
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
    public int methods() {
        return this.profile.methods();
    }

    @Override
    public long served() {
        return this.profile.calls(this.handler);
    }
}
