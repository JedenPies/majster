package net.patrykdobrowolski.majster.tools;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.time.Duration;

@Component
public class WebFetchTool implements AITool {

    private static final Logger log = LoggerFactory.getLogger(WebFetchTool.class);
    private static final int MAX_CHARS = 12_000;
    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    @Tool(description = """
            Fetches a web page over HTTP/HTTPS and returns cleaned plain text content
            (title, URL, and extracted body text). Useful for reading articles, specifications,
            documentation, or public product pages.
            """)
    public String fetchPage(
            @ToolParam(description = "Full HTTP or HTTPS URL to fetch") String url) {
        log.info("Pobieranie strony WWW: {}", url);

        try {
            URI uri = URI.create(url.trim());
            String scheme = uri.getScheme();
            if (scheme == null || (!scheme.equalsIgnoreCase("http") && !scheme.equalsIgnoreCase("https"))) {
                return "Błąd: dozwolone są wyłącznie adresy HTTP oraz HTTPS.";
            }

            Document doc = Jsoup.connect(uri.toString())
                    .userAgent("Mozilla/5.0 (compatible; MajsterBot/1.0)")
                    .timeout((int) TIMEOUT.toMillis())
                    .followRedirects(true)
                    .get();

            doc.select("script, style, noscript, svg, nav, footer").remove();

            String title = doc.title();
            String text = doc.body() != null ? doc.body().wholeText() : doc.text();
            String normalized = text.replaceAll("[ \\t]+", " ")
                    .replaceAll("(\\r?\\n\\s*){2,}", "\n")
                    .trim();

            if (normalized.isEmpty()) {
                return "Strona '" + title + "' (" + uri + ") nie zawiera wyodrębnionego tekstu (możliwe renderowanie w pełni po stronie JS).";
            }

            boolean truncated = normalized.length() > MAX_CHARS;
            String body = truncated ? normalized.substring(0, MAX_CHARS) + "\n\n[...tekst przycięty do " + MAX_CHARS + " znaków...]" : normalized;

            return """
                    Tytuł: %s
                    URL: %s

                    %s
                    """.formatted(title, uri, body);
        } catch (IllegalArgumentException e) {
            return "Nieprawidłowy adres URL: " + e.getMessage();
        } catch (Exception e) {
            log.warn("Nie udało się pobrać strony {}: {}", url, e.getMessage());
            return "Nie udało się pobrać strony (" + url + "): " + e.getMessage();
        }
    }
}