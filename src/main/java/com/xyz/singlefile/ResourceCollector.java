package com.xyz.singlefile;

import com.machinepublishers.jbrowserdriver.JBrowserDriver;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Collects all external resource URLs from a rendered webpage.
 * Uses both JavaScript and HTML parsing to query for resource references.
 * Falls back to HTML parsing if JavaScript fails.
 */
public class ResourceCollector {
    private JBrowserDriver driver;
    private String renderedHtml;

    public ResourceCollector(JBrowserDriver driver, String renderedHtml) {
        this.driver = driver;
        this.renderedHtml = renderedHtml;
    }

    /**
     * Collect all resource URLs from the page.
     *
     * @return ResourceUrls object containing all collected URLs
     */
    public ResourceUrls collectAll() {
        ResourceUrls urls = new ResourceUrls();

        System.out.println("  Collecting image URLs...");
        urls.images = collectImageUrls();

        System.out.println("  Collecting CSS URLs...");
        urls.stylesheets = collectCssUrls();

        System.out.println("  Collecting JavaScript URLs...");
        urls.scripts = collectJsUrls();

        System.out.println("  Collecting favicon URLs...");
        urls.favicons = collectFaviconUrls();

        System.out.println("  Collected: " + urls);
        return urls;
    }

    /**
     * Collect all image URLs from <img> tags, <input> tags, and style attributes.
     */
    private List<String> collectImageUrls() {
        Set<String> urls = new HashSet<>();

        // Match <img src="...">
        Pattern imgSrcPattern = Pattern.compile("<img[^>]+src=['\"]([^'\"\\s]+)['\"]", Pattern.CASE_INSENSITIVE);
        Matcher matcher = imgSrcPattern.matcher(renderedHtml);
        while (matcher.find()) {
            String url = matcher.group(1);
            if (url != null && !url.isEmpty() && !url.startsWith("data:")) {
                urls.add(url);
            }
        }

        // Match <input type="image" src="...">
        Pattern inputSrcPattern = Pattern.compile("<input[^>]*type=['\"]?image['\"]?[^>]*src=['\"]([^'\"\\s]+)['\"]", Pattern.CASE_INSENSITIVE);
        matcher = inputSrcPattern.matcher(renderedHtml);
        while (matcher.find()) {
            String url = matcher.group(1);
            if (url != null && !url.isEmpty() && !url.startsWith("data:")) {
                urls.add(url);
            }
        }

        // Match background-image: url(...) in style attributes
        Pattern bgImagePattern = Pattern.compile("background-image\\s*:\\s*url\\(['\"]?([^'\"\\)\\s]+)['\"]?\\)", Pattern.CASE_INSENSITIVE);
        matcher = bgImagePattern.matcher(renderedHtml);
        while (matcher.find()) {
            String url = matcher.group(1);
            if (url != null && !url.isEmpty() && !url.startsWith("data:")) {
                urls.add(url);
            }
        }

        return new ArrayList<>(urls);
    }

    /**
     * Collect all CSS stylesheet URLs from <link rel="stylesheet"> tags.
     */
    private List<String> collectCssUrls() {
        Set<String> urls = new HashSet<>();

        // Match <link rel="stylesheet" href="...">
        Pattern linkPattern = Pattern.compile("<link[^>]*rel=['\"]?stylesheet['\"]?[^>]*href=['\"]?([^'\"\\s>]+)['\"]?", Pattern.CASE_INSENSITIVE);
        Matcher matcher = linkPattern.matcher(renderedHtml);
        while (matcher.find()) {
            String url = matcher.group(1);
            if (url != null && !url.isEmpty() && !url.startsWith("data:")) {
                urls.add(url);
            }
        }

        // Also match alternate order: <link href="..." rel="stylesheet">
        Pattern linkPattern2 = Pattern.compile("<link[^>]*href=['\"]?([^'\"\\s>]+)['\"]?[^>]*rel=['\"]?stylesheet['\"]?", Pattern.CASE_INSENSITIVE);
        matcher = linkPattern2.matcher(renderedHtml);
        while (matcher.find()) {
            String url = matcher.group(1);
            if (url != null && !url.isEmpty() && !url.startsWith("data:")) {
                urls.add(url);
            }
        }

        return new ArrayList<>(urls);
    }

    /**
     * Collect all external JavaScript URLs from <script src="..."> tags.
     */
    private List<String> collectJsUrls() {
        Set<String> urls = new HashSet<>();

        // Match <script src="..."> (double quotes)
        Pattern scriptPattern = Pattern.compile("<script[^>]+src=['\"]([^'\"\\s]+)['\"]", Pattern.CASE_INSENSITIVE);
        Matcher matcher = scriptPattern.matcher(renderedHtml);
        while (matcher.find()) {
            String url = matcher.group(1);
            if (url != null && !url.isEmpty() && !url.startsWith("data:")) {
                urls.add(url);
            }
        }

        return new ArrayList<>(urls);
    }

    /**
     * Collect all favicon URLs from <link rel="icon"> tags.
     */
    private List<String> collectFaviconUrls() {
        Set<String> urls = new HashSet<>();

        // Match <link rel="icon" href="...">
        Pattern linkPattern = Pattern.compile("<link[^>]*rel=['\"]?([^'\"]*icon[^'\"]*)['\"]?[^>]*href=['\"]?([^'\"\\s>]+)['\"]?", Pattern.CASE_INSENSITIVE);
        Matcher matcher = linkPattern.matcher(renderedHtml);
        while (matcher.find()) {
            String url = matcher.group(2);
            if (url != null && !url.isEmpty() && !url.startsWith("data:")) {
                urls.add(url);
            }
        }

        // Also match alternate order: <link href="..." rel="icon">
        Pattern linkPattern2 = Pattern.compile("<link[^>]*href=['\"]?([^'\"\\s>]+)['\"]?[^>]*rel=['\"]?([^'\"]*icon[^'\"]*)['\"]?", Pattern.CASE_INSENSITIVE);
        matcher = linkPattern2.matcher(renderedHtml);
        while (matcher.find()) {
            String url = matcher.group(1);
            if (url != null && !url.isEmpty() && !url.startsWith("data:")) {
                urls.add(url);
            }
        }

        return new ArrayList<>(urls);
    }
}
