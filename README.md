# MySite Android

A configurable Android WebView application. The app's launcher label, application ID, website URL and launcher icon are supplied at build time, so each generated APK has its own real Android identity.

## Build parameters

Pass these Gradle properties:

- `APP_NAME`: launcher name shown by Android.
- `APP_ID`: unique Android application ID (for example `com.example.mysite`).
- `SITE_URL`: optional HTTPS website URL loaded on first launch.

Example:

```bash
./gradlew :app:assembleRelease -PAPP_NAME="My Website" -PAPP_ID="com.example.mywebsite" -PSITE_URL="https://example.com"
```

If `SITE_URL` is omitted, the app asks for a website URL on first launch and saves it. Use Android Settings > Apps > Storage > Clear data to return to first-run setup.

## Launcher icon

The project includes a built-in icon. The GitHub Actions workflow can replace it with a PNG downloaded from an optional HTTPS icon URL before building.

## Release signing

For a stable install/update identity, create a keystore once and keep it safe:

```bash
keytool -genkeypair -v -keystore mysite-release.jks -alias mysite-release -keyalg RSA -keysize 2048 -validity 10000
base64 -w 0 mysite-release.jks
```

In GitHub, open **Settings → Secrets and variables → Actions → New repository secret** and add:
- `ANDROID_KEYSTORE_BASE64`: the complete one-line Base64 output.
- `ANDROID_KEYSTORE_PASSWORD`: the keystore password.
- `ANDROID_KEY_ALIAS`: `mysite-release` (or the alias you chose).
- `ANDROID_KEY_PASSWORD`: the key password.

Use the same keystore for every update of the same app ID. Never commit a keystore or passwords to the repository.

## Features

- JavaScript, DOM storage and cookies enabled.
- Back button follows WebView history.
- Offline retry page.
- System status and navigation bars remain visible.
- URL is configured once and stored locally; clearing app data resets it.
