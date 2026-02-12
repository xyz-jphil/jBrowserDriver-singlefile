package com.xyz.singlefile;

import java.io.IOException;
import java.net.URL;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.util.EntityUtils;

/**
 * Utility for fetching external resources via HTTP.
 * Handles both binary resources (images, fonts) and text resources (CSS, JS).
 */
public class HttpFetcher {
    private static final int TIMEOUT_MS = 30000; // 30 second timeout
    private static final String USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/91.0.4472.124 Safari/537.36";

    /**
     * Fetch a resource as byte array.
     *
     * @param url The URL to fetch
     * @return Byte array containing the resource
     * @throws IOException If fetch fails
     */
    public static byte[] fetch(String url) throws IOException {
        // Validate URL before attempting fetch
        if (url == null || url.isEmpty()) {
            throw new IOException("URL is null or empty");
        }

        // Clean up URL - remove trailing attributes like "defer", "async", etc.
        String cleanUrl = url.trim().split("\\s+")[0];

        CloseableHttpClient client = HttpClients.createDefault();
        try {
            HttpGet httpGet = new HttpGet(cleanUrl);
            httpGet.setHeader("User-Agent", USER_AGENT);

            CloseableHttpResponse response = client.execute(httpGet);
            try {
                if (response.getStatusLine().getStatusCode() != 200) {
                    throw new IOException("HTTP " + response.getStatusLine().getStatusCode() + " for " + cleanUrl);
                }
                return EntityUtils.toByteArray(response.getEntity());
            } finally {
                response.close();
            }
        } finally {
            client.close();
        }
    }

    /**
     * Fetch a resource as a String (for text resources like CSS, JS).
     *
     * @param url The URL to fetch
     * @return String containing the resource content
     * @throws IOException If fetch fails
     */
    public static String fetchAsString(String url) throws IOException {
        // Clean up URL - remove trailing attributes like "defer", "async", etc.
        String cleanUrl = url.trim().split("\\s+")[0];
        byte[] bytes = fetch(cleanUrl);
        return new String(bytes, StandardCharsets.UTF_8);
    }

    /**
     * Detect MIME type from URL or HTTP headers.
     *
     * @param url The URL (used for file extension inference)
     * @return MIME type string (e.g., "image/png", "text/css")
     */
    public static String getMimeType(String url) {
        String lowerUrl = url.toLowerCase();

        if (lowerUrl.endsWith(".png")) return "image/png";
        if (lowerUrl.endsWith(".jpg") || lowerUrl.endsWith(".jpeg")) return "image/jpeg";
        if (lowerUrl.endsWith(".gif")) return "image/gif";
        if (lowerUrl.endsWith(".svg")) return "image/svg+xml";
        if (lowerUrl.endsWith(".webp")) return "image/webp";
        if (lowerUrl.endsWith(".ico")) return "image/x-icon";
        if (lowerUrl.endsWith(".woff2")) return "font/woff2";
        if (lowerUrl.endsWith(".woff")) return "font/woff";
        if (lowerUrl.endsWith(".ttf")) return "font/ttf";
        if (lowerUrl.endsWith(".otf")) return "font/otf";
        if (lowerUrl.endsWith(".css")) return "text/css";
        if (lowerUrl.endsWith(".js")) return "text/javascript";

        // Default
        return "application/octet-stream";
    }

    /**
     * Resolve a relative URL to an absolute URL.
     *
     * @param relativeUrl The relative URL (e.g., "../images/pic.png")
     * @param baseUrl The base URL (e.g., "https://example.com/css/style.css")
     * @return Absolute URL as a string
     * @throws IOException If URL resolution fails
     */
    public static String resolveUrl(String relativeUrl, String baseUrl) throws IOException {
        if (relativeUrl == null || relativeUrl.trim().isEmpty()) {
            return baseUrl;
        }

        // If already absolute, return as-is
        if (relativeUrl.startsWith("http://") || relativeUrl.startsWith("https://") ||
            relativeUrl.startsWith("data:") || relativeUrl.startsWith("//")) {
            return relativeUrl;
        }

        URL base = new URL(baseUrl);
        URL resolved = new URL(base, relativeUrl);
        return resolved.toString();
    }

    /**
     * Extract the base URL from a full URL (for resolving relative references).
     *
     * @param url The full URL
     * @return The base URL (everything up to and including the last /)
     */
    public static String getBaseUrl(String url) {
        if (!url.contains("/")) {
            return url + "/";
        }
        return url.substring(0, url.lastIndexOf("/") + 1);
    }
}
