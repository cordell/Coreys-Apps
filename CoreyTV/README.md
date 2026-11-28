# CoreyTV — Android + NVIDIA Shield personal media finder (v0.4)

CoreyTV is a sideloadable personal media launcher for Android phones and Android TV devices (including NVIDIA Shield). The same APK supports both layouts.

## What CoreyTV does

- Search YouTube, YouTube Music, Vimeo, SoundCloud, Bandcamp, Twitch, Internet Archive, podcasts, and broader web video results from inside CoreyTV.
- **Smart Search** guesses whether a query is best handled by YouTube, YouTube Music, or wider web video search; the individual provider buttons remain available.
- Type or dictate a query. On Shield, the in-app 🎙 button requests microphone access the first time and uses Android's speech recognition service directly; on phones it opens the available voice input activity. The remote's global microphone shortcut may still invoke Google Assistant instead of CoreyTV.
- Open search results in an in-app browser, then choose to watch, save, or send the current link.
- Choose playback for each link: the built-in CoreyTV player (native for direct media files; web-based for streaming pages) or an external player/browser. Playback controls on the native player include pause, resume, and seeking.
- Share media URLs from other Android apps into CoreyTV using Android's Share menu.
- Pair the phone with the Shield over your home network by entering the TV's IP address and 6-digit PIN, then tapping **Connect & Test** to verify the actual connection.
- Send a video/music link to the Shield, which opens the chosen player while CoreyTV is running on the TV.
- Maintain local recent links / favorites on each device.
- Includes the Tosh.0 wheelchair-elevator episode from Pluto TV as a starter favorite.
- Offers a **Streaming accounts** hub for YouTube Premium, YouTube Music, Netflix and Paramount+, opening their official signed-in apps.
- When opening an individual YouTube video, offers a choice between Premium playback in YouTube, a privacy-enhanced embedded player in CoreyTV, and the external browser/app. The private option intentionally does not record the video in CoreyTV history and may show ads.

## Important limitations

- YouTube, Spotify, Pluto, Paramount+, and similar providers do not expose arbitrary DRM streams for third-party playback. A streaming webpage may open inside CoreyTV but can still require its official app or an external browser for protected playback.
- YouTube Premium benefits are not guaranteed in private embeds. Official YouTube playback can affect your YouTube account's recommendations unless you manage watch/search history through Google's controls.
- Netflix and Paramount+ playback uses their official DRM-capable apps; CoreyTV does not embed those protected streams.
- Voice search depends on the speech service provided by the device; on some TV firmware the dedicated remote microphone key opens the system Assistant. CoreyTV also offers its own microphone control.
- The TV application must be open to receive a phone-to-Shield send. The phone and Shield must be reachable on the same LAN, with client isolation disabled.
- Internet-wide discovery currently opens focused web search providers. A future edition can integrate licensed search APIs and show aggregated results directly in CoreyTV.
- You cannot assume every web search result contains a directly playable URL. Availability and permission to view content remain subject to its host.

## Pairing

1. Launch CoreyTV on NVIDIA Shield. Note the local IPv4 address and six-digit pairing code shown on screen.
2. Install and launch the same APK on an Android phone and enter the IP address and PIN.
3. Tap **Connect & Test** on the phone. The Shield shows whether its receiver is listening; the phone shows whether the connection and PIN passed verification.
4. Use **Send to Shield** while the TV app is open.

Troubleshooting: While CoreyTV is open on Shield, visit `http://SHIELD-IP:8765/health` in the phone browser (replace `SHIELD-IP` with the address shown on the TV). A working receiver responds `CoreyTV receiver listening on port 8765`. If that address is unreachable, check whether the Shield reports `Listening on port 8765` and whether the devices can communicate across the LAN.

## v0.4 changes

- Every playable link offers a choice between CoreyTV's internal player and an external app or browser.
- Direct media files open CoreyTV's native video player with buttons for seeking and pausing, including support for Shield media keys.
- The internal CoreyTV web player supports fullscreen HTML5 video when the website provides it.
- Shield voice search now has an in-app speech-recognition path with visible microphone/error status and a keyboard fallback if no recognition service is installed.
- YouTube's Premium and private options remain distinct; private views stay out of CoreyTV history.
- Built over the working v0.3 pairing and phone-to-Shield receiver, retaining its PIN and network protocol.

## v0.3 changes

- A real pairing test checks the live Shield receiver and verifies the PIN before marking the pairing successful.
- The Shield reports receiver startup errors rather than silently saying it is ready.
- Phone sends show more specific connection errors.
- Targets Android SDK 35 instead of 28, with the unnecessary direct microphone permission removed.
- Existing installs can update in place using the same app package and signing key, preserving local preferences.

## Build from source

The folder contains a conventional Android Gradle project. Import it into Android Studio and build an APK, or use `./gradlew assembleDebug` if you install an Android Gradle wrapper.

For lightweight offline-ish builds, the included `build-apk.sh` compiles with the Android SDK command-line `aapt2`, `javac`, `d8`, `zipalign`, and `apksigner` (no Gradle). Set `COREY_ANDROID_SDK` to the SDK root and have Java 17+ installed. This is a personal sideload build; preserve the signing keystore if you want future APK updates to install over an earlier version.

The private source backup contains the personal development signing keystore needed to update this APK. Do not publish or share that archive publicly.

## Android permissions

- `INTERNET`: web searches, direct media playback, and local link sends.
- `ACCESS_NETWORK_STATE`: assists display of TV LAN address.
- `RECORD_AUDIO`: requested only when invoking in-app voice search on the Shield.

CoreyTV does not download copyrighted media or bypass streaming providers' DRM or access controls.
