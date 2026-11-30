# Twitch Explorer

Experimental Android app for browsing and playing live Twitch streams without
signing in. It provides popular categories, language filters, channel search and
local favorites. This is a GPL-3.0 derivative of
[Twire](https://github.com/twireapp/Twire), whose original README follows below.
It uses Twire's stream URL resolution and AndroidX Media3 for playback.

The anonymous catalogue and playback use unofficial Twitch web APIs. Twitch can
change or restrict them at any time. The directory returns up to 30 streams per
page and currently rejects additional anonymous pages on some requests. Anonymous
channel search returns only the first matching results; category selection lists
the 100 most popular categories. Combining a channel search with filters filters
those returned search results, not the whole catalogue. The favorites view
filters only locally saved channels.

The app contacts Twitch and its image/video delivery services directly; they
receive the device's IP address. This app is not affiliated with Twitch.

## Build Twitch Explorer

Requires JDK 17, Android SDK platform 36, and Android SDK build tools.

```sh
ANDROID_HOME=/path/to/sdk ./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/TwitchExplorer-0.1.apk
```

The debug APK uses the local Android debug signing key. Keep the same key for
future updates. Android TV hardware has not yet been tested.

## Original Twire README

<h1><img height="40" align="top" src="app/src/main/res/mipmap-xxxhdpi/ic_launcher.png"> Twire</h1>

[![Latest GitHub release](https://img.shields.io/github/v/release/twireapp/Twire)](https://github.com/twireapp/Twire/releases/)
[![Translation status](https://hosted.weblate.org/widgets/twire/-/svg-badge.svg)](https://hosted.weblate.org/engage/twire/)


Twire is an open source, ad-free Twitch browser and stream player for Android.

This is a fork of the [Pocket Plays for Twitch](https://github.com/SebastianRask/Pocket-Plays-for-Twitch) Android application. You can find more information [in this issue](https://github.com/SebastianRask/Pocket-Plays-for-Twitch/issues/1).

[<img src="https://fdroid.gitlab.io/artwork/badge/get-it-on.png"
     alt="Get it on F-Droid"
     height="80">](https://f-droid.org/packages/com.perflyst.twire/)

## Current features

- Built-in adblock
- VODs with chat replay
- Custom emotes (BTTV, FFZ and 7TV)
- Picture in Picture mode
- Highly customizable UI
- Twitch account support

## Screenshots

[<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1_my_streams.png" style="width: 23%;margin:0.5%;" />](fastlane/metadata/android/en-US/images/phoneScreenshots/1_my_streams.png)
[<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2_player.png" style="width: 23%;margin:0.5%;" />](fastlane/metadata/android/en-US/images/phoneScreenshots/2_player.png)
[<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3_player_settings.png" style="width: 23%;margin:0.5%;" />](fastlane/metadata/android/en-US/images/phoneScreenshots/3_player_settings.png)
[<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4_navigation.png" style="width: 23%;margin:0.5%;" />](fastlane/metadata/android/en-US/images/phoneScreenshots/4_navigation.png)

*previews taken with True Night theme enabled*



## Making contributions

Developers are welcome to contribute to the project.

The easiest way to contribute is by reporting issues. The other way involves making pull requests, which requires you to have a proper IDE installed (such as [Visual Studio Code](https://code.visualstudio.com/)) and a copy of the repository.

To clone the repository, run the following commands:
```
git clone https://github.com/twireapp/Twire
cd Twire
```
If you ever need to update your copy to the latest version, run:
```
git pull
```
If you'd like to learn more about making a pull request, please read [this GitHub article](https://docs.github.com/en/pull-requests/collaborating-with-pull-requests/proposing-changes-to-your-work-with-pull-requests/creating-a-pull-request).

### Translations

Translators can help translate Twire over on [Weblate](https://hosted.weblate.org/engage/twire/).

## Licensing

Twire is licensed under the [GNU v3 Public License.](https://github.com/Perflyst/Twire/blob/master/LICENSE)

As this is a fork under GNUv3, other developers were involved.
Copyright notice for: [SebastianRask](https://github.com/SebastianRask), [alexzorin](https://github.com/alexzorin)