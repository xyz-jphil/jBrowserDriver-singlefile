package com.xyz.singlefile;

import java.util.ArrayList;
import java.util.List;

/**
 * Container for all types of resource URLs collected from a webpage.
 */
public class ResourceUrls {
    public List<String> images;
    public List<String> stylesheets;
    public List<String> scripts;
    public List<String> favicons;

    public ResourceUrls() {
        this.images = new ArrayList<>();
        this.stylesheets = new ArrayList<>();
        this.scripts = new ArrayList<>();
        this.favicons = new ArrayList<>();
    }

    @Override
    public String toString() {
        return String.format(
            "ResourceUrls{images=%d, stylesheets=%d, scripts=%d, favicons=%d}",
            images.size(),
            stylesheets.size(),
            scripts.size(),
            favicons.size()
        );
    }
}
