package filter.workload;

/**
 * The load that one profiled program received: the requests its JMeter plan repeated,
 * and what its profile recorded while it served them.
 */
public interface Workload {

    String program();

    String request();

    int threads();

    int pause();

    long methods();

    long served();
}
