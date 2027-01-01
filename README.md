# MySite Android
A minimal Android WebView starter for turning an HTTPS website into an Android app.

## Starter features
- First-run website URL and display-name setup.
- Saves configuration for subsequent launches.
- JavaScript, DOM storage and cookies enabled.
- WebView back navigation and an offline retry screen.
- Android system status/navigation bars remain visible.

## Launcher identity
The in-app display name is not the Android launcher label. Launcher name, package ID and icon are build-time properties; Android does not allow an ordinary app to replace those values for its installed package at runtime. A separate APK must be generated for each chosen identity. A parameterized build pipeline is the next step.

## Build
Open in Android Studio and build the app module.
