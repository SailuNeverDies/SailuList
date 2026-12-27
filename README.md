# SailuList for Android

SailuList is an independent Android build of [Metrolist](https://github.com/MetrolistGroup/Metrolist). The December 26, 2026 release changes display names and replaces the upstream Android update flow with the SailuList website feed.

[Android release and source](https://github.com/SailuNeverDies/SailuList/releases/tag/v14.2.0) · [Website](https://sailulist.vercel.app/) · [Updater guide](docs/sailulist-updates.md)

## Installation

Android 7 or later is required. Version 14.2.0 uses the Android release build variant signed with a local Android debug certificate. It shares the package ID com.metrolist.music with Metrolist. The two apps cannot coexist. Back up your library before uninstalling any existing app. Keep Play Protect on and stop if it reports harmful behavior.

Existing users of the old SailuList build need to install this version manually to get the updater. GitHub Releases hosts the files. The app checks [updates.json](https://sailulist.vercel.app/updates.json) for future offers. For local release preparation, place the signed baseline APK at website/SailuList.apk. The repository excludes APKs and private signing keys.

## Build the release

Install the JDK, Android SDK and native tools listed in [Development](docs/development.md). Clone with the pinned submodules or extract the complete source package from the release. The automatically generated GitHub archives omit submodule contents.

~~~sh
git clone --branch v14.2.0 --recurse-submodules https://github.com/SailuNeverDies/SailuList.git
cd SailuList
./gradlew :androidApp:assembleStandardRelease
~~~

On Windows use gradlew.bat. Configure sdk.dir in local.properties before building. Find the APK in androidApp/build/outputs/apk/standard/release and sign it with your own private key. Independently signed builds cannot update an existing installation signed with a different key.

## Source and attribution

Based on [Metrolist commit 73aa21a](https://github.com/MetrolistGroup/Metrolist/tree/73aa21a0c40b58cd248aaaccd2338f1deb96ad26). The tagged Android and shared source incorporates the changes in SailuList-changes.zip. See [upstream credits and documentation](UPSTREAM.md) and the [GNU GPL version 3](LICENSE). Original notices and third-party licenses apply. The upstream CI workflows are archived in docs/upstream-workflows so this project does not run upstream release automation.
