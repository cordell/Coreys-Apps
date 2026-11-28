package com.corey.browser;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.webkit.CookieManager;
import android.webkit.SslErrorHandler;
import android.net.http.SslError;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebStorage;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.URLUtil;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;

public final class CoreyBrowserActivity extends Activity {
    private static final int VOICE_REQUEST = 57;
    private static final int BACKGROUND = Color.rgb(12, 23, 39);
    private static final int PANEL = Color.rgb(26, 46, 62);
    private static final int TEXT = Color.rgb(238, 248, 252);
    private static final int MUTED = Color.rgb(158, 186, 201);
    private static final int ACCENT = Color.rgb(49, 225, 187);
    private static final int MAX_TABS = 5;

    private final ArrayList<BrowserTab> tabs = new ArrayList<>();
    private int selectedTab = -1;
    private LinearLayout chrome;
    private FrameLayout pageHost;
    private EditText address;
    private TextView status;
    private ProgressBar loading;
    private Button tabsButton;
    private View fullScreenVideo;
    private WebChromeClient.CustomViewCallback fullScreenCallback;

    private static final class BrowserTab {
        final WebView view;
        String title = "New tab";
        BrowserTab(WebView view) { this.view = view; }
    }

    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        getWindow().setStatusBarColor(BACKGROUND);
        getWindow().setNavigationBarColor(BACKGROUND);
        buildScreen();
        newTab(null);
        openFromIntent(getIntent());
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        openFromIntent(intent);
    }

    private void openFromIntent(Intent intent) {
        if (intent == null) return;
        String candidate = null;
        if (Intent.ACTION_VIEW.equals(intent.getAction()) && intent.getData() != null)
            candidate = intent.getData().toString();
        else if (Intent.ACTION_SEND.equals(intent.getAction()))
            candidate = intent.getStringExtra(Intent.EXTRA_TEXT);
        if (candidate != null && !candidate.trim().isEmpty()) {
            String value = candidate.trim();
            if (value.contains(" ") && value.contains("http")) {
                int start = value.indexOf("http");
                int end = value.indexOf(' ', start);
                if (start >= 0) value = end > start ? value.substring(start, end) : value.substring(start);
            }
            navigate(value);
        }
    }

    private void buildScreen() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BACKGROUND);
        setContentView(root);

        chrome = new LinearLayout(this);
        chrome.setOrientation(LinearLayout.VERTICAL);
        chrome.setPadding(dp(12), dp(9), dp(12), dp(6));
        chrome.setBackgroundColor(BACKGROUND);
        root.addView(chrome, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout addressRow = new LinearLayout(this);
        addressRow.setGravity(Gravity.CENTER_VERTICAL);
        chrome.addView(addressRow, new LinearLayout.LayoutParams(-1, -2));

        TextView logo = new TextView(this);
        logo.setText("CB  ");
        logo.setTextColor(ACCENT);
        logo.setTextSize(22);
        logo.setTypeface(null, 1);
        addressRow.addView(logo);

        address = new EditText(this);
        address.setSingleLine(true);
        address.setTextColor(TEXT);
        address.setHintTextColor(MUTED);
        address.setHint("URL or search — 127.0.0.1:8765/health works directly");
        address.setTextSize(17);
        address.setPadding(dp(16), dp(12), dp(16), dp(12));
        address.setBackground(shape(PANEL, dp(12)));
        address.setSelectAllOnFocus(true);
        address.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_URI);
        address.setImeOptions(EditorInfo.IME_ACTION_GO);
        address.setOnEditorActionListener((view, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_GO || (event != null
                && event.getKeyCode() == KeyEvent.KEYCODE_ENTER && event.getAction() == KeyEvent.ACTION_DOWN)) {
                navigate(address.getText().toString());
                return true;
            }
            return false;
        });
        addressRow.addView(address, new LinearLayout.LayoutParams(0, dp(55), 1));
        addressRow.addView(button("GO", () -> navigate(address.getText().toString()), true));
        addressRow.addView(button("🎙", this::voice, false));

        HorizontalScrollView scroller = new HorizontalScrollView(this);
        scroller.setHorizontalScrollBarEnabled(false);
        chrome.addView(scroller, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout nav = new LinearLayout(this);
        nav.setGravity(Gravity.CENTER_VERTICAL);
        nav.setPadding(0, dp(7), 0, dp(3));
        scroller.addView(nav);
        nav.addView(button("◀ Back", this::back, false));
        nav.addView(button("Forward ▶", this::forward, false));
        nav.addView(button("↻ Reload", this::reload, false));
        nav.addView(button("⌂ Home", this::home, false));
        nav.addView(button("☆ Save", this::bookmarkCurrent, false));
        nav.addView(button("★ Bookmarks", this::showBookmarks, false));
        tabsButton = button("Tabs (1)", this::showTabs, false);
        nav.addView(tabsButton);
        nav.addView(button("▲ Page", () -> scrollPage(false), false));
        nav.addView(button("▼ Page", () -> scrollPage(true), false));
        nav.addView(button("⋮ More", this::showMore, false));

        loading = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        loading.setMax(100);
        loading.setProgressTintList(ColorStateList.valueOf(ACCENT));
        loading.setVisibility(View.GONE);
        chrome.addView(loading, new LinearLayout.LayoutParams(-1, dp(3)));

        status = new TextView(this);
        status.setText("Ready. Enter an address above, then press GO.");
        status.setTextColor(MUTED);
        status.setTextSize(13);
        status.setPadding(dp(3), dp(2), 0, dp(4));
        chrome.addView(status);

        pageHost = new FrameLayout(this);
        root.addView(pageHost, new LinearLayout.LayoutParams(-1, 0, 1));
    }

    private Button button(String label, Runnable action, boolean primary) {
        Button result = new Button(this);
        result.setText(label);
        result.setAllCaps(false);
        result.setTextSize(15);
        result.setTypeface(null, 1);
        result.setTextColor(primary ? BACKGROUND : TEXT);
        result.setMinWidth(dp(primary ? 82 : 80));
        result.setMinHeight(dp(52));
        result.setPadding(dp(12), dp(8), dp(12), dp(8));
        result.setBackground(shape(primary ? ACCENT : PANEL, dp(10)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, dp(53));
        lp.setMargins(dp(4), 0, dp(4), 0);
        result.setLayoutParams(lp);
        result.setOnClickListener(v -> action.run());
        result.setOnFocusChangeListener((v, focused) -> {
            result.setBackground(shape(focused ? Color.WHITE : (primary ? ACCENT : PANEL), dp(10)));
            result.setTextColor(focused ? BACKGROUND : (primary ? BACKGROUND : TEXT));
        });
        return result;
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable background = new GradientDrawable();
        background.setColor(color);
        background.setCornerRadius(radius);
        return background;
    }

    private int dp(int size) {
        return (int) (getResources().getDisplayMetrics().density * size + .5f);
    }

    private WebView active() {
        return selectedTab >= 0 && selectedTab < tabs.size() ? tabs.get(selectedTab).view : null;
    }

    private void newTab(String url) {
        if (tabs.size() >= MAX_TABS) { toast("Maximum " + MAX_TABS + " tabs; close one first"); return; }
        WebView view = new WebView(this);
        configureWebView(view);
        BrowserTab tab = new BrowserTab(view);
        tabs.add(tab);
        pageHost.addView(view, new FrameLayout.LayoutParams(-1, -1));
        selectTab(tabs.size() - 1);
        if (url == null) loadHome(view);
        else view.loadUrl(url);
    }

    private void selectTab(int index) {
        selectedTab = index;
        for (int i = 0; i < tabs.size(); i++)
            tabs.get(i).view.setVisibility(i == selectedTab ? View.VISIBLE : View.GONE);
        tabsButton.setText("Tabs (" + tabs.size() + ")");
        WebView view = active();
        if (view != null) updateAddress(view.getUrl());
    }

    private void configureWebView(WebView view) {
        view.setBackgroundColor(Color.rgb(17, 27, 44));
        view.setFocusable(true);
        view.setFocusableInTouchMode(true);
        WebSettings settings = view.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setSupportZoom(true);
        settings.setBuiltInZoomControls(true);
        settings.setDisplayZoomControls(false);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setMediaPlaybackRequiresUserGesture(true);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        if (android.os.Build.VERSION.SDK_INT >= 26) settings.setSafeBrowsingEnabled(true);
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(view, true);

        view.setWebViewClient(new WebViewClient() {
            @Override public void onPageStarted(WebView page, String url, android.graphics.Bitmap icon) {
                if (page == active()) {
                    updateAddress(url);
                    status.setText("Loading…");
                    loading.setVisibility(View.VISIBLE);
                }
            }

            @Override public void onPageFinished(WebView page, String url) {
                if (page == active()) {
                    updateAddress(url);
                    status.setText(page.getTitle() == null ? "Ready" : page.getTitle());
                    loading.setVisibility(View.GONE);
                }
            }

            @Override public void onReceivedError(WebView page, WebResourceRequest request, WebResourceError error) {
                if (request.isForMainFrame() && page == active())
                    status.setText("Page error: " + error.getDescription());
            }

            @Override public void onReceivedSslError(WebView page, SslErrorHandler handler, SslError error) {
                handler.cancel();
                if (page == active()) status.setText("Security warning: page certificate invalid. Connection stopped.");
            }

            @Override public boolean shouldOverrideUrlLoading(WebView page, WebResourceRequest request) {
                return openExternalScheme(request.getUrl());
            }
        });

        view.setWebChromeClient(new WebChromeClient() {
            @Override public void onProgressChanged(WebView page, int value) {
                if (page != active()) return;
                loading.setProgress(value);
                if (value >= 100) loading.setVisibility(View.GONE);
                else loading.setVisibility(View.VISIBLE);
            }

            @Override public void onReceivedTitle(WebView page, String title) {
                for (BrowserTab tab : tabs) if (tab.view == page) tab.title = title;
            }

            @Override public void onShowCustomView(View custom, CustomViewCallback callback) {
                showFullScreen(custom, callback);
            }

            @Override public void onHideCustomView() { hideFullScreen(); }
        });

        view.setDownloadListener((url, userAgent, disposition, type, length) -> download(url, userAgent, disposition, type));
    }

    private boolean openExternalScheme(Uri uri) {
        String scheme = uri == null ? "" : uri.getScheme();
        if (scheme == null || scheme.equalsIgnoreCase("https") || scheme.equalsIgnoreCase("http")) return false;
        try {
            if ("intent".equalsIgnoreCase(scheme)) {
                Intent intent = Intent.parseUri(uri.toString(), Intent.URI_INTENT_SCHEME);
                intent.addCategory(Intent.CATEGORY_BROWSABLE);
                intent.setComponent(null);
                startActivity(intent);
            } else if ("mailto".equalsIgnoreCase(scheme) || "tel".equalsIgnoreCase(scheme)
                || "market".equalsIgnoreCase(scheme)) {
                startActivity(new Intent(Intent.ACTION_VIEW, uri));
            }
        } catch (Exception e) { toast("No app can open that link"); }
        return true;
    }

    private void navigate(String input) {
        String url = AddressParser.resolve(input);
        if (url.isEmpty()) { toast("Type an address or search first"); return; }
        if (active() != null) {
            address.clearFocus();
            active().loadUrl(url);
            active().requestFocus();
        }
    }

    private void updateAddress(String url) {
        if (url == null || url.startsWith("data:") || url.startsWith("about:")) address.setText("");
        else address.setText(url);
    }

    private void back() {
        WebView page = active();
        if (page != null && page.canGoBack()) page.goBack();
        else toast("No earlier page");
    }

    private void forward() {
        WebView page = active();
        if (page != null && page.canGoForward()) page.goForward();
        else toast("No next page");
    }

    private void reload() { if (active() != null) active().reload(); }
    private void home() { if (active() != null) loadHome(active()); }
    private void scrollPage(boolean down) {
        if (active() != null) {
            if (down) active().pageDown(false);
            else active().pageUp(false);
        }
    }

    private void loadHome(WebView page) {
        String pageHtml = "<!doctype html><html><head><meta name='viewport' content='width=device-width, initial-scale=1'>"
            + "<style>body{font:18px system-ui;background:#111b2c;color:#eaf8fa;padding:6vw;max-width:950px;margin:auto}"
            + "h1{font-size:44px;margin:5px 0;color:#31e1bb}p{color:#b5c9d5;line-height:1.5}"
            + "a{display:inline-block;text-decoration:none;color:#071b26;background:#31e1bb;padding:16px 23px;"
            + "border-radius:12px;margin:8px 8px 8px 0;font-weight:bold}"
            + "code{color:#31e1bb;font-size:18px}small{color:#9cb3c6}</style></head><body>"
            + "<h1>CoreyBrowser 🌐</h1><p>A browser made for your Shield remote. "
            + "Type a URL in the top bar and hit <strong>GO</strong>. Addresses stay addresses—no forced Google searches.</p>"
            + "<a href='http://127.0.0.1:8765/health'>Test CoreyTV receiver</a>"
            + "<a href='https://www.youtube.com/'>YouTube</a>"
            + "<a href='https://www.google.com/'>Google</a>"
            + "<a href='https://archive.org/'>Internet Archive</a>"
            + "<p>Local network shortcut: <code>127.0.0.1:8765/health</code></p>"
            + "<small>Downloads use Android Download Manager. Some paid streaming sites require their official apps.</small>"
            + "</body></html>";
        page.loadDataWithBaseURL(null, pageHtml, "text/html", "UTF-8", null);
        if (page == active()) { address.setText(""); status.setText("Home"); }
    }

    private void showTabs() {
        String[] labels = new String[tabs.size()];
        for (int i = 0; i < tabs.size(); i++) {
            String title = tabs.get(i).title;
            labels[i] = (i == selectedTab ? "● " : "   ") + (title == null ? "Tab " + (i + 1) : title);
        }
        new AlertDialog.Builder(this).setTitle("Open tabs")
            .setItems(labels, (dialog, index) -> selectTab(index))
            .setPositiveButton("+ New tab", (dialog, which) -> newTab(null))
            .setNeutralButton("Close current", (dialog, which) -> closeTab())
            .setNegativeButton("Cancel", null).show();
    }

    private void closeTab() {
        if (tabs.size() == 1) { home(); return; }
        BrowserTab closed = tabs.remove(selectedTab);
        pageHost.removeView(closed.view);
        closed.view.destroy();
        selectTab(Math.min(selectedTab, tabs.size() - 1));
    }

    private void bookmarkCurrent() {
        WebView page = active();
        if (page == null || page.getUrl() == null || !page.getUrl().startsWith("http")) {
            toast("Open a website first"); return;
        }
        try {
            JSONArray old = bookmarks();
            JSONArray next = new JSONArray();
            JSONObject current = new JSONObject();
            current.put("url", page.getUrl());
            current.put("title", page.getTitle() == null ? page.getUrl() : page.getTitle());
            next.put(current);
            for (int i = 0; i < old.length() && next.length() < 25; i++) {
                JSONObject item = old.optJSONObject(i);
                if (item != null && !page.getUrl().equals(item.optString("url"))) next.put(item);
            }
            getPreferences(MODE_PRIVATE).edit().putString("bookmarks", next.toString()).apply();
            toast("Saved to bookmarks");
        } catch (Exception e) { toast("Could not save bookmark"); }
    }

    private JSONArray bookmarks() {
        try { return new JSONArray(getPreferences(MODE_PRIVATE).getString("bookmarks", "[]")); }
        catch (Exception e) { return new JSONArray(); }
    }

    private void showBookmarks() {
        JSONArray items = bookmarks();
        if (items.length() == 0) { toast("No bookmarks yet; press ☆ Save on a website"); return; }
        String[] names = new String[items.length()];
        for (int i = 0; i < names.length; i++) {
            JSONObject item = items.optJSONObject(i);
            names[i] = item == null ? "Unknown" : item.optString("title", item.optString("url"));
        }
        new AlertDialog.Builder(this).setTitle("Bookmarks")
            .setItems(names, (dialog, which) -> {
                JSONObject item = items.optJSONObject(which);
                if (item != null) navigate(item.optString("url"));
            }).setNegativeButton("Close", null).show();
    }

    private void showMore() {
        String[] options = { "Open page in another app", "Copy URL", "Share URL", "Downloads", "Clear cookies, cache & history" };
        new AlertDialog.Builder(this).setTitle("More tools").setItems(options, (dialog, which) -> {
            WebView page = active();
            String url = page == null ? null : page.getUrl();
            switch (which) {
                case 0:
                    if (url != null && url.startsWith("http")) {
                        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }
                        catch (Exception e) { toast("No external app found"); }
                    }
                    break;
                case 1:
                    if (url != null) {
                        ClipboardManager clip = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                        clip.setPrimaryClip(ClipData.newPlainText("URL", url));
                        toast("URL copied");
                    }
                    break;
                case 2:
                    if (url != null) {
                        Intent share = new Intent(Intent.ACTION_SEND);
                        share.setType("text/plain");
                        share.putExtra(Intent.EXTRA_TEXT, url);
                        startActivity(Intent.createChooser(share, "Share page"));
                    }
                    break;
                case 3:
                    try { startActivity(new Intent(DownloadManager.ACTION_VIEW_DOWNLOADS)); }
                    catch (Exception e) { toast("Open your Shield's Downloads or file manager"); }
                    break;
                case 4: confirmClearData(); break;
            }
        }).show();
    }

    private void confirmClearData() {
        new AlertDialog.Builder(this).setTitle("Clear browsing data?")
            .setMessage("Clear website cookies, storage, cache and page history? This signs you out of websites. Bookmarks stay saved.")
            .setPositiveButton("Clear", (dialog, which) -> {
                CookieManager.getInstance().removeAllCookies(null);
                CookieManager.getInstance().flush();
                WebStorage.getInstance().deleteAllData();
                for (BrowserTab tab : tabs) {
                    tab.view.clearCache(true);
                    tab.view.clearHistory();
                }
                toast("Browsing data cleared; bookmarks kept");
            }).setNegativeButton("Cancel", null).show();
    }

    private void download(String url, String userAgent, String disposition, String mimeType) {
        if (url == null || !(url.startsWith("https://") || url.startsWith("http://"))) {
            toast("Unsupported download link"); return;
        }
        try {
            DownloadManager.Request request = new DownloadManager.Request(Uri.parse(url));
            String filename = URLUtil.guessFileName(url, disposition, mimeType);
            request.setTitle(filename);
            request.setDescription("CoreyBrowser download");
            if (mimeType != null) request.setMimeType(mimeType);
            request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            if (userAgent != null) request.addRequestHeader("User-Agent", userAgent);
            String cookies = CookieManager.getInstance().getCookie(url);
            if (cookies != null) request.addRequestHeader("Cookie", cookies);
            DownloadManager manager = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
            manager.enqueue(request);
            toast("Downloading " + filename + " — check Downloads");
        } catch (Exception e) { toast("Download failed: " + e.getMessage()); }
    }

    private void showFullScreen(View content, WebChromeClient.CustomViewCallback callback) {
        if (fullScreenVideo != null) { callback.onCustomViewHidden(); return; }
        fullScreenVideo = content;
        fullScreenCallback = callback;
        chrome.setVisibility(View.GONE);
        if (active() != null) active().setVisibility(View.INVISIBLE);
        pageHost.addView(content, new FrameLayout.LayoutParams(-1, -1));
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
    }

    private void hideFullScreen() {
        if (fullScreenVideo == null) return;
        pageHost.removeView(fullScreenVideo);
        fullScreenVideo = null;
        if (fullScreenCallback != null) fullScreenCallback.onCustomViewHidden();
        fullScreenCallback = null;
        chrome.setVisibility(View.VISIBLE);
        if (active() != null) active().setVisibility(View.VISIBLE);
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
    }

    private void voice() {
        try {
            Intent request = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            request.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            request.putExtra(RecognizerIntent.EXTRA_PROMPT, "Say a website or search");
            startActivityForResult(request, VOICE_REQUEST);
        } catch (Exception e) { toast("Voice recognition unavailable; use remote keyboard"); }
    }

    @Override protected void onActivityResult(int code, int result, Intent intent) {
        super.onActivityResult(code, result, intent);
        if (code == VOICE_REQUEST && result == RESULT_OK && intent != null) {
            ArrayList<String> words = intent.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (words != null && !words.isEmpty()) {
                address.setText(words.get(0));
                navigate(words.get(0));
            }
        }
    }

    @Override public void onBackPressed() {
        if (fullScreenVideo != null) hideFullScreen();
        else if (active() != null && active().canGoBack()) active().goBack();
        else super.onBackPressed();
    }

    @Override protected void onPause() {
        super.onPause();
        if (active() != null) active().onPause();
    }

    @Override protected void onResume() {
        super.onResume();
        if (active() != null) active().onResume();
    }

    @Override protected void onDestroy() {
        for (BrowserTab tab : tabs) {
            pageHost.removeView(tab.view);
            tab.view.destroy();
        }
        tabs.clear();
        super.onDestroy();
    }

    private void toast(String text) { Toast.makeText(this, text, Toast.LENGTH_LONG).show(); }
}
