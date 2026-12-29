package dev.sivalabs.jam.publishing;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class NewsletterMarkdownTests {
    @Test
    void showsRawHtmlAsText() {
        assertThat(NewsletterMarkdown.toHtml("Hi <b>you</b>\n\n<script>alert(1)</script>"))
                .contains("&lt;b&gt;you&lt;/b&gt;", "&lt;script&gt;")
                .doesNotContain("<script", "<b>");
    }

    @ParameterizedTest
    @ValueSource(strings = {"javascript:alert(1)", "JaVaScRiPt:alert(1)", "vbscript:x", "data:text/html,x"})
    void unsafeLinksAreNotClickable(String url) {
        assertThat(NewsletterMarkdown.toHtml("[x](" + url + ")"))
                .contains(">x</a>")
                .doesNotContain("href");
    }

    @Test
    void keepsSafeLinks() {
        assertThat(NewsletterMarkdown.toHtml("[x](https://example.org/)")).contains("href=\"https://example.org/\"");
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "https://example.org/a_(b)?x=1&y=2",
                "https://example.org/?a=1&copy;=2",
                "https://example.org/a\\b<c>",
                "https://example.org/with space"
            })
    void linkKeepsUrlAndTitle(String url) {
        var markdown = NewsletterMarkdown.link("List<T> [new] *a* `b` \\", url);
        assertThat(NewsletterMarkdown.linksIn(markdown)).containsExactly(url);
        assertThat(NewsletterMarkdown.toHtml(markdown)).contains(">List&lt;T&gt; [new] *a* `b` \\</a>");
    }
}
