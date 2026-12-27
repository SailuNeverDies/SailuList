# SailuList Android signing and updates

Release and Optimized are alternative standard builds of the same app, com.sailulist.music. Both use R8 and resource shrinking. Optimized explicitly enables PNG crunching and includes the same artwork optimizations as Release. A similar file size is normal. Debug uses com.sailulist.music.debug and the SDK debug key. It does not offer production updates. The Kotlin namespace stays com.metrolist.android.

## One-time key setup

Use the JDK and SDK in [development.md](development.md). Run these commands in PowerShell from the repository root on a trusted Windows desktop. Use a local account protected with disk encryption. Leave SENTRY_AUTH_TOKEN and CI unset for private builds.

Only for a new identity, run the following command once.

~~~powershell
.\gradlew.bat --offline --no-configuration-cache --no-scan :androidApp:initializeSailuListSigning
~~~

The private dialog requests separate passwords for the store and the key. Use unique passwords of at least 16 characters and save both in a password manager. No password belongs in chat, a Gradle property, Git, a shell argument or a website file. The signing helper gives the local keytool child process its creation passwords through temporary process environment variables. Only run on a trusted computer.

The 4096-bit RSA signing key uses alias sailulist and a 50-year certificate. Its JKS file is under %USERPROFILE%\.android\SailuList\sailulist-release.jks. The public fingerprint in androidApp/sailulist-signing.sha256 belongs with the source. Compare it with your independent backup before signing. Never substitute another key or regenerate the identity when restoring an existing release.

## Back up and restore

Keep two encrypted offline copies of the JKS on different devices, one off-site. Save the alias, public fingerprint, and a copy of the public pin file. Keep the passwords and password manager recovery information separately. Verify each backup by comparing its file SHA-256 with the original and checking the certificate. The file hash and certificate fingerprint differ.

~~~powershell
Get-FileHash "$HOME\.android\SailuList\sailulist-release.jks"
keytool -list -v -keystore "$HOME\.android\SailuList\sailulist-release.jks" -alias sailulist
~~~

When restoring, copy the backed-up JKS to the same location on a trusted machine without overwriting any existing key. Restore the original public pin. Check the certificate SHA-256 against your record and sign a local build to verify both passwords. There is no password reset for this locally managed key. Losing it can prevent updates to installed copies.

## Build locally

~~~powershell
.\gradlew.bat --offline --no-scan --no-configuration-cache --no-parallel :androidApp:assembleStandardDebug :androidApp:signSailuList
~~~

The signing task builds both unsigned intermediates, asks for the passwords in a separate window and verifies both signed outputs. It does not use the debug key. Plain assemble tasks produce unsigned production intermediates. Only distribute verified files from dist/production/<version>/ after backup and testing. The debug APK is under androidApp/build/outputs/apk/standard/debug/. Keep private signing credentials outside all site and repository directories. If SDK or Gradle dependencies are missing, provision them according to the development guide first.

## Future releases

The independent channel starts at 14.2.0, code 157. For a later release, deliberately increase both appVersion and versionCode. Build with the same key. Choose one of the two signed APKs for a given version. Users of either variant can install a newer signed version. Android does not treat these variants as separate apps.

The new app reads https://sailulist.vercel.app/production/updates.json and downloads from /production/releases/. It checks the expected digest, size, package, version and signing identity. Keep the prior /updates.json feed separate. No site changes go live through the Gradle or preparation tasks.

~~~powershell
python scripts/sailulist_release.py $apk --tools "$HOME/AppData/Local/Android/Sdk/build-tools/37.0.0" --announcement $message --notes $notes
~~~

Use Python 3.11+, the path to the signed APK, an announcement of up to 240 UTF-16 units and the path to UTF-8 Markdown release notes. The script rejects debug, older or incorrectly signed files. Keep all previous channel files locally. Verify the generated feed and APK before any separate deployment. The first entry controls the offer. The empty feed offers no update. The first production release needs a manual install. Before launching, separately review the website download, checksum, source and migration instructions.

## Migration from com.metrolist.music

1. Keep the old app installed. In its backup and restore settings export a backup to a folder outside app storage. Keep a second secure copy. Backups may contain sensitive account information.
2. Save any irreplaceable local audio separately. Do not assume caches, downloads, device permissions or account sessions transfer.
3. Install the signed production app alongside the old app. Check its ID if both use the same name. Restore into the new, empty installation before adding data. Restore can replace existing data in the destination.
4. Verify playlists, likes, history and settings. Sign in again if required, grant permissions and re-download offline music as needed. Re-add widgets and check default link handlers. Keep the old installation and backups until satisfied.

Only one app can occupy the old ID. Original Metrolist and legacy SailuList still conflict with each other. Android may ask which installed client should open shared links. External OAuth callbacks must stay registered with their providers.
