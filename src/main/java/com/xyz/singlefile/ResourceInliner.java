package com.xyz.singlefile;

/**
 * Main coordinator for inlining all external resources.
 * Orchestrates the inlining process in the correct order to ensure
 * all resources are properly processed and inlined.
 *
 * Inlining Order (Important):
 * 1. CSS - Process stylesheets first (includes images and fonts in CSS)
 * 2. JavaScript - Inline external JS files
 * 3. Images - Inline remaining images in HTML
 * 4. Favicons - Inline favicon images
 */
public class ResourceInliner {

    /**
     * Main method: inline all external resources in the correct order.
     *
     * @param html Rendered HTML content
     * @param urls Collected resource URLs
     * @param pageUrl The page URL (for resolving relative references)
     * @return HTML with all external resources inlined
     */
    public static String inlineAll(String html, ResourceUrls urls, String pageUrl) {
        System.out.println("  Starting resource inlining process...");

        String result = html;
        int processedCount = 0;

        // Step 1: Inline CSS (includes nested images and fonts in CSS)
        if (urls.stylesheets != null && !urls.stylesheets.isEmpty()) {
            System.out.println("\n  Phase 1: Inlining CSS stylesheets...");
            result = CssInliner.inlineCss(result, urls.stylesheets, pageUrl);
            processedCount += urls.stylesheets.size();
        }

        // Step 2: Inline JavaScript
        if (urls.scripts != null && !urls.scripts.isEmpty()) {
            System.out.println("\n  Phase 2: Inlining JavaScript files...");
            result = JsInliner.inlineJs(result, urls.scripts);
            processedCount += urls.scripts.size();
        }

        // Step 3: Inline images in HTML
        if (urls.images != null && !urls.images.isEmpty()) {
            System.out.println("\n  Phase 3: Inlining images...");
            result = ImageInliner.inlineImages(result, urls.images);
            processedCount += urls.images.size();
        }

        // Step 4: Inline favicons
        if (urls.favicons != null && !urls.favicons.isEmpty()) {
            System.out.println("\n  Phase 4: Inlining favicons...");
            result = ImageInliner.inlineImages(result, urls.favicons);
            processedCount += urls.favicons.size();
        }

        System.out.println("\n  Inlining complete. Processed " + processedCount + " resources.");

        return result;
    }

    /**
     * Clear all caches used by inliners.
     * Call this between multiple save operations.
     */
    public static void clearCaches() {
        ImageInliner.clearCache();
        JsInliner.clearCache();
        CssInliner.clearCache();
        FontInliner.clearCache();
    }
}
