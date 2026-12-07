package filter.workload;

/**
 * A workload whose facts are given to it, standing in for a plan and a profile.
 */
public final class FakeWorkload implements Workload {

    private final String program;

    private final String request;

    private final int[] numbers;

    public FakeWorkload(final String program, final String request, final int... numbers) {
        this.program = program;
        this.request = request;
        this.numbers = numbers.clone();
    }

    @Override
    public String program() {
        return this.program;
    }

    @Override
    public String request() {
        return this.request;
    }

    @Override
    public int threads() {
        return this.numbers[0];
    }

    @Override
    public int pause() {
        return this.numbers[1];
    }

    @Override
    public long methods() {
        return this.numbers[2];
    }

    @Override
    public long served() {
        return this.numbers[3];
    }
}
