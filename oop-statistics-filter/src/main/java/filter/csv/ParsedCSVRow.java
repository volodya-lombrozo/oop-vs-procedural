package filter.csv;

import org.apache.commons.csv.CSVRecord;

public final class ParsedCSVRow {

    private final CSVRecord record;

    ParsedCSVRow(final CSVRecord record) {
        this.record = record;
    }

    boolean isNotHeader() {
        return !"Method".equals(this.fullMethodName());
    }

    boolean withinPackage(final String pckg) {
        return this.fullMethodName().startsWith(pckg);
    }

    public boolean isConstructor() {
        return this.fullMethodName().contains("<init>");
    }

    public String signature() {
        return this.fullMethodName().substring(0, this.fullMethodName().indexOf(')') + 1);
    }

    public String fullMethodName() {
        return this.record.get("Method");
    }

    @Deprecated
    public double getOwnTime() {
        final String raw = this.record.get("Own Time (ms)");
        final double res;
        if (raw.contains("<")) {
            res = 0.1;
        } else {
            res = Double.parseDouble(raw);
        }
        return res;
    }

    public long getCount() {
        return Long.valueOf(this.record.get("Count"));
    }
}
