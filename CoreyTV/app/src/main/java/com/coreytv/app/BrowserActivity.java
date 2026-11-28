package com.coreytv.app;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class BrowserActivity extends Activity {
    private WebView web;
    private TextView title;
    private LinearLayout root;
    private View fullscreenVideo;
    private WebChromeClient.CustomViewCallback fullscreenCallback;
    private String lastTitle = "Web media";

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        String url = getIntent().getStringExtra("url");
        if (!MediaCatalog.validUrl(url)) { finish(); return; }
        boolean playerMode = getIntent().getBooleanExtra("player_mode", false);
        root = Ui.vertical(this);
        root.setPadding(Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 8));
        root.setBackgroundColor(Ui.BACKGROUND);
        title = Ui.text(this, playerMode ? "CoreyTV web player" : "Search and explore media", 18, Ui.ACCENT, true);
        root.addView(title);
        if (playerMode) {
            Ui.buttons(this, root,
                Ui.button(this, "‹ Back", v -> { if (web.canGoBack()) web.goBack(); else finish(); }),
                Ui.button(this, "☆ Save", v -> saveCurrent()),
                Ui.button(this, "↗ External", v -> external()));
        } else {
            Ui.buttons(this, root,
                Ui.button(this, "‹ Back", v -> { if (web.canGoBack()) web.goBack(); else finish(); }),
                Ui.button(this, "▶ Watch", v -> openCurrent()),
                Ui.button(this, "☆ Save", v -> saveCurrent()),
                Ui.button(this, "↗ External", v -> external()));
        }
        if (!getPackageManager().hasSystemFeature("android.software.leanback"))
            Ui.buttons(this, root, Ui.button(this, "⇢ Send to Shield", v -> sendCurrent()));
        web = new WebView(this);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setAllowFileAccess(false);
        web.getSettings().setAllowContentAccess(false);
        web.setWebViewClient(new WebViewClient());
        web.setWebChromeClient(new WebChromeClient() {
            @Override public void onReceivedTitle(WebView view, String newTitle) {
                if (newTitle != null && !newTitle.isEmpty()) {
                    lastTitle = newTitle;
                    title.setText(newTitle.length() > 65 ? newTitle.substring(0, 62) + "…" : newTitle);
                }
            }
            @Override public void onShowCustomView(View view, CustomViewCallback callback) {
                if (fullscreenVideo != null) {
                    callback.onCustomViewHidden();
                    return;
                }
                fullscreenVideo = view;
                fullscreenCallback = callback;
                FrameLayout content = findViewById(android.R.id.content);
                root.setVisibility(View.GONE);
                content.addView(fullscreenVideo, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
                getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
            }
            @Override public void onHideCustomView() { exitFullscreen(); }
        });
        root.addView(web, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        setContentView(root);
        web.loadUrl(url);
    }

    private void exitFullscreen() {
        if (fullscreenVideo == null) return;
        FrameLayout content = findViewById(android.R.id.content);
        content.removeView(fullscreenVideo);
        fullscreenVideo = null;
        root.setVisibility(View.VISIBLE);
        getWindow().getDecorView().setSystemUiVisibility(0);
        WebChromeClient.CustomViewCallback callback = fullscreenCallback;
        fullscreenCallback = null;
        if (callback != null) callback.onCustomViewHidden();
    }

    private void openCurrent() {
        String url = web.getUrl();
        if (!MediaCatalog.validUrl(url)) return;
        MediaCatalog.openWithChoice(this, url, lastTitle);
    }

    private void saveCurrent() {
        String url = web.getUrl();
        if (!MediaCatalog.validUrl(url)) return;
        MediaCatalog.save(this, lastTitle, url, true);
        Toast.makeText(this, "Saved", Toast.LENGTH_SHORT).show();
    }

    private void external() {
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(web.getUrl()))); }
        catch (Exception e) { Toast.makeText(this, "No browser/player available", Toast.LENGTH_SHORT).show(); }
    }

    private void sendCurrent() {
        String current = web.getUrl();
        if (!MediaCatalog.validUrl(current)) return;
        String ip = MediaCatalog.prefs(this).getString("shield_ip", "");
        String pin = MediaCatalog.prefs(this).getString("pair_pin", "");
        ShieldBridge.send(ip, pin, current, lastTitle, error -> {
            Toast.makeText(this, error == null ? "Sent to Shield ✓" : error,
                Toast.LENGTH_LONG).show();
            if (error == null) MediaCatalog.save(this, lastTitle, current, false);
        });
    }

    @Override public void onBackPressed() {
        if (fullscreenVideo != null) exitFullscreen();
        else if (web != null && web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }

    @Override protected void onPause() {
        if (web != null) web.onPause();
        super.onPause();
    }

    @Override protected void onResume() {
        super.onResume();
        if (web != null) web.onResume();
    }

    @Override protected void onDestroy() {
        exitFullscreen();
        if (web != null) web.destroy();
        super.onDestroy();
    }
}
