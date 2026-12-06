package filter.claim;

/**
 * A part of one profile that the study accounts for: the calls of a library that it
 * analyzes, or the calls that it leaves out for one stated reason, so that no call above
 * the threshold escapes without a word.
 */
public interface Claim {

    String kind();

    String profile();

    boolean covers(String method);
}
