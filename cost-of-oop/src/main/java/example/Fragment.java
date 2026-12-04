package example;

import java.util.Locale;
import java.util.Map;
import java.util.Properties;

/**
 * One fragment of LaTeX that the paper inputs from the timings of the motivating example:
 * how many times the objects run slower than the procedures, or a setting of the measurement.
 */
public final class Fragment {

    private final Properties timings;

    private final String name;

    public Fragment(final Properties timings, final String name) {
        this.timings = timings;
        this.name = name;
    }

    public String text() {
        final Map<String, String> ratios = Map.of("ratio", "", "ratio-noescape", "-noescape");
        final String value;
        if (ratios.containsKey(this.name)) {
            value = String.format(
                Locale.ROOT,
                "%.1f",
                this.score(String.format("object-oriented%s", ratios.get(this.name)))
                    / this.score(String.format("procedural%s", ratios.get(this.name)))
            );
        } else {
            value = this.value(this.name).replaceAll("([_#&$%])", "\\\\$1");
        }
        return String.format("%s%%%n", value);
    }

    private double score(final String key) {
        return Double.parseDouble(this.value(key));
    }

    private String value(final String key) {
        final String value = this.timings.getProperty(key);
        if (value == null) {
            throw new IllegalArgumentException(
                String.format("There is no '%s' in the timings of the motivating example", key)
            );
        }
        return value;
    }
}
