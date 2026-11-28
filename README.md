# Corey's Apps

Personal Android apps for NVIDIA Shield and Android phones.

## Apps

| App | Version | What it does |
| --- | --- | --- |
| [CoreyTV](CoreyTV/README.md) | 0.4 | Media search, voice search, native/web playback, and phone-to-Shield sending over the local network |
| [CoreyBrowser](CoreyBrowser/README.md) | 0.1 | Android TV-friendly browser with a real address bar and download support |

The two projects are separate Android apps that live in one repository. Each has its own `build-apk.sh` and README.

## Building

1. Install Android SDK platform 35, build-tools 35.0.0, and Java 17 or newer.
2. Set `COREY_ANDROID_SDK` to your Android SDK root.
3. Run `bash build-apk.sh` from the app directory to produce its APK under `build/`.

The scripts generate **local development signing keys** if none are present. A newly generated key **cannot update an app signed with a different key**. Keep your original signing keystores safely backed up outside this repository if you want to update existing installations without uninstalling.

## Privacy and scope

- Pairing information and media history are stored locally on the devices.
- CoreyTV's receiver listens on TCP port `8765` while the TV app is open.
- Provider sign-in and paid subscription playback stay within official provider apps where required. This code does not extract protected streams or bypass DRM.
- No APKs, signing keystores, account credentials, build outputs, or Android SDK toolchains are stored in this repository.

## License

No open-source license is granted at this time. This is a private development repository; third-party components and services retain their own applicable terms.
