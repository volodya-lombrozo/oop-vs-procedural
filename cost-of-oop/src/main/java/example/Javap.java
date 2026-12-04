package example;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.spi.ToolProvider;

/**
 * The output of javap, the disassembler of the JDK, for compiled classes found on a classpath.
 */
public final class Javap {

    private final String classpath;

    private final List<String> classes;

    public Javap(final String classpath, final String... classes) {
        this.classpath = classpath;
        this.classes = Arrays.asList(classes);
    }

    public String text() {
        final List<String> args = new ArrayList<>(Arrays.asList("-c", "-p", "-cp", this.classpath));
        args.addAll(this.classes);
        final StringWriter out = new StringWriter();
        final StringWriter err = new StringWriter();
        final int code = ToolProvider.findFirst("javap")
            .orElseThrow(() -> new IllegalStateException("There is no javap in this JDK"))
            .run(new PrintWriter(out), new PrintWriter(err), args.toArray(new String[0]));
        if (code != 0) {
            throw new IllegalStateException(
                String.format("The javap of %s failed with code %d: %s", this.classes, code, err)
            );
        }
        return out.toString();
    }
}
