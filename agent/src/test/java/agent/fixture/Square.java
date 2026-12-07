package agent.fixture;

/**
 * A square, one of the three receiver classes of a shape.
 */
public final class Square implements Shape {

    @Override
    public long area(final long side) {
        return side * side;
    }
}
