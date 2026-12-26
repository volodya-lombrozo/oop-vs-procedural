package filter.statistics;

import filter.Statistics;
import filter.csv.CSVCell;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

public class StatisticsWithModifiers implements Statistics {

    private final Collection<MethodStatistics> rows;

    StatisticsWithModifiers() {
        this(new ArrayList<>());
    }

    private StatisticsWithModifiers(final Collection<MethodStatistics> rows) {
        this.rows = rows;
    }

    @Override
    public List<CSVCell> cells() {
        return Arrays.asList(
            new CSVCell("Total", this.total()),
            new CSVCell("Distinct Methods", this.rows.size()),
            new CSVCell("Instance Private Methods", this.instancePrivate()),
            new CSVCell("Instance Package-Private Methods", this.instancePackagePrivate()),
            new CSVCell("Instance Protected", this.instanceProtected()),
            new CSVCell("Instance Public Methods", this.instancePublic()),
            new CSVCell("Static Private Methods", this.staticPrivate()),
            new CSVCell("Static Package-Private Methods", this.staticPackagePrivate()),
            new CSVCell("Static Protected", this.staticProtected()),
            new CSVCell("Static Public Methods", this.staticPublic()),
            new CSVCell("Constructors", this.constructors()),
            new CSVCell("Synthetic Methods", this.synthetic()),
            new CSVCell("Not Found Methods", this.notFound()),
            new CSVCell("Stray Methods", this.stray()),
            new CSVCell("Unsourced Methods", this.unsourced()),
            new CSVCell("Instance Private Methods, %", this.instancePrivatePercent()),
            new CSVCell("Instance Package-Private Methods, %",
                this.instancePackagePrivatePercent()
            ),
            new CSVCell("Instance Protected Methods, %", this.instanceProtectedPercent()),
            new CSVCell("Instance Public Methods, %", this.instancePublicPercent()),
            new CSVCell("Static Private Methods, %", this.staticPrivatePercent()),
            new CSVCell("Static Package-Private Methods, %", this.staticPackagePrivatePercent()),
            new CSVCell("Static Protected, %", this.staticProtectedPercent()),
            new CSVCell("Static Public Methods, %", this.staticPublicPercent()),
            new CSVCell("Constructors, %", this.constructorsPercent()),
            new CSVCell("Synthetic Methods, %", this.percent(this.synthetic())),
            new CSVCell("Not Found Methods, %", this.notFoundPercent())
        );
    }

    StatisticsWithModifiers add(final MethodStatistics statistics) {
        this.rows.add(statistics);
        return this;
    }

    private long total() {
        return this.rows.stream().mapToLong(MethodStatistics::count).sum();
    }

    private long notFound() {
        return this.rows.stream()
            .filter(MethodStatistics::isNotFound)
            .mapToLong(MethodStatistics::count).sum();
    }

    private long stray() {
        return this.rows.stream()
            .filter(MethodStatistics::isStray)
            .mapToLong(MethodStatistics::count).sum();
    }

    private long unsourced() {
        return this.rows.stream()
            .filter(MethodStatistics::isUnsourced)
            .mapToLong(MethodStatistics::count).sum();
    }

    private long instancePrivate() {
        return this.rows.stream()
            .filter(MethodStatistics::isInstancePrivate)
            .mapToLong(MethodStatistics::count).sum();
    }

    private long instancePackagePrivate() {
        return this.rows.stream()
            .filter(MethodStatistics::isInstancePackagePrivate)
            .mapToLong(MethodStatistics::count)
            .sum();
    }

    private String instanceProtectedPercent() {
        return StatisticsWithModifiers.percent(this.instanceProtected() / (double) this.total());
    }

    private long instanceProtected() {
        return this.rows.stream()
            .filter(MethodStatistics::isInstanceProtected)
            .mapToLong(MethodStatistics::count)
            .sum();
    }

    private long instancePublic() {
        return this.rows.stream()
            .filter(MethodStatistics::isInstancePublic)
            .mapToLong(MethodStatistics::count)
            .sum();
    }

    private long staticPrivate() {
        return this.rows.stream()
            .filter(MethodStatistics::isStaticPrivate)
            .mapToLong(MethodStatistics::count)
            .sum();
    }

    private long staticPackagePrivate() {
        return this.rows.stream()
            .filter(MethodStatistics::isStaticPackagePrivate)
            .mapToLong(MethodStatistics::count)
            .sum();
    }

    private long staticProtected() {
        return this.rows.stream()
            .filter(MethodStatistics::isStaticProtected)
            .mapToLong(MethodStatistics::count)
            .sum();
    }

    private long staticPublic() {
        return this.rows.stream()
            .filter(MethodStatistics::isStaticPublic)
            .mapToLong(MethodStatistics::count)
            .sum();
    }

    private long synthetic() {
        return this.rows.stream()
            .filter(MethodStatistics::isSynthetic)
            .mapToLong(MethodStatistics::count)
            .sum();
    }

    private String percent(final long count) {
        return StatisticsWithModifiers.percent(count / (double) this.total());
    }

    private long constructors() {
        return this.rows.stream()
            .filter(MethodStatistics::isConstructor)
            .mapToLong(MethodStatistics::count)
            .sum();
    }

    private String constructorsPercent() {
        return StatisticsWithModifiers.percent(this.constructors() / (double) this.total());
    }

    private String notFoundPercent() {
        return StatisticsWithModifiers.percent(this.notFound() / (double) this.total());
    }

    private String staticPublicPercent() {
        return StatisticsWithModifiers.percent(this.staticPublic() / (double) this.total());
    }

    private String staticPackagePrivatePercent() {
        return StatisticsWithModifiers.percent(this.staticPackagePrivate() / (double) this.total());
    }

    private String staticPrivatePercent() {
        return StatisticsWithModifiers.percent(this.staticPrivate() / (double) this.total());
    }

    private String staticProtectedPercent() {
        return StatisticsWithModifiers.percent(this.staticProtected() / (double) this.total());
    }

    private String instancePublicPercent() {
        return StatisticsWithModifiers.percent(this.instancePublic() / (double) this.total());
    }

    private String instancePackagePrivatePercent() {
        return StatisticsWithModifiers.percent(
            this.instancePackagePrivate() / (double) this.total());
    }

    private String instancePrivatePercent() {
        return StatisticsWithModifiers.percent(this.instancePrivate() / (double) this.total());
    }

    private static String percent(final double value) {
        return String.format(Locale.ROOT, "%.4f", 100 * value);
    }
}
