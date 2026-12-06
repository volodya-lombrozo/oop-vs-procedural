package filter.program;

import java.util.List;

/**
 * One profiled program as the paper summarizes it: its code, where it came from, and the
 * titles of the libraries whose calls we analyzed in its profile.
 */
public interface Program {

    String code();

    String description();

    List<String> libraries();
}
