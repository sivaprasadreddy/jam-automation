package dev.sivalabs.jam.curation;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.URI;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.springframework.stereotype.Component;

@Component
class PageFetcher {
    String fetch(String url, String type) {
        try {
            URI uri = URI.create(url);
            for (int hop = 0; hop <= 4; hop++) {
                validate(uri);
                var response = Jsoup.connect(uri.toASCIIString())
                        .followRedirects(false)
                        .timeout(12000)
                        .maxBodySize(2000000)
                        .execute();
                if (response.statusCode() / 100 == 3) {
                    uri = uri.resolve(response.header("Location"));
                    continue;
                }
                return extract(response.parse(), type);
            }
            throw new IOException("Too many redirects");
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    private void validate(URI uri) throws IOException {
        if (!("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()))
                || uri.getHost() == null
                || uri.getUserInfo() != null
                || (uri.getPort() != -1 && uri.getPort() != 80 && uri.getPort() != 443))
            throw new IOException("Unsupported page URL");
        for (var address : InetAddress.getAllByName(uri.getHost())) {
            byte[] bytes = address.getAddress();
            if (address.isAnyLocalAddress()
                    || address.isLoopbackAddress()
                    || address.isLinkLocalAddress()
                    || address.isSiteLocalAddress()
                    || address.isMulticastAddress()
                    || (bytes.length == 16 && (bytes[0] & 254) == 252)
                    || (bytes.length == 4 && bytes[0] == 100 && (bytes[1] & 192) == 64))
                throw new IOException("Expected public page address");
        }
    }

    String extract(Document page, String type) {
        var text = new StringBuilder(page.title());
        for (var meta : page.select(
                "meta[name=description],meta[property=og:description],meta[property=article:published_time],meta[itemprop=datePublished],meta[itemprop=uploadDate],time[datetime]")) {
            text.append("\n").append(meta.hasAttr("datetime") ? meta.attr("datetime") : meta.attr("content"));
        }
        page.select("nav,footer,aside,script,style,form").remove();
        var body = switch (type) {
            case "ARTICLE" -> page.selectFirst("article");
            case "VIDEO" -> page.selectFirst("#description, [itemprop=description], transcript");
            default -> page.selectFirst("main");
        };
        if (body == null && (!type.equals("VIDEO") || text.toString().isBlank())) body = page.body();
        if (body != null) text.append("\n").append(body.text());
        if (text.toString().isBlank()) throw new IllegalArgumentException("Empty page");
        return text.substring(0, Math.min(text.length(), 24000));
    }
}
