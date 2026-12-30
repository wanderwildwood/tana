<img src="screenshots/icon-512.png" width="96" alt="">

# Cabinet

A file manager for the phone and for the drives on your servers at home. For the [Mudita Kompakt](https://mudita.com/products/kompakt/) and other E Ink devices with Android 11 or later.

| | | | |
|---|---|---|---|
| ![Places, pins and servers](screenshots/1-home.png) | ![Choosing files on a server](screenshots/2-choose.png) | ![Reading a text file](screenshots/3-reader.png) | ![About](screenshots/4-about.png) |

## Features

- **Manage files:** choose several, then copy, move, delete, share or compress.
- **Servers:** Samba, Windows shares, Nextcloud and WebDAV, used like any folder.
- **Safe copies:** a file takes its name only once all of it has arrived.
- **Read here:** PDFs, text, Markdown, spreadsheets and zip files.
- **Send nearby:** to and from [LocalSend](https://localsend.org) devices, even without Wi-Fi between two phones.
- **Find things:** search by name, sort, or lay a folder out as a grid.
- **With other apps:** answer their Open and Save screens, print, and install APKs.

Everything it does, in detail: [the guide](docs/GUIDE.md).

## Good to know

- Deleting on a server cannot be undone from Cabinet. Files deleted on the phone or SD card stay in the trash for seven days.

## Install

Download [tana.apk](https://github.com/wanderwildwood/tana/releases/latest/download/tana.apk) and open it on the phone. For updates, use [InkWell](https://github.com/kongeskog/inkwell) or [Obtainium](https://github.com/ImranR98/Obtainium).

## Privacy

Cabinet connects only to the servers you add and the nearby devices you send to or accept files from. No ads and no tracking. Server passwords are kept encrypted on the phone. The full list is in the [privacy policy](PRIVACY.md).

## Building

```
./gradlew assembleRelease
```

Without a signing key of your own in `signing/`, the APK comes out unsigned.

## Credits and license

Written from scratch, after Berend Sliedrecht's [MonoFiles](https://github.com/berendsliedrecht/MonoFiles) showed there was a gap. Interface with Mudita's [MMD](https://github.com/mudita/MMD). Samba through [smbj](https://github.com/hierynomus/smbj) (Apache 2.0) and [Bouncy Castle](https://www.bouncycastle.org/) (MIT), WebDAV through [OkHttp](https://square.github.io/okhttp/) (Apache 2.0). Nearby follows the [LocalSend protocol](https://github.com/localsend/protocol) (MIT), with none of LocalSend's code. Icons are [Material Symbols](https://fonts.google.com/icons) (Apache 2.0).

[GPL-3.0-only](LICENSE). Questions and ideas: [Discord](https://discord.gg/UMW8yJg7dQ).
