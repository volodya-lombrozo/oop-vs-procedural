package agent;

import java.lang.instrument.Instrumentation;
import java.nio.file.Paths;

/**
 * The entry of the Java agent, which the JVM calls before the main method of a program.
 * Its argument holds a mode and the prefix of the files that the agent watches and writes,
 * separated by a comma: the mode "sites" probes every call site and every allocation in
 * the classes that the JVM loads outside the JDK, while the mode "bytes" leaves the
 * program as it is and measures only the bytes that it allocates.
 */
public final class Premain {

    private Premain() {
    }

    public static void premain(final String args, final Instrumentation instrumentation) {
        final String[] parts = args.split(",", 2);
        if (parts.length != 2) {
            throw new IllegalArgumentException(
                String.format("The agent expects 'mode,prefix' as its argument, but got '%s'", args)
            );
        }
        if ("sites".equals(parts[0])) {
            instrumentation.addTransformer(new Transformation(Tally.sites()));
        } else if (!"bytes".equals(parts[0])) {
            throw new IllegalArgumentException(
                String.format("The agent knows the modes 'sites' and 'bytes', but got '%s'", parts[0])
            );
        }
        final Thread thread = new Thread(new Watch(Paths.get(parts[1]), Tally.sites()), "agent-watch");
        thread.setDaemon(true);
        thread.start();
    }
}
