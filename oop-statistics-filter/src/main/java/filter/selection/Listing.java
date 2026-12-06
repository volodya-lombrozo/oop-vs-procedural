package filter.selection;

import java.util.regex.Pattern;

/**
 * Markdown text of a curated list of projects, which lists a project when one of its
 * entries links to the site of that project or to a page under it.
 */
public final class Listing {

    private final String markdown;

    public Listing(final String markdown) {
        this.markdown = markdown;
    }

    public boolean lists(final String site) {
        return Pattern.compile(String.format("\\]\\(https?://%s[/)]", Pattern.quote(site)))
            .matcher(this.markdown)
            .find();
    }
}
