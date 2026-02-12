package com.xyz.singlefile;

import java.io.IOException;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Handles inlining of images as base64 data URLs.
 * Converts external image URLs to data URLs and replaces them in HTML.
 */
public class ImageInliner {
    private static final Pattern IMG_SRC_PATTERN = Pattern.compile(
        "<img([^>]*?)\\s+src=\"([^\"]+)\"([^>]*)>",
        Pattern.CASE_INSENSITIVE
    );

    private static final Pattern IMG_SRC_SINGLE_PATTERN = Pattern.compile(
        "<img([^>]*?)\\s+src='([^']+)'([^>]*)>",
        Pattern.CASE_INSENSITIVE
    );

    private static final Pattern INPUT_SRC_PATTERN = Pattern.compile(
        "<input([^>]*?)\\s+src=\"([^\"]+)\"([^>]*)>",
        Pattern.CASE_INSENSITIVE
    );

    private static final Pattern INPUT_SRC_SINGLE_PATTERN = Pattern.compile(
        "<input([^>]*?)\\s+src='([^']+)'([^>]*)>",
        Pattern.CASE_INSENSITIVE
    );

    private static final Pattern FAVICON_PATTERN = Pattern.compile(
        "<link([^>]*?)\\s+href=\"([^\"]+)\"([^>]*rel=[^>]*icon[^>]*)>",
        Pattern.CASE_INSENSITIVE
    );

    private static final Map<String, String> imageCache = new ConcurrentHashMap<>();

    /**
     * Convert an image URL to a base64 data URL.
     *
     * @param imageUrl The image URL to inline
     * @return Data URL (e.g., "data:image/png;base64,...")
     */
    public static String toDataUrl(String imageUrl) {
        try {
            // Check cache first
            if (imageCache.containsKey(imageUrl)) {
                return imageCache.get(imageUrl);
            }

            // Fetch image
            byte[] bytes = HttpFetcher.fetch(imageUrl);

            // Detect MIME type
            String mimeType = HttpFetcher.getMimeType(imageUrl);

            // Encode to base64
            String encoded = Base64.getEncoder().encodeToString(bytes);

            // Create data URL
            String dataUrl = "data:" + mimeType + ";base64," + encoded;

            // Cache it
            imageCache.put(imageUrl, dataUrl);

            return dataUrl;
        } catch (IOException e) {
            System.err.println("  Warning: Failed to inline image " + imageUrl + ": " + e.getMessage());
            return imageUrl; // Keep original URL on failure
        }
    }

    /**
     * Inline all images in HTML.
     *
     * @param html HTML content
     * @param imageUrls List of image URLs to inline
     * @return HTML with image URLs replaced with data URLs
     */
    public static String inlineImages(String html, List<String> imageUrls) {
        if (imageUrls == null || imageUrls.isEmpty()) {
            return html;
        }

        System.out.println("  Inlining " + imageUrls.size() + " images...");

        String result = html;

        // Inline img src (double quotes)
        result = inlineMatches(result, IMG_SRC_PATTERN, 2);

        // Inline img src (single quotes)
        result = inlineMatches(result, IMG_SRC_SINGLE_PATTERN, 2);

        // Inline input src (double quotes)
        result = inlineMatches(result, INPUT_SRC_PATTERN, 2);

        // Inline input src (single quotes)
        result = inlineMatches(result, INPUT_SRC_SINGLE_PATTERN, 2);

        // Inline favicons
        result = inlineMatches(result, FAVICON_PATTERN, 2);

        return result;
    }

    /**
     * Apply regex pattern to inline image URLs.
     *
     * @param html HTML content
     * @param pattern Regex pattern to match image tags
     * @param urlGroup Capturing group number for URL
     * @return HTML with URLs inlined
     */
    private static String inlineMatches(String html, Pattern pattern, int urlGroup) {
        StringBuffer sb = new StringBuffer();
        Matcher matcher = pattern.matcher(html);

        while (matcher.find()) {
            String url = matcher.group(urlGroup);

            if (url != null && !url.isEmpty() && !url.startsWith("data:")) {
                try {
                    String dataUrl = toDataUrl(url);
                    // Replace URL in match while preserving surrounding attributes
                    String replacement = matcher.group(1) + matcher.group(0).replace(url, dataUrl);
                    matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
                } catch (Exception e) {
                    // On error, keep original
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
     * Clear the image cache (useful between multiple operations).
     */
    public static void clearCache() {
        imageCache.clear();
    }
}
