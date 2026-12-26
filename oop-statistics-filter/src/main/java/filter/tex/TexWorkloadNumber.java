package filter.tex;

import filter.workload.Workload;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/**
 * One number about the workloads of the profiled programs, found by its name, that the
 * paper inputs in its text.
 */
public final class TexWorkloadNumber implements Tex {

    private final Iterable<Workload> workloads;

    private final String name;

    public TexWorkloadNumber(final Iterable<Workload> workloads, final String name) {
        this.workloads = workloads;
        this.name = name;
    }

    @Override
    public String text() {
        final List<Workload> all = StreamSupport.stream(this.workloads.spliterator(), false)
            .collect(Collectors.toList());
        final Map<String, Supplier<Long>> numbers = new LinkedHashMap<>(0);
        numbers.put("programs", () -> (long) all.size());
        numbers.put("single", () -> all.stream().filter(work -> work.threads() == 1).count());
        numbers.put(
            "served-min",
            () -> all.stream().mapToLong(Workload::served).min().getAsLong()
        );
        numbers.put(
            "served-max",
            () -> all.stream().mapToLong(Workload::served).max().getAsLong()
        );
        numbers.put(
            "methods-min",
            () -> all.stream().mapToLong(Workload::methods).min().getAsLong()
        );
        numbers.put(
            "methods-max",
            () -> all.stream().mapToLong(Workload::methods).max().getAsLong()
        );
        if (!numbers.containsKey(this.name)) {
            throw new IllegalArgumentException(
                String.format("There is no number '%s' about the workloads", this.name)
            );
        }
        return String.format(Locale.ROOT, "%d%%%n", numbers.get(this.name).get());
    }
}
