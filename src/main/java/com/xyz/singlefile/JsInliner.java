package com.xyz.singlefile;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Handles inlining of external JavaScript files.
 * Replaces <script src="..."> with <script>{content}</script>
 */
public class JsInliner {
    private static final Pattern SCRIPT_SRC_PATTERN = Pattern.compile(
        "<script([^>]*?)\\s+src=\"([^\"]+)\"([^>]*)>\\s*</script>",
        Pattern.CASE_INSENSITIVE
    );

    private static final Pattern SCRIPT_SRC_SINGLE_PATTERN = Pattern.compile(
        "<script([^>]*?)\\s+src='([^']+)'([^>]*)>\\s*</script>",
        Pattern.CASE_INSENSITIVE
    );

    private static final Map<String, String> jsCache = new ConcurrentHashMap<>();

    /**
     * Fetch and inline JavaScript from a URL.
     *
     * @param jsUrl The JavaScript URL
     * @return JavaScript content or original URL on failure
     */
    public static String fetchJs(String jsUrl) {
        try {
            // Check cache first
            if (jsCache.containsKey(jsUrl)) {
                return jsCache.get(jsUrl);
            }

            // Fetch JavaScript content
            String content = HttpFetcher.fetchAsString(jsUrl);

            // Cache it
            jsCache.put(jsUrl, content);

            return content;
        } catch (IOException e) {
            System.err.println("  Warning: Failed to fetch JavaScript " + jsUrl + ": " + e.getMessage());
            return null; // Indicate failure
        }
    }

    /**
     * Inline all external JavaScript files in HTML.
     *
     * @param html HTML content
     * @param jsUrls List of JavaScript URLs to inline
     * @return HTML with <script src> replaced with <script>{content}</script>
     */
    public static String inlineJs(String html, List<String> jsUrls) {
        if (jsUrls == null || jsUrls.isEmpty()) {
            return html;
        }

        System.out.println("  Inlining " + jsUrls.size() + " JavaScript files...");

        String result = html;

        // Inline script src (double quotes)
        result = inlineMatches(result, SCRIPT_SRC_PATTERN, 2);

        // Inline script src (single quotes)
        result = inlineMatches(result, SCRIPT_SRC_SINGLE_PATTERN, 2);

        return result;
    }

    /**
     * Apply regex pattern to inline JavaScript URLs.
     *
     * @param html HTML content
     * @param pattern Regex pattern to match script tags
     * @param urlGroup Capturing group number for URL
     * @return HTML with URLs inlined
     */
    private static String inlineMatches(String html, Pattern pattern, int urlGroup) {
        StringBuffer sb = new StringBuffer();
        Matcher matcher = pattern.matcher(html);

        while (matcher.find()) {
            String url = matcher.group(urlGroup);

            if (url != null && !url.isEmpty()) {
                String jsContent = fetchJs(url);

                if (jsContent != null && !jsContent.isEmpty()) {
                    // Replace <script src="URL"></script> with <script>content</script>
                    // Preserve attributes like async, defer, etc.
                    String attributes = matcher.group(1) + matcher.group(3);
                    // Remove async/defer since inline scripts execute immediately
                    attributes = attributes
                        .replaceAll("\\s+async\\s*(?=[\\s>]|$)", " ")
                        .replaceAll("\\s+defer\\s*(?=[\\s>]|$)", " ");

                    String replacement = "<script" + attributes + ">\n" + jsContent + "\n</script>";
                    matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
                } else {
                    // Failed to fetch, keep original
                    matcher.appendReplacement(sb, Matcher.quoteReplacement(matcher.group(0)));
                }
            } else {
                matcher.appendReplacement(sb, Matcher.quoteReplacement(matcher.group(0)));
            }
        }

        matcher.appendTail(sb);
        return sb.toString();
    }

    /**
     * Clear the JavaScript cache.
     */
    public static void clearCache() {
        jsCache.clear();
    }
}
