package dev.sivalabs.jam.curation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.UncheckedIOException;
import org.jsoup.Jsoup;
import org.junit.jupiter.api.Test;

class PageFetcherTests {
    private final PageFetcher fetcher = new PageFetcher();

    @Test
    void selectsTextForEachType() {
        var doc = Jsoup.parse("""
            <title>JVM</title><meta itemprop="uploadDate" content="2026-01-01">
            <nav>Menu</nav><main><article>Java</article><div id="description">Talk</div></main>
            """);
        assertThat(fetcher.extract(doc, "ARTICLE")).contains("Java").doesNotContain("Talk", "Menu");
        assertThat(fetcher.extract(doc, "VIDEO")).contains("Talk", "2026-01-01").doesNotContain("Java");
        assertThat(fetcher.extract(doc, "OTHER")).contains("Talk", "Java").doesNotContain("Menu");
    }

    @Test
    void rejectsLocalDestinations() {
        assertThatThrownBy(() -> fetcher.fetch("http://127.0.0.1/", "OTHER")).isInstanceOf(UncheckedIOException.class);
    }
}
