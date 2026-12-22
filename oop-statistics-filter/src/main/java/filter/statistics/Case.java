package filter.statistics;

import org.json.JSONStringer;

/**
 * One case of the classification of what objects do: an allocation site that ran, with the
 * source of the class whose object it allocates and the source of the member that allocates
 * it, which is all the code that a reader of the case sees.
 */
public final class Case {

    private final Site site;

    private final String type;

    private final String member;

    Case(final Site site, final String type, final String member) {
        this.site = site;
        this.type = type;
        this.member = member;
    }

    public String json(final String id, final String program) {
        final JSONStringer json = new JSONStringer();
        json.object().key("id").value(id).key("program").value(program);
        this.site.print(json);
        json.key("source").value(this.type).key("allocation").value(this.member).endObject();
        return json.toString();
    }
}
