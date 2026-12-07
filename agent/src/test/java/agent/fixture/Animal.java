package agent.fixture;

/**
 * An animal whose sound no subclass overrides, so that a call site that sees many receiver
 * classes still reaches one method.
 */
public abstract class Animal {

    public String sound() {
        return "noise";
    }
}
