package agent;

/**
 * The bridge between the probes in the bytecode of a program and the sites that count
 * them: the probes can call only static methods, so this class holds the one registry of
 * sites that the agent fills.
 * It lives on the boot class path, so that every class loader of the program reaches the
 * same registry.
 */
public final class Tally {

    private static final Sites SITES = new Sites();

    private Tally() {
    }

    public static void receiver(final Object receiver, final int site) {
        if (receiver != null) {
            Tally.SITES.site(site).count(receiver.getClass());
        }
    }

    public static void call(final int site) {
        Tally.SITES.site(site).count();
    }

    static Sites sites() {
        return Tally.SITES;
    }
}
