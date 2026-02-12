package com.xyz.singlefile;

import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Handles inlining of CSS stylesheets.
 * - Fetches CSS files
 * - Processes @import statements recursively
 * - Inlines url() references (images, fonts) as data URLs
 * - Replaces <link rel="stylesheet"> with <style>{content}</style>
 */
public class CssInliner {
    // Pattern to match <link rel="stylesheet" href="...">
    private static final Pattern STYLESHEET_LINK_PATTERN = Pattern.compile(
        "<link([^>]*?)\\s+rel=['\"]?stylesheet['\"]?([^>]*?)\\s+href=['\"]?([^'\"\\s>]+)['\"]?([^>]*)>",
        Pattern.CASE_INSENSITIVE
    );

    // Pattern to match @import statements in CSS
    private static final Pattern AT_IMPORT_PATTERN = Pattern.compile(
        "@import\\s+(?:url\\()?['\"]?([^'\"\\)\\s;]+)['\"]?\\)?\\s*;",
        Pattern.CASE_INSENSITIVE
    );

    // Pattern to match url() references in CSS (images, fonts, etc.)
    private static final Pattern URL_PATTERN = Pattern.compile(
        "url\\(['\"]?([^'\"\\)\\s]+)['\"]?\\)",
        Pattern.CASE_INSENSITIVE
    );

    private static final Map<String, String> cssCache = new ConcurrentHashMap<>();
    private static final Set<String> processingUrls = new HashSet<>(); // Prevent infinite recursion

    /**
     * Inline all CSS stylesheets in HTML.
     *
     * @param html HTML content
     * @param cssUrls List of CSS stylesheet URLs
     * @param pageUrl The page URL (for resolving relative references)
     * @return HTML with <link rel="stylesheet"> replaced with <style>{content}</style>
     */
    public static String inlineCss(String html, List<String> cssUrls, String pageUrl) {
        if (cssUrls == null || cssUrls.isEmpty()) {
            return html;
        }

        System.out.println("  Inlining " + cssUrls.size() + " CSS stylesheets...");

        String result = html;

        // Process each CSS URL
        for (String cssUrl : cssUrls) {
            try {
                String processedCss = processCssFile(cssUrl, pageUrl);
                if (processedCss != null) {
                    // Replace <link rel="stylesheet" href="URL"> with <style>{content}</style>
                    result = replaceCssLink(result, cssUrl, processedCss);
                }
            } catch (Exception e) {
                System.err.println("  Warning: Failed to process CSS " + cssUrl + ": " + e.getMessage());
            }
        }

        return result;
    }

    /**
     * Process a single CSS file.
     * - Fetch the CSS content
     * - Recursively process @import statements
     * - Inline url() references
     *
     * @param cssUrl The CSS file URL
     * @param pageUrl The page URL (for resolving relative references)
     * @return Processed CSS content
     */
    private static String processCssFile(String cssUrl, String pageUrl) throws IOException {
        // Check cache
        if (cssCache.containsKey(cssUrl)) {
            return cssCache.get(cssUrl);
        }

        // Prevent infinite recursion
        if (processingUrls.contains(cssUrl)) {
            return null;
        }

        processingUrls.add(cssUrl);

        try {
            // Fetch CSS content
            String css = HttpFetcher.fetchAsString(cssUrl);

            // Get base URL for this CSS file (for resolving relative references)
            String cssBaseUrl = HttpFetcher.getBaseUrl(cssUrl);

            // Process @import statements recursively
            css = processImports(css, cssBaseUrl, pageUrl);

            // Inline url() references (images, fonts)
            css = inlineUrlReferences(css, cssBaseUrl);

            // Cache the result
            cssCache.put(cssUrl, css);

            return css;
        } finally {
            processingUrls.remove(cssUrl);
        }
    }

    /**
     * Process @import statements in CSS recursively.
     * Fetches imported CSS and replaces @import with the content.
     *
     * @param css CSS content
     * @param cssBaseUrl Base URL for this CSS (for resolving relative paths)
     * @param pageUrl The page URL
     * @return CSS with @import statements resolved
     */
    private static String processImports(String css, String cssBaseUrl, String pageUrl) {
        StringBuffer sb = new StringBuffer();
        Matcher matcher = AT_IMPORT_PATTERN.matcher(css);

        while (matcher.find()) {
            String importUrl = matcher.group(1);

            try {
                // Resolve relative URL
                String absoluteUrl = HttpFetcher.resolveUrl(importUrl, cssBaseUrl);

                // Fetch and process the imported CSS
                String importedCss = processCssFile(absoluteUrl, pageUrl);

                if (importedCss != null) {
                    // Replace @import with actual CSS content
                    matcher.appendReplacement(sb, Matcher.quoteReplacement(importedCss));
                } else {
                    // Failed, keep original
                    matcher.appendReplacement(sb, Matcher.quoteReplacement(matcher.group(0)));
                }
            } catch (Exception e) {
                System.err.println("  Warning: Failed to process @import: " + importUrl + " - " + e.getMessage());
                matcher.appendReplacement(sb, Matcher.quoteReplacement(matcher.group(0)));
            }
        }

        matcher.appendTail(sb);
        return sb.toString();
    }

    /**
     * Inline url() references in CSS (images, fonts, etc.).
     * Converts URL references to base64 data URLs.
     *
     * @param css CSS content
     * @param cssBaseUrl Base URL for this CSS (for resolving relative paths)
     * @return CSS with url() references inlined
     */
    private static String inlineUrlReferences(String css, String cssBaseUrl) {
        StringBuffer sb = new StringBuffer();
        Matcher matcher = URL_PATTERN.matcher(css);

        while (matcher.find()) {
            String urlRef = matcher.group(1);

            if (urlRef != null && !urlRef.isEmpty() && !urlRef.startsWith("data:")) {
                try {
                    // Resolve relative URL
                    String absoluteUrl = HttpFetcher.resolveUrl(urlRef, cssBaseUrl);

                    // Convert to data URL
                    String dataUrl = imageOrFontToDataUrl(absoluteUrl);

                    // Replace url(...) with url(data:...)
                    String replacement = "url(" + dataUrl + ")";
                    matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
                } catch (Exception e) {
                    System.err.println("  Warning: Failed to inline URL reference: " + urlRef + " - " + e.getMessage());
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
     * Convert an image or font URL to a data URL.
     * Handles both images and fonts.
     *
     * @param url The resource URL
     * @return Data URL
     * @throws IOException If fetch fails
     */
    private static String imageOrFontToDataUrl(String url) throws IOException {
        byte[] bytes = HttpFetcher.fetch(url);
        String mimeType = HttpFetcher.getMimeType(url);
        String encoded = java.util.Base64.getEncoder().encodeToString(bytes);
        return "data:" + mimeType + ";base64," + encoded;
    }

    /**
     * Replace a CSS link tag with an inline style tag.
     *
     * @param html HTML content
     * @param cssUrl The CSS URL to replace
     * @param processedCss The processed CSS content
     * @return HTML with the CSS link replaced
     */
    private static String replaceCssLink(String html, String cssUrl, String processedCss) {
        // Find and replace the link tag
        Pattern linkPattern = Pattern.compile(
            "<link([^>]*?)\\s+(?:rel=['\"]?stylesheet['\"]?[^>]*)?\\s+href=['\"]?" +
            Pattern.quote(cssUrl) + "['\"]?([^>]*)>",
            Pattern.CASE_INSENSITIVE
        );

        Matcher matcher = linkPattern.matcher(html);
        if (matcher.find()) {
            String styleTag = "<style>\n" + processedCss + "\n</style>";
            return html.substring(0, matcher.start()) +
                   styleTag +
                   html.substring(matcher.end());
        }

        return html;
    }

    /**
     * Clear the CSS cache.
     */
    public static void clearCache() {
        cssCache.clear();
        processingUrls.clear();
    }
}
