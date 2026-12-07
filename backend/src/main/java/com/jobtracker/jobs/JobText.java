package com.jobtracker.jobs;

import java.time.Duration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.util.HtmlUtils;

/** Helpers shared by the job sources. */
final class JobText {

    private JobText() {
    }

    /** Turns an HTML snippet into one line of plain text. Returns null when nothing is left. */
    static String plain(String html) {
        if (html == null) {
            return null;
        }
        String text = HtmlUtils.htmlUnescape(html.replaceAll("<[^>]*>", " "))
                .replaceAll("\\s+", " ")
                .trim();
        return text.isEmpty() ? null : text;
    }

    /** Shortens text to at most {@code max} characters, cutting at a word boundary. */
    static String truncate(String text, int max) {
        if (text == null || text.length() <= max) {
            return text;
        }
        int cut = text.lastIndexOf(' ', max - 1);
        return text.substring(0, cut > 0 ? cut : max - 1) + "…";
    }

    /** Positive whole number, or null (job sites use 0 or null for "no salary given"). */
    static Long amount(Double value) {
        return value == null || value <= 0 ? null : Math.round(value);
    }

    /** Short timeouts, so a slow job site can't tie up the server. */
    static SimpleClientHttpRequestFactory requestFactory() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(15));
        return factory;
    }
}
