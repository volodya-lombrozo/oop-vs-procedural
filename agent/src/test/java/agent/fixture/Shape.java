package agent.fixture;

/**
 * A figure with an area, implemented by three classes, so that one call site may see one,
 * two, or three receiver classes.
 */
public interface Shape {

    long area(long side);
}
