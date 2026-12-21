package agent;

/**
 * The bridge between the probes in the bytecode of a program and the sites and methods that
 * count them: the probes can call only static methods, so this class holds the one registry
 * of sites and the one registry of methods that the agent fills.
 * It lives on the boot class path, so that every class loader of the program reaches the
 * same registry.
 */
public final class Tally {

    private static final Sites SITES = new Sites();

    private static final Entries ENTRIES = new Entries();

    private Tally() {
    }

    public static void receiver(final Object receiver, final int site) {
        if (receiver != null) {
            Tally.SITES.site(site).count(receiver.getClass(), System.identityHashCode(receiver));
        }
    }

    public static void call(final int site) {
        Tally.SITES.site(site).count();
    }

    public static void entry(final int method) {
        Tally.ENTRIES.entry(method).count();
    }

    static Sites sites() {
        return Tally.SITES;
    }

    static Entries entries() {
        return Tally.ENTRIES;
    }
}
