package agent.fixture;

/**
 * A thing with a title that its interface gives by default.
 */
public interface Named {

    default String title() {
        return "untitled";
    }
}
