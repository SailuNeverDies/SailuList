# SailuList for Android

SailuList is an independent Android build of [Metrolist](https://github.com/MetrolistGroup/Metrolist). SailuList 14.2.0 Stable uses its own Android package and production signing certificate.

[Android release and source](https://github.com/SailuNeverDies/SailuList/releases/tag/v14.2.0-stable) · [Website](https://sailulist.vercel.app/) · [Updater guide](docs/sailulist-updates.md)

## Installation

Android 7 or later is required. Install the production APK manually. Package com.sailulist.music can coexist with Metrolist. Keep Play Protect enabled. Stop if Android reports harmful behavior.

If you already use SailuList, export a backup outside the old app first. Install this release alongside it, restore into the new app and verify your library before removing the old installation. You may need to sign in and download music again. Future releases use the [production feed](https://sailulist.vercel.app/production/updates.json).

## Build the release

Install the JDK, Android SDK and native tools listed in [Development](docs/development.md). Clone with the pinned submodules or extract the complete source package from the release. The automatically generated GitHub archives omit submodule contents.

~~~sh
git clone --branch v14.2.0-stable --recurse-submodules https://github.com/SailuNeverDies/SailuList.git
cd SailuList
./gradlew :androidApp:assembleStandardRelease
~~~

On Windows use gradlew.bat. Configure sdk.dir in local.properties before building. Find the APK in androidApp/build/outputs/apk/standard/release and sign it with your own private key. Independently signed builds cannot update an existing installation signed with a different key.

## Source and attribution

Based on [Metrolist commit 73aa21a](https://github.com/MetrolistGroup/Metrolist/tree/73aa21a0c40b58cd248aaaccd2338f1deb96ad26). See [upstream credits and documentation](UPSTREAM.md) and the [GNU GPL version 3](LICENSE). Original notices and third-party licenses apply. The upstream CI workflows are archived in docs/upstream-workflows so this project does not run upstream release automation.
