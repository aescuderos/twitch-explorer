# Twitch Explorer

Experimental Android app for browsing and playing live Twitch video without
signing in. Includes popular categories, language filters, channel search, local
favorites and a landscape player with compact controls. No chat, VODs or account
management.

Requires Android 5.0 or later. Supports touch and D-pad navigation; Android TV
hardware has not yet been tested.

## Build and test

Requires JDK 17, Android SDK platform 36, and Android SDK build tools.

```sh
ANDROID_HOME=/path/to/sdk ./gradlew testDebugUnitTest lintDebug assembleDebug assembleRelease
adb install -r app/build/outputs/apk/debug/TwitchExplorer-0.1.apk
```

Both build variants currently use the local Android debug signing key. Keep the
same key for updates to existing installations. CI-generated APKs use a different,
temporary debug key and cannot update locally installed APKs. No signing keys are
stored in the repository.

CI runs the unit tests, Android lint and both builds, and uploads the debug APK as
an Actions artifact. It does not publish releases.

## Limitations and privacy

The anonymous catalogue and playback use unofficial Twitch web APIs. Twitch can
change or restrict them at any time. The directory returns up to 30 streams per
page and currently rejects additional anonymous pages on some requests. Anonymous
channel search returns only the first matching results; category selection lists
the 100 most popular categories. Combining a channel search with filters filters
those returned search results, not the whole catalogue. The favorites view
filters only locally saved channels.

Favorites remain on the device. The app contacts Twitch and its image/video
delivery services directly; they receive the device's IP address. This app is not
affiliated with Twitch.

## License and attribution

Licensed under [GPL-3.0](LICENSE). Derived from
[Twire](https://github.com/twireapp/Twire) at commit `76a18e2`, itself a fork of
[Pocket Plays for Twitch](https://github.com/SebastianRask/Pocket-Plays-for-Twitch).
The live playback token request is adapted from Twire's `GetStreamURL` and
`Service.graphQL`. Credit to the Twire contributors, SebastianRask and alexzorin.
The original history and license are preserved.

The app retains its original activity names to preserve existing local favorites.
Only the Explorer screens, their resources and a small Twitch API client remain.
Playback uses AndroidX Media3, thumbnails use Glide, and HTTP requests use OkHttp;
each dependency retains its own license.
