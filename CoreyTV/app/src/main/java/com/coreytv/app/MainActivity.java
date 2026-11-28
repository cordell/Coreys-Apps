package com.coreytv.app;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.graphics.Color;
import android.net.Uri;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.view.inputmethod.EditorInfo;
import org.json.JSONArray;
import org.json.JSONObject;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends Activity {
    private static final int SPEECH_REQUEST = 25;
    private static final int AUDIO_PERMISSION_REQUEST = 26;
    private static final Pattern LINK_PATTERN = Pattern.compile("https?://[^\\s]+", Pattern.CASE_INSENSITIVE);
    private boolean isTv;
    private EditText queryField;
    private EditText urlField;
    private EditText ipField;
    private EditText pinField;
    private TextView receiverStatusView;
    private TextView pairingStatusView;
    private TextView voiceStatusView;
    private SpeechRecognizer speechRecognizer;
    private String receiverStatus = "Starting receiver…";
    private boolean receiverListening;
    private ShieldBridge receiver;
    private String pendingLink;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        isTv = getPackageManager().hasSystemFeature(PackageManager.FEATURE_LEANBACK);
        if (!MediaCatalog.prefs(this).getBoolean("seeded", false)) {
            MediaCatalog.save(this, "Tosh.0 — wheelchair elevator breakdown (6:24)",
                "https://pluto.tv/us/shows/1560012/episode/5d41fa54f6aea5174107d822/", true);
            MediaCatalog.prefs(this).edit().putBoolean("seeded", true).apply();
        }
        if (isTv) {
            String pin = MediaCatalog.prefs(this).getString("shield_pin", "");
            if (!pin.matches("[0-9]{6}")) {
                pin = Integer.toString(100000 + new SecureRandom().nextInt(900000));
                MediaCatalog.prefs(this).edit().putString("shield_pin", pin).apply();
            }
            receiver = new ShieldBridge();
            receiver.start(pin, (title, url) -> {
                Toast.makeText(this, "Opening from phone", Toast.LENGTH_SHORT).show();
                MediaCatalog.openWithChoice(this, url, title == null ? "From phone" : title);
            }, (listening, message) -> {
                receiverListening = listening;
                receiverStatus = message;
                if (receiverStatusView != null) updateReceiverStatus();
            });
        }
        pendingLink = sharedLink(getIntent());
        render();
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        String link = sharedLink(intent);
        if (link != null) {
            pendingLink = link;
            if (urlField != null) urlField.setText(link);
            Toast.makeText(this, "Media link ready", Toast.LENGTH_SHORT).show();
        }
    }

    @Override protected void onStop() {
        stopVoiceRecognition();
        super.onStop();
    }

    @Override protected void onDestroy() {
        stopVoiceRecognition();
        if (receiver != null) receiver.stop();
        super.onDestroy();
    }

    private String sharedLink(Intent intent) {
        if (intent == null) return null;
        String candidate = null;
        if (Intent.ACTION_SEND.equals(intent.getAction())) candidate = intent.getStringExtra(Intent.EXTRA_TEXT);
        else if (Intent.ACTION_VIEW.equals(intent.getAction()) && intent.getData() != null)
            candidate = intent.getData().toString();
        if (candidate == null) return null;
        Matcher match = LINK_PATTERN.matcher(candidate);
        if (!match.find()) return null;
        String url = match.group();
        while (url.endsWith(")") || url.endsWith(",") || url.endsWith("."))
            url = url.substring(0, url.length() - 1);
        return MediaCatalog.validUrl(url) ? url : null;
    }

    private void render() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Ui.BACKGROUND);
        LinearLayout content = Ui.vertical(this);
        int sidePadding = Ui.dp(this, isTv ? 56 : 16);
        content.setPadding(sidePadding, Ui.dp(this, 25), sidePadding, Ui.dp(this, 40));
        scroll.addView(content);
        setContentView(scroll);

        content.addView(Ui.text(this, "CoreyTV v0.4  ▶", isTv ? 39 : 31, Ui.ACCENT, true));
        content.addView(Ui.text(this, isTv ? "Your TV. The whole media web." : "Find it. Watch it. Send it to Shield.",
            isTv ? 19 : 16, Ui.SUBTLE, false));

        LinearLayout search = Ui.panel(this);
        search.addView(Ui.text(this, "Find something good", 23, Ui.TEXT, true));
        search.addView(Ui.text(this, "Search specific services or explore the wider web for video and audio.", 14, Ui.SUBTLE, false));
        queryField = Ui.input(this, "Movie clip, song, live performance, documentary...");
        queryField.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        queryField.setOnEditorActionListener((view, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) { find("smart"); return true; }
            return false;
        });
        search.addView(queryField);
        Ui.buttons(this, search,
            Ui.button(this, "🎙 Voice", v -> voiceSearch()),
            Ui.button(this, "✨ Smart Search", v -> find("smart")),
            Ui.button(this, "🌐 Deep web", v -> find("web")));
        voiceStatusView = Ui.text(this, "Voice: select 🎙 Voice and speak into your remote or phone.", 13, Ui.SUBTLE, false);
        search.addView(voiceStatusView);
        Ui.buttons(this, search,
            Ui.button(this, "▶ YouTube", v -> find("youtube")),
            Ui.button(this, "♫ YouTube Music", v -> find("music")));
        Ui.buttons(this, search,
            Ui.button(this, "Vimeo", v -> find("vimeo")),
            Ui.button(this, "Bing Videos", v -> find("bing")),
            Ui.button(this, "Archive", v -> find("archive")));
        Ui.buttons(this, search,
            Ui.button(this, "SoundCloud", v -> find("soundcloud")),
            Ui.button(this, "Bandcamp", v -> find("bandcamp")));
        Ui.buttons(this, search,
            Ui.button(this, "Podcasts", v -> find("podcasts")),
            Ui.button(this, "Twitch", v -> find("twitch")));
        content.addView(search);

        LinearLayout services = Ui.panel(this);
        services.addView(Ui.text(this, "Your streaming accounts", 22, Ui.TEXT, true));
        services.addView(Ui.text(this,
            "Sign in through each provider's official app. CoreyTV doesn't handle passwords or copy account history.",
            14, Ui.SUBTLE, false));
        Ui.buttons(this, services,
            Ui.button(this, "▶ YouTube Premium", v -> ServiceLauncher.home(this, "youtube")),
            Ui.button(this, "♫ YouTube Music", v -> ServiceLauncher.home(this, "music")));
        Ui.buttons(this, services,
            Ui.button(this, "Netflix", v -> ServiceLauncher.home(this, "netflix")),
            Ui.button(this, "Paramount+", v -> ServiceLauncher.home(this, "paramount")));
        services.addView(Ui.text(this,
            "Choose how to play each link: CoreyTV's built-in player, or an external app. YouTube Premium works through YouTube's signed-in app; private embeds may show ads. Netflix and Paramount+ need their own apps for protected video.",
            13, Ui.SUBTLE, false));
        content.addView(services);

        LinearLayout manual = Ui.panel(this);
        manual.addView(Ui.text(this, "Got a media link?", 22, Ui.TEXT, true));
        manual.addView(Ui.text(this, "Paste any HTTPS video, song, or streaming-page URL.", 14, Ui.SUBTLE, false));
        urlField = Ui.input(this, "https://...");
        if (pendingLink != null) urlField.setText(pendingLink);
        manual.addView(urlField);
        if (isTv) {
            Ui.buttons(this, manual,
                Ui.button(this, "▶ Watch on Shield", v -> watch()),
                Ui.button(this, "☆ Save", v -> save()));
        } else {
            Ui.buttons(this, manual,
                Ui.button(this, "▶ Watch on Phone", v -> watch()),
                Ui.button(this, "⇢ Send to Shield", v -> send()),
                Ui.button(this, "☆ Save", v -> save()));
        }
        content.addView(manual);

        LinearLayout pairing = Ui.panel(this);
        if (isTv) {
            pairing.addView(Ui.text(this, "Shield receiver", 21, Ui.TEXT, true));
            receiverStatusView = Ui.text(this, receiverStatus, 17, Ui.SUBTLE, true);
            pairing.addView(receiverStatusView);
            updateReceiverStatus();
            pairing.addView(Ui.text(this, "Shield address: " + ShieldBridge.localIpv4(), 19, Ui.ACCENT, true));
            pairing.addView(Ui.text(this, "Pairing PIN: " + MediaCatalog.prefs(this).getString("shield_pin", ""), 22, Ui.ACCENT, true));
            pairing.addView(Ui.text(this, "Enter this address and PIN on the phone and tap Connect & Test. Keep CoreyTV open here to receive links.", 14, Ui.SUBTLE, false));
        } else {
            pairing.addView(Ui.text(this, "Pair with NVIDIA Shield", 21, Ui.TEXT, true));
            pairing.addView(Ui.text(this, "Get the address and PIN from CoreyTV on your TV. Connect & Test verifies the receiver and PIN over your home network.", 14, Ui.SUBTLE, false));
            ipField = Ui.input(this, "Shield IP — e.g. 192.168.1.80");
            ipField.setText(MediaCatalog.prefs(this).getString("shield_ip", ""));
            pairing.addView(ipField);
            pinField = Ui.input(this, "6-digit PIN shown on TV");
            pinField.setText(MediaCatalog.prefs(this).getString("pair_pin", ""));
            pinField.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
            pairing.addView(pinField);
            Ui.buttons(this, pairing, Ui.button(this, "Connect & Test", v -> testPairing()));
            pairingStatusView = Ui.text(this, "Not tested. Tap Connect & Test.", 15, Ui.SUBTLE, false);
            pairing.addView(pairingStatusView);
        }
        content.addView(pairing);

        LinearLayout saved = Ui.panel(this);
        saved.addView(Ui.text(this, "Recently opened & saved", 21, Ui.TEXT, true));
        JSONArray items = MediaCatalog.all(this);
        if (items.length() == 0) saved.addView(Ui.text(this, "Your media will show up here after you watch or save a link.", 15, Ui.SUBTLE, false));
        for (int i = 0; i < Math.min(items.length(), 12); i++) {
            JSONObject item = items.optJSONObject(i);
            if (item == null) continue;
            String url = item.optString("url");
            String title = item.optString("title", "Saved media");
            boolean favorite = item.optBoolean("favorite", false);
            saved.addView(Ui.text(this, (favorite ? "★ " : "") + title, 15, Ui.TEXT, true));
            saved.addView(Ui.text(this, url.length() > 80 ? url.substring(0, 77) + "…" : url,
                11, Ui.SUBTLE, false));
            if (isTv) Ui.buttons(this, saved,
                Ui.button(this, "Watch", v -> MediaCatalog.openWithChoice(this, url, title)),
                Ui.button(this, "Browse", v -> MediaCatalog.browse(this, url)));
            else Ui.buttons(this, saved,
                Ui.button(this, "Watch", v -> MediaCatalog.openWithChoice(this, url, title)),
                Ui.button(this, "Send", v -> sendUrl(url, title)));
        }
        content.addView(saved);
    }

    private void find(String source) {
        String query = queryField.getText().toString().trim();
        if (query.isEmpty()) { toast("Type a search or use the microphone"); return; }
        if ("smart".equals(source)) {
            String words = " " + query.toLowerCase(java.util.Locale.US) + " ";
            if (words.matches(".*\\b(music|song|album|lyrics|artist|podcast|soundtrack)\\b.*")) source = "music";
            else if (words.contains("full episode") || words.contains("rare") || words.contains("lost")
                || words.contains("deleted") || words.contains("tosh") || words.contains("obscure")) source = "web";
            else source = "youtube";
        }
        MediaCatalog.browse(this, MediaCatalog.queryUrl(source, query));
    }

    private void voiceSearch() {
        if (isTv) {
            if (Build.VERSION.SDK_INT >= 23
                && checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                showVoiceStatus("Allow microphone access to use voice search.");
                requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, AUDIO_PERMISSION_REQUEST);
                return;
            }
            if (SpeechRecognizer.isRecognitionAvailable(this)) {
                startVoiceRecognition();
                return;
            }
        }
        startVoiceActivity();
    }

    private void startVoiceActivity() {
        try {
            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "What would you like to find?");
            startActivityForResult(intent, SPEECH_REQUEST);
            showVoiceStatus("Waiting for Android voice input…");
        } catch (Exception e) {
            showVoiceStatus("No speech recognition service found. Try the keyboard mic or type a search.");
        }
    }

    private void startVoiceRecognition() {
        try {
            stopVoiceRecognition();
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this);
            speechRecognizer.setRecognitionListener(new RecognitionListener() {
                @Override public void onReadyForSpeech(Bundle params) {
                    showVoiceStatus("Listening… speak into your Shield remote.");
                }
                @Override public void onBeginningOfSpeech() { showVoiceStatus("Heard you. Keep talking…"); }
                @Override public void onRmsChanged(float rmsdB) { }
                @Override public void onBufferReceived(byte[] buffer) { }
                @Override public void onEndOfSpeech() { showVoiceStatus("Recognizing…"); }
                @Override public void onError(int error) {
                    showVoiceStatus("Voice recognition error " + error + ". Try 🎙 again or use the keyboard mic.");
                    stopVoiceRecognition();
                }
                @Override public void onResults(Bundle results) {
                    ArrayList<String> phrases = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    stopVoiceRecognition();
                    if (phrases != null && !phrases.isEmpty()) {
                        queryField.setText(phrases.get(0));
                        showVoiceStatus("Searching for: " + phrases.get(0));
                        find("smart");
                    } else showVoiceStatus("Didn't catch that. Try again.");
                }
                @Override public void onPartialResults(Bundle partialResults) {
                    ArrayList<String> phrases = partialResults.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    if (phrases != null && !phrases.isEmpty()) showVoiceStatus("Hearing: " + phrases.get(0));
                }
                @Override public void onEvent(int eventType, Bundle params) { }
            });
            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
            intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
            showVoiceStatus("Starting microphone…");
            speechRecognizer.startListening(intent);
        } catch (Exception e) {
            stopVoiceRecognition();
            showVoiceStatus("Microphone unavailable: " + e.getClass().getSimpleName() + ". Try typing a search.");
        }
    }

    private void stopVoiceRecognition() {
        if (speechRecognizer != null) {
            speechRecognizer.destroy();
            speechRecognizer = null;
        }
    }

    private void showVoiceStatus(String message) {
        if (voiceStatusView != null) voiceStatusView.setText(message);
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == AUDIO_PERMISSION_REQUEST) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED)
                voiceSearch();
            else showVoiceStatus("Microphone permission denied. Voice search needs microphone access.");
        }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == SPEECH_REQUEST && resultCode == RESULT_OK && data != null) {
            ArrayList<String> matches = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (matches != null && !matches.isEmpty()) {
                queryField.setText(matches.get(0));
                showVoiceStatus("Searching for: " + matches.get(0));
                find("smart");
            }
        } else if (requestCode == SPEECH_REQUEST) {
            showVoiceStatus("Voice search canceled. You can try again or use the keyboard mic.");
        }
    }

    private String currentUrl() { return urlField.getText().toString().trim(); }

    private void watch() {
        String url = currentUrl();
        if (!MediaCatalog.validUrl(url)) { toast("Enter a valid http:// or https:// URL"); return; }
        MediaCatalog.openWithChoice(this, url, "Media link");
    }

    private void save() {
        String url = currentUrl();
        if (!MediaCatalog.validUrl(url)) { toast("Enter a valid media link"); return; }
        MediaCatalog.save(this, "Saved media", url, true);
        toast("Added to favorites");
        pendingLink = url;
        render();
    }

    private void send() { sendUrl(currentUrl(), "From CoreyTV phone"); }

    private void updateReceiverStatus() {
        receiverStatusView.setText((receiverListening ? "● " : "⚠ ") + receiverStatus);
        receiverStatusView.setTextColor(receiverListening ? Ui.ACCENT : Ui.SUBTLE);
    }

    private void testPairing() {
        String ip = ipField.getText().toString().trim();
        String pin = pinField.getText().toString().trim();
        pairingStatusView.setText("Testing " + ip + ":" + ShieldBridge.PORT + "…");
        pairingStatusView.setTextColor(Ui.SUBTLE);
        ShieldBridge.test(ip, pin, error -> {
            if (error == null) {
                MediaCatalog.prefs(this).edit().putString("shield_ip", ip)
                    .putString("pair_pin", pin).apply();
                pairingStatusView.setText("✓ Connected. Receiver is reachable and PIN verified.");
                pairingStatusView.setTextColor(Ui.ACCENT);
                toast("Shield pairing verified ✓");
            } else {
                pairingStatusView.setText("Connection failed: " + error);
                pairingStatusView.setTextColor(Color.rgb(255, 150, 120));
                toast("Connection failed: " + error);
            }
        });
    }

    private void sendUrl(String url, String title) {
        String ip = ipField != null ? ipField.getText().toString().trim() : MediaCatalog.prefs(this).getString("shield_ip", "");
        String pin = pinField != null ? pinField.getText().toString().trim() : MediaCatalog.prefs(this).getString("pair_pin", "");
        if (!MediaCatalog.validUrl(url)) { toast("Enter a valid URL first"); return; }
        MediaCatalog.prefs(this).edit().putString("shield_ip", ip).putString("pair_pin", pin).apply();
        ShieldBridge.send(ip, pin, url, title, error -> {
            if (error == null) { MediaCatalog.save(this, title, url, false); toast("Sent to Shield ✓"); }
            else toast("Send failed: " + error);
        });
    }

    private void toast(String value) { Toast.makeText(this, value, Toast.LENGTH_LONG).show(); }
}
