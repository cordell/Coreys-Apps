package com.coreytv.app;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.MediaController;
import android.widget.VideoView;
import android.widget.Toast;

public class MediaActivity extends Activity {
    private VideoView player;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        String url = getIntent().getStringExtra("url");
        String title = getIntent().getStringExtra("title");
        if (!MediaCatalog.validUrl(url)) { finish(); return; }
        LinearLayout root = Ui.vertical(this);
        root.setBackgroundColor(Ui.BACKGROUND);
        root.addView(Ui.text(this, title == null ? "CoreyTV player" : title, 20, Ui.TEXT, true));
        Ui.buttons(this, root,
            Ui.button(this, "‹ Library", v -> finish()),
            Ui.button(this, "↗ Open in another player", v -> {
                try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }
                catch (Exception e) { Toast.makeText(this, "No suitable player installed", Toast.LENGTH_SHORT).show(); }
            }));
        Ui.buttons(this, root,
            Ui.button(this, "« 10s", v -> seekBy(-10000)),
            Ui.button(this, "▶ / ❚❚", v -> togglePlayback()),
            Ui.button(this, "+30s »", v -> seekBy(30000)));
        player = new VideoView(this);
        root.addView(player, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        setContentView(root);
        MediaController controls = new MediaController(this);
        controls.setAnchorView(player);
        player.setMediaController(controls);
        player.setVideoURI(Uri.parse(url));
        player.setOnPreparedListener(mp -> { player.start(); controls.show(3000); });
        player.setOnCompletionListener(mp -> controls.show(0));
        player.setOnErrorListener((mp, what, extra) -> {
            Toast.makeText(this, "This file couldn't play. Try Open in another player.", Toast.LENGTH_LONG).show();
            return true;
        });
        player.requestFocus();
    }

    private void seekBy(int millis) {
        if (player == null || (millis > 0 && !player.canSeekForward())
            || (millis < 0 && !player.canSeekBackward())) return;
        player.seekTo(Math.max(0, player.getCurrentPosition() + millis));
    }

    private void togglePlayback() {
        if (player == null) return;
        if (player.isPlaying()) player.pause();
        else player.start();
    }

    @Override public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE || keyCode == KeyEvent.KEYCODE_MEDIA_PLAY
            || keyCode == KeyEvent.KEYCODE_MEDIA_PAUSE) {
            togglePlayback();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }
    @Override protected void onPause() {
        if (player != null) player.pause();
        super.onPause();
    }
    @Override protected void onDestroy() {
        if (player != null) player.stopPlayback();
        super.onDestroy();
    }
}
