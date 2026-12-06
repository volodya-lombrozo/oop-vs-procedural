package filter.program;

import java.util.Arrays;
import java.util.List;

/**
 * A program whose code, description, and libraries are given to it, standing in for one
 * that was profiled.
 */
public final class FakeProgram implements Program {

    private final String code;

    private final String description;

    private final String[] libraries;

    public FakeProgram(final String code, final String description, final String... libraries) {
        this.code = code;
        this.description = description;
        this.libraries = libraries.clone();
    }

    @Override
    public String code() {
        return this.code;
    }

    @Override
    public String description() {
        return this.description;
    }

    @Override
    public List<String> libraries() {
        return Arrays.asList(this.libraries.clone());
    }
}
