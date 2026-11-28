package com.coreytv.app;

final class MediaCatalog {
    static boolean validUrl(String url) {
        return url != null && (url.startsWith("https://") || url.startsWith("http://"));
    }
}
