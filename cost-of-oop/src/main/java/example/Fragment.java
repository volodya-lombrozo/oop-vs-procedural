package example;

import java.util.Locale;
import java.util.Properties;

/**
 * One fragment of LaTeX that the paper inputs from the allocations of the motivating example:
 * how many bytes one iteration of a loop allocates, or a setting of the measurement.
 */
public final class Fragment {

    private static final String BYTES = "bytes-";

    private final Properties allocations;

    private final String name;

    public Fragment(final Properties allocations, final String name) {
        this.allocations = allocations;
        this.name = name;
    }

    public String text() {
        final String value;
        if (this.name.startsWith(Fragment.BYTES)) {
            value = String.format(
                Locale.ROOT,
                "%.1f",
                Double.parseDouble(this.value(this.name.substring(Fragment.BYTES.length())))
            );
        } else {
            value = this.value(this.name).replaceAll("([_#&$%])", "\\\\$1");
        }
        return String.format("%s%%%n", value);
    }

    private String value(final String key) {
        final String value = this.allocations.getProperty(key);
        if (value == null) {
            throw new IllegalArgumentException(
                String.format("There is no '%s' in the allocations of the motivating example", key)
            );
        }
        return value;
    }
}
