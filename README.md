<p align="center"><img src="desktop/assets/oneplay.svg" width="120" alt="1-play"></p>
<h1 align="center">1-play</h1>
<p align="center"><strong>Premium</strong><br>Version 3.0.0 · Android · Android TV · Windows · Linux</p>
<p align="center"><a href="https://github.com/xskysharma/1-play/releases"><strong>Downloads and release notes</strong></a> · <a href="BUILD.md">Build from source</a> · <a href="https://github.com/xskysharma/1-play/issues">Report an issue</a></p>

## A new home for YouTube

1-play is an independent YouTube client by [Aakash Sharma](https://github.com/xskysharma). Follow channels without a Google account, rewind live streams when the broadcaster allows it and keep watching in a floating player.

**Upgrading from BBM-Tube?** Back up your library in Settings, then install the matching 3.0.0 package over your current copy. Keep the old app installed. The repository has moved, so the old updater may need a manual download for this release.

## Choose your download

| Device | File to look for in [Releases](https://github.com/xskysharma/1-play/releases) |
| --- | --- |
| Android phone or tablet | 1-play-3.0.0.apk |
| Android TV or Google TV | 1-play-Android-TV-3.0.0.apk |
| Windows on Intel, AMD or ARM64 | 1-play-Setup-3.0.0.exe |
| Windows without installation | Choose the x64 or ARM64 portable ZIP |
| Debian, Ubuntu and Linux Mint | 1-play_3.0.0_amd64.deb |
| Other x86_64 Linux distributions | 1-play-3.0.0-x86_64.AppImage |

## What changed in 3.0

- The first launch explains the change of name. Read the message again in **Settings → About**.
- Android search puts recent queries in scrollable buttons above the keyboard. Hold a query to remove it.
- The phone and TV keep separate installers. The new updater checks downloads against the 1-play repository.
- The desktop About page links to the developer's GitHub and X profiles.

## Move your subscriptions

Connect both devices to the same trusted Wi-Fi. Open the QR button at the top, show the code on the TV and scan it with your phone. Choose which way to copy channels, or merge both lists. Existing subscriptions stay in place. Keep the pairing code private.

## Find your controls

| What you want to do | How it works |
| --- | --- |
| Go from page to page | Tap a place in the bar at the bottom, or slide along it and let go. Hold **Subscriptions** or **You** for shortcuts. |
| Back up or import your channels | Press the QR button at the top and choose **Backup**. |
| Replay a live moment | Drag the timeline back, then choose **Catch up** or **Go live**. The stream must offer a rewind window. |
| Listen with the screen off | Choose **Headphones** on Android for background audio. |
| Change the small window's size | On Android, pinch or drag a lower corner of the floating player. On desktop, drag a corner or press **S** to cycle through three sizes. |
| Fill the minutes you have | Press **Time to spare** on Home and turn the dial. **Others** picks again. |
| Move channels to another device | Press the QR button at the top on both. Scan the code, or type its 26 characters on a computer. Both devices must be on the same Wi-Fi. One phone's hotspot works too. The camera is used only for this, and no picture is kept. |
| Choose what you are told | Open **Settings → Notifications**. You hear about every channel you subscribe to; the bell on a channel's page turns one off. With the app closed, Android lets it look about every 15 minutes at most. |
| Search by voice | Press the microphone. Windows and Linux understand you on the computer itself, after one download of about 250 MB. Android uses the speech service of your device. From Android 13 the one that works on the device where there is one, otherwise the usual service, which may send the recording to its maker. |
| Use the TV remote | **OK** pauses or resumes, **Left** and **Right** skip 10 seconds, **Down** opens the buttons and Up next. **Back** keeps the video playing at the foot of the page, with Pause, Full screen and Stop. |
| Fit the app to a TV | **Settings → TV screen** lets you adjust the interface size, margins, cards and menu. |
| Choose a colour | Open **Settings → General** and pick one of ten accents. |

## Trust and compatibility

Compare your file's SHA-256 hash with [the published checksums](https://github.com/xskysharma/1-play/releases/download/v3.0.0/SHA256SUMS.txt). [SECURITY.md](SECURITY.md) shows how. The Windows installer has no paid publisher certificate, so SmartScreen may warn about an unknown publisher. Only save media you have permission to download. Which streams and qualities are available depends on YouTube, your connection and your device.

## Credits

1-play builds on [Stream Tube](https://github.com/Avaneesh-Inamdar/Stream-Tube-Desktop) and uses NewPipe Extractor, Media3, yt-dlp, FFmpeg, sherpa-onnx, Whisper and other open-source projects. See **Settings → About**, the [licence](LICENSE) and the [original MIT notice](LICENSE-StreamTube-MIT.txt).

[Report an issue](https://github.com/xskysharma/1-play/issues) · [Build instructions](BUILD.md)
