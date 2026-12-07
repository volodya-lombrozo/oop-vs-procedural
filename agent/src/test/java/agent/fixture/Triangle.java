package agent.fixture;

/**
 * A right isosceles triangle, one of the three receiver classes of a shape.
 */
public final class Triangle implements Shape {

    @Override
    public long area(final long side) {
        return side * side / 2;
    }
}
