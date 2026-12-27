<p align="center">
  <img src="desktop/assets/logo.png" width="112" alt="Flick">
</p>
<h1 align="center">Flick</h1>
<p align="center"><strong>Version 3.0.0</strong> &nbsp; · &nbsp; Windows &nbsp; / &nbsp; Linux &nbsp; / &nbsp; Android &nbsp; / &nbsp; Android TV</p>

**Flick is an independent player for YouTube, for Windows, Linux and Android.** Follow channels without a Google account, rewind live streams where the channel allows it, listen in the background, and keep a video above other windows while you work. Subscriptions, history and playlists stay on your own device, and they can move between your devices by QR code over your own Wi-Fi.

## A modified version of 1-play

Flick is a modified version of [1-play](https://github.com/xskysharma/1-play), by [Aakash Sharma](https://github.com/xskysharma).

**Modified on 27 December 2026:** renamed to Flick, with a new icon and artwork, its own package names and identifiers, and in-app updates served from this repository instead of the original one. Apart from those renames the program is the original.

Both the original and this version are under the GNU General Public License, version 3: see [LICENSE](LICENSE). Copyright in the original work stays with its authors, and the notices in the source files are kept as they were. The complete source of this version is this repository.

## What it does

- Home, Shorts, subscriptions, channels, playlists, search and live streams with chat
- Rewind live streams, up to four hours where the channel allows it
- Background play, picture-in-picture, downloads and audio-only mode
- Subscriptions, groups and history kept on your computer or phone, with automatic backups
- Move your subscriptions between your own devices by QR code, over your own Wi-Fi
- Two Android builds from one project: phones and tablets, and Android TV

## Install

There are no store builds. Everything comes from this repository.

### Windows

1. Open [Releases](../../releases) and take the newest `Flick-<version>-Windows-x64-portable.zip`.
2. Right-click it, Extract All, open the `Flick` folder, and run `flick.exe`.
3. Keep the folder together: the other files next to the exe are the video engine and have to stay where they are.

The build has no paid publisher certificate, so Windows shows an unknown-publisher warning. Choose More info, then Run anyway.

### Android and Android TV

Both APKs in [Releases](../../releases) are **already signed** with Flick's own key. Install them as they are: there is nothing to sign and nothing to unpack.

Every published Flick APK carries this certificate:

```
SHA-256  73:AD:45:1D:B3:E2:C5:62:2C:00:D7:13:4C:F6:A7:B9:18:FE:7B:3B:35:0E:F6:2C:81:65:8E:45:F5:89:B2:F0
```

To check a file you downloaded, run `apksigner verify --print-certs` on it and compare. The same key signs every version, which is what lets a new version update an old one in place.

- Phones, foldables and tablets: package `app.flick.player`, Android 8.0 or later
- Android TV and Google TV: package `app.flick.tv`, Android 8.0 or later

Android asks you to allow installs from the app you open the file with the first time.

### Linux

No Linux build is published yet. `desktop/packaging/linux` holds the packaging scripts, and the repository's Linux workflow builds them.

## Build it yourself

[BUILD.md](BUILD.md) has the toolchains and the commands for both the desktop app and the Android apps.

### Signing an APK you built yourself

A build from source produces an unsigned APK. Sign it with a key of your own if you want to install it:

```
apksigner sign --ks your.keystore --out Flick-phone.apk app-phone-release-unsigned.apk
```

Keep that key. Android refuses an update signed with a different key from the installed app, so a self-built APK signed with your own key can be installed beside the official Flick but can never update it, and the official Flick can never update it either. For a normal install, use the signed APK from Releases.

## Reporting a problem

Open an issue here. For anything security-related, [SECURITY.md](SECURITY.md) says how to report it privately.

## Not affiliated

Flick is an independent project. It is not made, endorsed or supported by YouTube or Google.
