package dev.sivalabs.jam.publishing;

import java.util.ArrayList;
import java.util.List;
import org.commonmark.node.AbstractVisitor;
import org.commonmark.node.Image;
import org.commonmark.node.Link;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.html.HtmlRenderer;

final class NewsletterMarkdown {
    private static final Parser PARSER = Parser.builder().build();
    private static final HtmlRenderer RENDERER = HtmlRenderer.builder()
            .escapeHtml(true)
            .sanitizeUrls(true)
            // Sanitizing keeps data URLs, and empties other unsafe ones, which would still link to the current page.
            .attributeProviderFactory(context -> (node, tagName, attributes) -> {
                if (node instanceof Link && attributes.getOrDefault("href", "").matches("(?i)(data:.*)?")) {
                    attributes.remove("href");
                }
            })
            .build();

    private NewsletterMarkdown() {}

    /** Returns HTML that is safe to show: raw HTML is escaped and unsafe links are not clickable. */
    static String toHtml(String markdown) {
        return RENDERER.render(PARSER.parse(markdown));
    }

    /** Returns the destinations of all links and images, including repeated ones. */
    static List<String> linksIn(String markdown) {
        var links = new ArrayList<String>();
        PARSER.parse(markdown).accept(new AbstractVisitor() {
            @Override
            public void visit(Link link) {
                links.add(link.getDestination());
                visitChildren(link);
            }

            @Override
            public void visit(Image image) {
                links.add(image.getDestination());
                visitChildren(image);
            }
        });
        return links;
    }

    static String link(String text, String url) {
        return "[" + text.replaceAll("([\\\\`*_\\[\\]<])", "\\\\$1") + "](" + destination(url) + ")";
    }

    private static String destination(String url) {
        // An ampersand is only special where it starts an entity, such as "&copy;".
        var escaped = url.replaceAll("([\\\\<>])", "\\\\$1").replaceAll("&(?=#?\\w+;)", "\\\\&");
        return escaped.matches("[^\\s()\\\\]+") ? escaped : "<" + escaped + ">";
    }
}
