package com.xyz.singlefile;

import java.io.IOException;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Handles inlining of web fonts referenced in CSS.
 * Processes @font-face rules and converts font URLs to data URLs.
 */
public class FontInliner {
    // Pattern to match @font-face rules (including nested url())
    private static final Pattern FONT_FACE_PATTERN = Pattern.compile(
        "@font-face\\s*\\{([^}]*)\\}",
        Pattern.CASE_INSENSITIVE
    );

    // Pattern to match font src URLs
    private static final Pattern FONT_SRC_URL_PATTERN = Pattern.compile(
        "url\\(['\"]?([^'\"\\)]+(?:\\.(?:woff2|woff|ttf|otf|eot)))['\"]?\\)",
        Pattern.CASE_INSENSITIVE
    );

    private static final Map<String, String> fontCache = new ConcurrentHashMap<>();

    /**
     * Inline fonts in CSS content.
     * Processes @font-face rules and converts font URLs to data URLs.
     *
     * @param css CSS content
     * @param cssBaseUrl Base URL for resolving relative font paths
     * @return CSS with font URLs inlined as data URLs
     */
    public static String inlineFonts(String css, String cssBaseUrl) {
        StringBuffer sb = new StringBuffer();
        Matcher fontFaceMatcher = FONT_FACE_PATTERN.matcher(css);

        while (fontFaceMatcher.find()) {
            String fontFaceContent = fontFaceMatcher.group(1);
            String processedFontFace = processFontFace(fontFaceContent, cssBaseUrl);
            fontFaceMatcher.appendReplacement(sb, Matcher.quoteReplacement("@font-face {" + processedFontFace + "}"));
        }

        fontFaceMatcher.appendTail(sb);
        return sb.toString();
    }

    /**
     * Process a single @font-face rule.
     * Converts font URL references to data URLs.
     *
     * @param fontFaceContent The content inside @font-face {...}
     * @param cssBaseUrl Base URL for resolving relative paths
     * @return Processed @font-face content with inlined fonts
     */
    private static String processFontFace(String fontFaceContent, String cssBaseUrl) {
        StringBuffer sb = new StringBuffer();
        Matcher urlMatcher = FONT_SRC_URL_PATTERN.matcher(fontFaceContent);

        while (urlMatcher.find()) {
            String fontUrl = urlMatcher.group(1);

            try {
                // Resolve relative URL
                String absoluteUrl = HttpFetcher.resolveUrl(fontUrl, cssBaseUrl);

                // Convert to data URL
                String dataUrl = fontToDataUrl(absoluteUrl);

                // Replace url(...) with data URL
                String replacement = "url(" + dataUrl + ")";
                urlMatcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
            } catch (IOException e) {
                System.err.println("  Warning: Failed to inline font " + fontUrl + ": " + e.getMessage());
                // Keep original on failure
                urlMatcher.appendReplacement(sb, Matcher.quoteReplacement(urlMatcher.group(0)));
            }
        }

        urlMatcher.appendTail(sb);
        return sb.toString();
    }

    /**
     * Convert a font URL to a base64 data URL.
     *
     * @param fontUrl The font URL
     * @return Data URL (e.g., "data:font/woff2;base64,...")
     * @throws IOException If fetch fails
     */
    private static String fontToDataUrl(String fontUrl) throws IOException {
        // Check cache
        if (fontCache.containsKey(fontUrl)) {
            return fontCache.get(fontUrl);
        }

        // Fetch font file
        byte[] bytes = HttpFetcher.fetch(fontUrl);

        // Detect font MIME type
        String mimeType = detectFontMimeType(fontUrl);

        // Encode to base64
        String encoded = Base64.getEncoder().encodeToString(bytes);

        // Create data URL
        String dataUrl = "data:" + mimeType + ";base64," + encoded;

        // Cache it
        fontCache.put(fontUrl, dataUrl);

        return dataUrl;
    }

    /**
     * Detect the MIME type of a font based on file extension.
     *
     * @param fontUrl The font URL
     * @return MIME type string
     */
    private static String detectFontMimeType(String fontUrl) {
        String lowerUrl = fontUrl.toLowerCase();

        if (lowerUrl.endsWith(".woff2")) return "font/woff2";
        if (lowerUrl.endsWith(".woff")) return "font/woff";
        if (lowerUrl.endsWith(".ttf")) return "font/ttf";
        if (lowerUrl.endsWith(".otf")) return "font/otf";
        if (lowerUrl.endsWith(".eot")) return "application/vnd.ms-fontobject";

        // Default
        return "application/octet-stream";
    }

    /**
     * Clear the font cache.
     */
    public static void clearCache() {
        fontCache.clear();
    }
}
