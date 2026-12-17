# Proty 🌻

Proty is an open-source, native Kotlin Android launcher built with Jetpack Compose and the Natural visual system.

## Features

- Install, choose Proty as your default Home app, and all launchable activities on the current Android profile populate automatically. New and removed apps synchronize without manually adding icons.
- Responsive adaptive grid, global and individual icon sizing, icon shape, labels, clock visibility, drag-to-reorder home edit mode, pinned dock, search, app info, hidden apps, alphabetical sort.
- Original stacked recent-app deck: browse, open, dismiss, or clear apps launched through Proty.
- Custom home wallpaper, opacity controls, optional on-device subject segmentation for depth over the clock, and manual transparent PNG foreground fallback. You can also set the base photo as Android's wallpaper.
- Emoji / text / imported image stickers with free positioning, resizing, and deletion.
- Cream, sunshine, deep-green, and pastel settings; static edge washes; adaptable layouts; reduced motion/effects.

## Install

APK builds are published under [Releases](https://github.com/ItzNikk/proty/releases) after successful main-branch CI. Open the APK, allow installation from your chosen installer if Android asks, then open Proty and select **Settings → Choose home app**. You can revert to your original launcher from Android's default-app settings.

## Build locally

Android Studio or Gradle **8.10.2**, JDK **17**, Android SDK **35**, Android Build Tools **35.0.0**. Android 8.0+ is supported by the declared minimum SDK.

```sh
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

The debug APK is at `app/build/outputs/apk/debug/app-debug.apk`. It uses the separate `com.proty.launcher.preview` application ID. Open the project in Android Studio and use the configured Gradle version.

## Release automation

Every push to `main` runs unit tests, lint and APK assembly; pull requests run the same verification without creating releases. A successful main push publishes a uniquely tagged GitHub Release with the APK and SHA-256 checksum. For a batch push, the release corresponds to the final commit. The default APK is a preview, using the ephemeral CI runner debug key.

**Stable updates:** configure these repository Actions secrets under Settings → Secrets and variables → Actions:
- `KEYSTORE_BASE64` — base64 of your private Android release keystore (never commit it)
- `KEY_ALIAS`
- `STORE_PASSWORD`
- `KEY_PASSWORD`

Use the same keystore and package ID for every release. CI then publishes signed `Proty.apk` and monotonically increasing version codes so Android supports updating without deleting data. Without those secrets, preview builds may require uninstalling the old preview because runners use different debug keys. Production and preview can coexist.

## Android limitations

A normal Android launcher cannot replace the system's Overview/Recents service, read arbitrary apps' live task screenshots, close other apps' tasks, or inspect the previous OEM launcher's private home layout. Proty automatically creates its own grid from installed launchable apps and records apps opened through Proty for its own recent-app deck. The system navigation Recents control remains unchanged. Work-profile apps are not included in this first version.

Depth uses an optional Google Play Services beta model, downloaded separately; subject detection may be unavailable on devices without Play Services or when the model is not installed yet. The PNG fallback requires a transparent image aligned to the selected wallpaper. Depth is a launcher-only visual layer; Android's standard wallpaper receives the base image only. No photos are uploaded by Proty.

See the [Natural design guide](docs/Natural-DESIGN.md). The first build uses platform serif/sans/monospace fallback typography; no proprietary typefaces or UI assets are copied.

## License

Apache License 2.0. Optional Google Play Services/ML Kit dependency has separate Google terms; the launcher source remains open.
