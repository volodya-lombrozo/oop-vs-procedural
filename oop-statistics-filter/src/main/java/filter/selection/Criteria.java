package filter.selection;

import java.time.LocalDate;
import org.apache.commons.csv.CSVRecord;

/**
 * Criteria that the paper states for the frameworks: more stars, more forks, and more lines
 * of code than the given minimums, a repository older than the given years on the day of the
 * first profile that we recorded, and an entry in the pinned curated list.
 */
public final class Criteria {

    private final long stars;

    private final long forks;

    private final long lines;

    private final int years;

    public Criteria(final long stars, final long forks, final long lines, final int years) {
        this.stars = stars;
        this.forks = forks;
        this.lines = lines;
        this.years = years;
    }

    public boolean fails(final String criterion, final CSVRecord record) {
        final boolean result;
        if ("stars".equals(criterion)) {
            result = Long.parseLong(record.get("Stars")) <= this.stars;
        } else if ("forks".equals(criterion)) {
            result = Long.parseLong(record.get("Forks")) <= this.forks;
        } else if ("lines".equals(criterion)) {
            result = Long.parseLong(record.get("Lines")) <= this.lines;
        } else if ("age".equals(criterion)) {
            result = !LocalDate.parse(record.get("Created"))
                .isBefore(LocalDate.parse(record.get("Profiled")).minusYears(this.years));
        } else if ("listed".equals(criterion)) {
            result = !Boolean.parseBoolean(record.get("Listed"));
        } else {
            throw new IllegalArgumentException(String.format("There is no criterion '%s'", criterion));
        }
        return result;
    }
}
