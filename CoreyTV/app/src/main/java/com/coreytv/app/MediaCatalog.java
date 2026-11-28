package com.coreytv.app;

import android.content.Context;
import android.content.Intent;
import android.app.AlertDialog;
import android.net.Uri;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

final class MediaCatalog {
    private static final String PREFS = "coreytv";
    private static final String HISTORY = "history";
    private static final Pattern DIRECT = Pattern.compile(
        ".*\\.(mp4|m3u8|mp3|m4a|webm|ogg|wav)(\\?.*)?$", Pattern.CASE_INSENSITIVE);
    private MediaCatalog() { }

    static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    static boolean validUrl(String url) {
        if (url == null) return false;
        try {
            Uri uri = Uri.parse(url.trim());
            return ("https".equals(uri.getScheme()) || "http".equals(uri.getScheme()))
                && uri.getHost() != null && !uri.getHost().isEmpty();
        } catch (Exception e) {
            return false;
        }
    }

    static String queryUrl(String type, String query) {
        String encoded = Uri.encode(query.trim());
        switch (type) {
            case "youtube": return "https://www.youtube.com/results?search_query=" + encoded;
            case "music": return "https://music.youtube.com/search?q=" + encoded;
            case "vimeo": return "https://vimeo.com/search?q=" + encoded;
            case "soundcloud": return "https://soundcloud.com/search?q=" + encoded;
            case "bandcamp": return "https://bandcamp.com/search?q=" + encoded;
            case "podcasts": return "https://www.google.com/search?q=podcast%20" + encoded;
            case "twitch": return "https://www.twitch.tv/search?term=" + encoded;
            case "archive": return "https://archive.org/search?query=" + encoded + "%20AND%20mediatype%3A(movies%20OR%20audio)";
            case "bing": return "https://www.bing.com/videos/search?q=" + encoded;
            default: return "https://www.google.com/search?tbm=vid&q=" + encoded;
        }
    }

    static void open(Context context, String url, String title) {
        if (!validUrl(url)) return;
        save(context, title, url, false);
        if (DIRECT.matcher(url).matches()) {
            playDirect(context, url, title);
        } else {
            openExternal(context, url);
        }
    }

    private static void playDirect(Context context, String url, String title) {
        try {
            Intent intent = new Intent(context, MediaActivity.class);
            intent.putExtra("url", url);
            intent.putExtra("title", title);
            context.startActivity(intent);
        } catch (Exception e) {
            browsePlayer(context, url);
        }
    }

    private static void openExternal(Context context, String url) {
        try { context.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }
        catch (Exception e) { browsePlayer(context, url); }
    }

    static void openWithChoice(Context context, String url, String title) {
        if (!validUrl(url)) return;
        String youtubeVideoId = ServiceLauncher.youtubeId(url);
        if (youtubeVideoId != null) {
            new AlertDialog.Builder(context)
                .setTitle("Choose how to watch")
                .setItems(new String[] {
                    "YouTube Premium · signed-in app",
                    "CoreyTV private web player · ads may appear",
                    "External browser / other app",
                    "Cancel"
                }, (dialog, choice) -> {
                    if (choice == 0) {
                        save(context, title, url, false);
                        ServiceLauncher.youtubePremium(context, url);
                    } else if (choice == 1) {
                        // Intentionally do not add this item to CoreyTV history.
                        ServiceLauncher.youtubePrivate(context, youtubeVideoId);
                    } else if (choice == 2) {
                        openExternal(context, url);
                    }
                }).show();
            return;
        }
        boolean direct = DIRECT.matcher(url).matches();
        new AlertDialog.Builder(context)
            .setTitle("Play with…")
            .setItems(direct
                ? new String[] { "CoreyTV video player", "CoreyTV web player", "External app / CoreyBrowser", "Cancel" }
                : new String[] { "CoreyTV web player", "External app / CoreyBrowser", "Cancel" },
                (dialog, choice) -> {
                    if (choice == 0) {
                        save(context, title, url, false);
                        if (direct) playDirect(context, url, title);
                        else browsePlayer(context, url);
                    } else if (choice == 1) {
                        save(context, title, url, false);
                        if (direct) browsePlayer(context, url);
                        else openExternal(context, url);
                    } else if (direct && choice == 2) {
                        save(context, title, url, false);
                        openExternal(context, url);
                    }
                }).show();
    }

    static void browse(Context context, String url) {
        if (!validUrl(url)) return;
        Intent intent = new Intent(context, BrowserActivity.class);
        intent.putExtra("url", url);
        context.startActivity(intent);
    }

    static void browsePlayer(Context context, String url) {
        if (!validUrl(url)) return;
        Intent intent = new Intent(context, BrowserActivity.class);
        intent.putExtra("url", url);
        intent.putExtra("player_mode", true);
        context.startActivity(intent);
    }

    static synchronized void save(Context context, String title, String url, boolean favorite) {
        if (!validUrl(url)) return;
        JSONArray previous = all(context);
        JSONArray next = new JSONArray();
        try {
            JSONObject current = new JSONObject();
            current.put("title", title == null || title.trim().isEmpty() ? Uri.parse(url).getHost() : title.trim());
            current.put("url", url.trim());
            boolean wasFavorite = favorite;
            for (int i = 0; i < previous.length(); i++) {
                JSONObject item = previous.optJSONObject(i);
                if (item != null && url.equals(item.optString("url"))) wasFavorite |= item.optBoolean("favorite");
            }
            current.put("favorite", wasFavorite);
            next.put(current);
            for (int i = 0; i < previous.length() && next.length() < 30; i++) {
                JSONObject item = previous.optJSONObject(i);
                if (item != null && !url.equals(item.optString("url"))) next.put(item);
            }
            prefs(context).edit().putString(HISTORY, next.toString()).apply();
        } catch (Exception ignored) { }
    }

    static JSONArray all(Context context) {
        try { return new JSONArray(prefs(context).getString(HISTORY, "[]")); }
        catch (Exception e) { return new JSONArray(); }
    }

    static List<String> hosts(Context context) {
        List<String> result = new ArrayList<>();
        JSONArray items = all(context);
        for (int i = 0; i < items.length(); i++) {
            JSONObject item = items.optJSONObject(i);
            if (item != null) result.add(item.optString("title"));
        }
        return result;
    }
}
