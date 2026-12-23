package filter.tex;

import java.util.Locale;

/**
 * A number that the paper prints with a fixed count of digits after the point, rounded as
 * the format of Java rounds it, except that a value which rounds to zero from below prints
 * as a plain zero, since a signed zero reads like a typo and suggests a negative effect that
 * the data do not show.
 */
public final class Decimal implements Tex {

    private final double value;

    private final int digits;

    public Decimal(final double value, final int digits) {
        this.value = value;
        this.digits = digits;
    }

    @Override
    public String text() {
        final String text = String.format(Locale.ROOT, String.format("%%.%df", this.digits), this.value);
        return text.matches("-0\\.?0*") ? text.substring(1) : text;
    }
}
