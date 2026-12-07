package agent.fixture;

/**
 * A circle with a rough area, one of the three receiver classes of a shape.
 */
public final class Circle implements Shape {

    @Override
    public long area(final long side) {
        return 3 * side * side;
    }
}
