package com.coreytv.app;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

/** Launch providers through their own authorized apps, so premium plans and DRM keep working. */
final class ServiceLauncher {
    private ServiceLauncher() { }

    static void home(Context context, String service) {
        String[] packages;
        String website;
        switch (service) {
            case "youtube":
                packages = new String[] { "com.google.android.youtube.tv", "com.google.android.youtube" };
                website = "https://www.youtube.com/";
                break;
            case "music":
                packages = new String[] { "com.google.android.apps.youtube.music", "com.google.android.youtube.tv" };
                website = "https://music.youtube.com/";
                break;
            case "netflix":
                packages = new String[] { "com.netflix.ninja", "com.netflix.mediaclient" };
                website = "https://www.netflix.com/";
                break;
            case "paramount":
                packages = new String[] { "com.cbs.ott", "com.cbs.app" };
                website = "https://www.paramountplus.com/";
                break;
            default: return;
        }
        for (String packageName : packages) {
            try {
                Intent launch = context.getPackageManager().getLaunchIntentForPackage(packageName);
                if (launch != null) {
                    context.startActivity(launch);
                    return;
                }
            } catch (Exception ignored) { }
        }
        try {
            context.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(website)));
        } catch (Exception ignored) {
            Toast.makeText(context, "Install the service's official app to sign in", Toast.LENGTH_LONG).show();
        }
    }

    static boolean isYoutubeVideo(String url) {
        return youtubeId(url) != null;
    }

    /** Extract only official YouTube video URL forms; no streaming extraction. */
    static String youtubeId(String rawUrl) {
        if (!MediaCatalog.validUrl(rawUrl)) return null;
        try {
            Uri uri = Uri.parse(rawUrl);
            String host = uri.getHost().toLowerCase(java.util.Locale.US);
            String id = null;
            if ("youtu.be".equals(host) || "www.youtu.be".equals(host)) {
                if (!uri.getPathSegments().isEmpty()) id = uri.getPathSegments().get(0);
            } else if ("youtube.com".equals(host) || "www.youtube.com".equals(host)
                || "m.youtube.com".equals(host) || "music.youtube.com".equals(host)) {
                if ("/watch".equals(uri.getPath())) id = uri.getQueryParameter("v");
                else if (uri.getPathSegments().size() >= 2
                    && ("shorts".equals(uri.getPathSegments().get(0))
                        || "live".equals(uri.getPathSegments().get(0)))) id = uri.getPathSegments().get(1);
            }
            return id != null && id.matches("[A-Za-z0-9_-]{11}") ? id : null;
        } catch (Exception ignored) { return null; }
    }

    static void youtubePremium(Context context, String url) {
        for (String pkg : new String[]{"com.google.android.youtube.tv", "com.google.android.youtube"}) {
            try {
                if (context.getPackageManager().getLaunchIntentForPackage(pkg) != null) {
                    Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                    intent.setPackage(pkg);
                    context.startActivity(intent);
                    return;
                }
            } catch (Exception ignored) { }
        }
        try { context.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }
        catch (Exception e) { Toast.makeText(context, "YouTube app unavailable", Toast.LENGTH_LONG).show(); }
    }

    static void youtubePrivate(Context context, String id) {
        // YouTube's privacy-enhanced embed keeps this viewing activity out of
        // YouTube recommendations; it does not guarantee Premium or ad-free playback.
        MediaCatalog.browsePlayer(context, "https://www.youtube-nocookie.com/embed/" + id + "?rel=0");
    }
}
