# CoreyBrowser 0.1 — NVIDIA Shield / Android browser

CoreyBrowser is a standalone remote-friendly browser designed for Android TV and NVIDIA Shield, with the same APK also usable on Android phones. It uses the device's Android System WebView, rather than including a Chromium engine.

## Features

- Real address field and prominent GO button. Literal local IPs and `localhost` use `http://` automatically; domain names default to `https://`; ordinary words become Google searches.
- D-pad-focusable navigation controls: Back, Forward, Reload, Home, Save bookmark, Bookmarks, Tabs, Page Up, Page Down, More.
- Five-tab limit to reduce Shield memory consumption.
- System speech recognition (the remote's dedicated microphone key may still launch the system Assistant).
- DownloadManager integration for APK, image, and other HTTP(S) downloads; files are managed by Android's Downloads system.
- Full-screen HTML5 video handling, zoom controls, JavaScript, DOM storage and cookies.
- No ad SDKs, analytics, trackers, app-managed account credentials, location access, camera access, or direct microphone permission.
- Clear browsing data option deletes cookies, WebView local storage, cache, and page history while keeping bookmarks.
- Home-screen shortcut to `http://127.0.0.1:8765/health` to diagnose CoreyTV's local receiver.

## Known limits

- Some video services require a dedicated app for DRM playback, and some identity providers disallow login within Android WebView. The browser cannot bypass those restrictions.
- Websites themselves can set cookies or collect usage data. CoreyBrowser does not offer a separate private/incognito profile in v0.1.
- Download completion and installation are managed by Android; installing APKs may require enabling unknown-source installation for your browser or file manager.
- Localhost testing requires CoreyTV to stay running in the background. If the Shield closes CoreyTV to reclaim memory, the listener will stop.
- Hardware behavior on an NVIDIA Shield has not yet been verified; the APK has been compiled/signed and the URL parser has unit tests.

## Build

`COREY_ANDROID_SDK=/path/to/sdk bash ./build-apk.sh` (Android SDK platform/build-tools 35, Java 17+). Output: `build/CoreyBrowser.apk`.

The development signing key under `signing/` is private and must be preserved to install future upgrades over this build. Do not publish the private source backup containing this key.
