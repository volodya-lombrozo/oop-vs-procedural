package filter.selection;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Text of one web page as its server returns it right now, read with a bounded wait and
 * with a bearer token when one is given, which refuses to exist unless the server finds
 * the page.
 */
public final class Page implements Text {

    private final URI uri;

    private final String token;

    public Page(final URI uri) {
        this(uri, "");
    }

    public Page(final URI uri, final String token) {
        this.uri = uri;
        this.token = token;
    }

    @Override
    public String text() {
        final HttpRequest.Builder request = HttpRequest.newBuilder(this.uri)
            .timeout(Duration.ofMinutes(1))
            .header("User-Agent", "oop-statistics-filter");
        if (!this.token.isEmpty()) {
            request.header("Authorization", String.format("Bearer %s", this.token));
        }
        try {
            final HttpResponse<String> response = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(30))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build()
                .send(request.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() != 200) {
                throw new IllegalStateException(
                    String.format("The page %s answers with the status %d", this.uri, response.statusCode())
                );
            }
            return response.body();
        } catch (final IOException ex) {
            throw new IllegalStateException(String.format("Cannot read the page %s", this.uri), ex);
        } catch (final InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(String.format("Reading of the page %s was interrupted", this.uri), ex);
        }
    }
}
