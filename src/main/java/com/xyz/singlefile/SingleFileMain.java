package com.xyz.singlefile;

import com.machinepublishers.jbrowserdriver.JBrowserDriver;
import com.machinepublishers.jbrowserdriver.Settings;
import java.io.IOException;

/**
 * CLI entry point for saving fully-rendered webpages.
 * Creates two output files:
 * - {basename}.html - Lightweight version (rendered HTML, external resources)
 * - {basename}.inline.html - Fully-inlined version (all resources as data URLs)
 *
 * Usage:
 *   java -jar jbrowserdriver-singlefile.jar <URL> <output-basename>
 *
 * Example:
 *   java -jar jbrowserdriver-singlefile.jar https://example.com page
 *   Creates: page.html and page.inline.html
 */
public class SingleFileMain {

    public static void main(String[] args) {
        if (args.length < 2) {
            printUsage();
            System.exit(1);
        }

        String url = args[0];
        String baseName = args[1];

        try {
            System.out.println("╔════════════════════════════════════════╗");
            System.out.println("║  jBrowserDriver Single-File Saver      ║");
            System.out.println("╚════════════════════════════════════════╝\n");

            System.out.println("URL: " + url);
            System.out.println("Output: " + baseName + "{.html,.inline.html}\n");

            // Create JBrowserDriver with headless settings
            System.out.println("Starting headless browser...");
            Settings settings = Settings.builder()
                .headless(true)
                .cacheDir(null) // Disable cache
                .userAgent(com.machinepublishers.jbrowserdriver.UserAgent.CHROME)
                .build();

            JBrowserDriver driver = new JBrowserDriver(settings);

            try {
                // Navigate to URL
                System.out.println("Navigating to " + url + "...");
                driver.get(url);

                // Create saver and save both versions
                SingleFileSaver saver = new SingleFileSaver(driver);
                saver.saveBothVersions(baseName);

                System.out.println("\n✓ Success! Both files created:");
                System.out.println("  - " + baseName + ".html");
                System.out.println("  - " + baseName + ".inline.html");
            } finally {
                // Clean up
                System.out.println("\nCleaning up...");
                driver.quit();
            }

        } catch (IOException e) {
            System.err.println("\n✗ Error: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        } catch (Exception e) {
            System.err.println("\n✗ Unexpected error: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }

        System.out.println("\nDone!");
    }

    /**
     * Print usage information.
     */
    private static void printUsage() {
        System.out.println("jBrowserDriver Single-File Saver");
        System.out.println("\nUsage:");
        System.out.println("  java -jar jbrowserdriver-singlefile.jar <URL> <output-basename>\n");
        System.out.println("Arguments:");
        System.out.println("  URL               The webpage URL to save");
        System.out.println("  output-basename   Output file basename (without extension)\n");
        System.out.println("Output Files:");
        System.out.println("  {basename}.html         - Lightweight version (needs internet)");
        System.out.println("  {basename}.inline.html  - Self-contained version (works offline)\n");
        System.out.println("Examples:");
        System.out.println("  java -jar jbrowserdriver-singlefile.jar https://example.com page");
        System.out.println("  java -jar jbrowserdriver-singlefile.jar https://github.com github");
    }
}
