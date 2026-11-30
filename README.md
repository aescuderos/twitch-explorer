# Twitch Explorer

Twitch Explorer is a lightweight Android app focused on one thing: finding and
watching live Twitch video without signing in.

It uses a blue, TV-style interface with compact filters and icon-based controls,
designed for phones, tablets and Android TV. The interface is currently in
Spanish.

## Features

- Browse live streams with channel names, thumbnails, titles and viewer counts.
- Explore popular categories and filter streams by language.
- Search for channels and combine the results with category and language filters.
- Save favorite channels locally and see which ones are live.
- Watch inside the app, in landscape fullscreen, with back and play/pause controls.
- Navigate using touch or a D-pad.

There is no chat, recorded video playback or account management. Playback stops
when the app goes into the background.

## Using the app

Open the app to browse live streams. Use **Categorías** and **Idiomas** to narrow
the list, or the magnifying glass to search for a channel. Clear an individual
filter by selecting its "all" option; clear a search with **Borrar búsqueda**.

Tap the heart on a channel card to save or remove it. The heart beside the
filters switches between the directory and your favorites. Offline favorites
remain visible when no category or language filter excludes them.

Select a live channel to start watching. Tap the video, or use the D-pad, to show
the player controls. Controls hide automatically during playback.

Requires **Android 5.0 or later**. Android TV hardware has not yet been tested.

## Build and test

Requires JDK 17, Android SDK platform 36, and Android SDK build tools.

```sh
git clone https://github.com/aescuderos/twitch-explorer.git
cd twitch-explorer
ANDROID_HOME=/path/to/sdk ./gradlew testDebugUnitTest lintDebug assembleDebug assembleRelease
adb install -r app/build/outputs/apk/debug/TwitchExplorer-0.1.apk
```

Both build variants currently use the local Android debug signing key. Keep the
same key for updates to existing installations. CI-generated APKs use a different,
temporary debug key and cannot update locally installed APKs. No signing keys are
stored in the repository.

GitHub Actions runs the unit tests, Android lint and both builds, and uploads the
debug APK as an Actions artifact. It does not publish releases.

## Limitations and privacy

This is an experimental app using unofficial Twitch web APIs. Twitch can change
or restrict catalogue access and playback at any time.

- The directory returns up to 30 streams per page. Twitch sometimes rejects
  additional pages without an account.
- Channel search returns only the first matching results. Filters narrow those
  results, not the entire Twitch directory.
- Category selection lists the 100 most popular categories.
- Filters in the favorites view apply only to your saved channels.

Favorites remain on the device. Catalogue queries, searches and playback requests
go directly to Twitch and its image/video delivery services, which receive the
device's IP address. No Twitch account or credentials are requested.

Twitch Explorer is not affiliated with or endorsed by Twitch.

## License and attribution

Licensed under [GPL-3.0](LICENSE). The project is derived from
[Twire](https://github.com/twireapp/Twire), itself a fork of
[Pocket Plays for Twitch](https://github.com/SebastianRask/Pocket-Plays-for-Twitch).
Credit to the Twire contributors, SebastianRask and alexzorin for the original
work, including the live playback token request.

Playback uses AndroidX Media3, thumbnails use Glide, and HTTP requests use OkHttp.
Each dependency retains its own license.
