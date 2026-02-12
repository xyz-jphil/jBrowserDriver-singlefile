package com.xyz.singlefile;

import com.machinepublishers.jbrowserdriver.JBrowserDriver;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * Core utility for saving fully-rendered webpages in two formats:
 * 1. Lightweight - rendered HTML without inlining external resources
 * 2. Fully-inlined - complete single-file with all resources inlined
 */
public class SingleFileSaver {
    private JBrowserDriver driver;
    private String pageUrl;
    private String renderedHtml;

    public SingleFileSaver(JBrowserDriver driver) {
        this.driver = driver;
    }

    /**
     * Save both versions of the page with a single command.
     * Creates two files:
     * - {baseName}.html - Lightweight version
     * - {baseName}.inline.html - Fully-inlined version
     *
     * @param baseName Base filename (without extension)
     * @throws IOException If save fails
     */
    public void saveBothVersions(String baseName) throws IOException {
        System.out.println("Processing page for saving...");

        // Ensure page is fully loaded
        System.out.println("  Waiting for page to fully load...");
        driver.pageWait();

        // Capture current URL
        this.pageUrl = driver.getCurrentUrl();
        System.out.println("  Page URL: " + pageUrl);

        // Capture rendered HTML (after JavaScript execution)
        System.out.println("  Capturing rendered HTML...");
        this.renderedHtml = driver.getPageSource();
        System.out.println("  Captured HTML size: " + formatBytes(renderedHtml.length()));

        // Save lightweight version
        String lightweightFile = baseName + ".html";
        System.out.println("\nSaving lightweight version: " + lightweightFile);
        saveLightweight(new File(lightweightFile));
        System.out.println("  Saved " + formatBytes(Files.size(new File(lightweightFile).toPath())));

        // Collect resources for inlining
        System.out.println("\nCollecting resources for inlining...");
        ResourceCollector collector = new ResourceCollector(driver, renderedHtml);
        ResourceUrls urls = collector.collectAll();

        // Save fully-inlined version
        String inlinedFile = baseName + ".inline.html";
        System.out.println("\nSaving fully-inlined version: " + inlinedFile);
        saveFullyInlined(new File(inlinedFile), urls);
        System.out.println("  Saved " + formatBytes(Files.size(new File(inlinedFile).toPath())));

        System.out.println("\n✓ Done! Created:");
        System.out.println("  - " + lightweightFile + " (lightweight, requires internet)");
        System.out.println("  - " + inlinedFile + " (self-contained, works offline)");
    }

    /**
     * Save the lightweight version (rendered HTML without inlining external resources).
     * This HTML will still have external links for CSS, images, JS, etc.
     *
     * @param outputFile Output file
     * @throws IOException If save fails
     */
    public void saveLightweight(File outputFile) throws IOException {
        // Ensure UTF-8 charset in HTML if not already present
        String html = ensureUtf8Charset(renderedHtml);
        Files.write(outputFile.toPath(), html.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Save the fully-inlined version (all external resources inlined as data URLs).
     *
     * @param outputFile Output file
     * @param urls Collected resource URLs
     * @throws IOException If save fails
     */
    public void saveFullyInlined(File outputFile, ResourceUrls urls) throws IOException {
        System.out.println("  Inlining all external resources...");

        // Start with rendered HTML
        String html = renderedHtml;

        // Inline all resources
        html = ResourceInliner.inlineAll(html, urls, pageUrl);

        // Ensure UTF-8 charset
        html = ensureUtf8Charset(html);

        Files.write(outputFile.toPath(), html.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Ensure HTML has UTF-8 charset declaration.
     * Adds <meta charset="UTF-8"> if not already present.
     *
     * @param html HTML content
     * @return HTML with charset declaration
     */
    private String ensureUtf8Charset(String html) {
        // Check if charset already declared
        if (html.contains("charset") || html.contains("charset=\"utf-8\"") || html.contains("charset='utf-8'")) {
            return html;
        }

        // Add charset meta tag if <head> exists
        if (html.contains("<head>")) {
            return html.replaceFirst("<head>", "<head>\n    <meta charset=\"UTF-8\">");
        } else if (html.contains("<!DOCTYPE")) {
            // Add after DOCTYPE if no <head>
            return html.replaceFirst("(<!DOCTYPE[^>]*>)", "$1\n<head>\n    <meta charset=\"UTF-8\">\n</head>");
        }

        return html;
    }

    /**
     * Format bytes as human-readable string.
     *
     * @param bytes Number of bytes
     * @return Formatted string (e.g., "1.5 MB")
     */
    private static String formatBytes(long bytes) {
        if (bytes <= 0) return "0 B";
        final String[] units = new String[]{"B", "KB", "MB", "GB"};
        int digitGroups = (int) (Math.log10(bytes) / Math.log10(1024));
        return String.format("%.1f %s", bytes / Math.pow(1024, digitGroups), units[digitGroups]);
    }
}
