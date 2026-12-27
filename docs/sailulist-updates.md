# Publishing SailuList updates for Android

The standard Android build reads `https://sailulist.vercel.app/updates.json`. The first entry controls the offer. Other entries provide release history. Publish an empty JSON array to stop offering updates. This affects future checks and cannot recall APKs already downloaded. Remove withdrawn files from the site too.

## First rollout

Deploy the empty [feed](../website/updates.json) with the website before distributing the first build containing this updater. Existing 14.2.0 installations need a manual upgrade. The current website APK uses an Android debug certificate. Decide on a permanent signing key before distribution. Switching to an unrelated certificate requires a separate installation or backup, uninstall and restore. Protect signing keys outside the website directory.

## Prepare an offer

Use a signed standard APK with the same package and signer as the previous website build. Both the three-part version name and Android version code must increase. Use Python 3.11 or newer, Java and Android SDK build tools. From the project root in PowerShell, set the variables for the new APK, message and Markdown notes, then run

```powershell
python scripts/sailulist_release.py $apk --tools "$HOME/AppData/Local/Android/Sdk/build-tools/37.0.0" --announcement $message --notes $notes
```

The [preparation script](../scripts/sailulist_release.py) compares against the first listed APK, or `website/SailuList.apk` for an empty feed. Use a short plain-text announcement of up to 240 UTF-16 units. Start the notes with a readable summary for the launch preview.

Review the feed and the versioned APK under `website/releases/`. Publish both together on the SailuList site when ready. Keep the direct download, checksum and corresponding source on the landing page current separately. The script does not deploy or modify the landing page. Serve files directly over HTTPS without redirects. Keep private keys and administrative credentials out of the public site.

On an older compatible installation, verify the announcement, dismissal, manual download and manual installation. The app checks the file size, SHA-256 digest, package name, version and Android signing identity.
