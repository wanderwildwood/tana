# 棚 tana — Cabinet

A file manager for an E Ink phone, and for the drives on the servers at home. Built for the
[Mudita Kompakt](https://mudita.com/products/kompakt/), and it will install on any Android 11 or newer
device, Supernote's tablets among them.

*Tana* is 棚 — a shelf. Not a cabinet with a lock, not an archive: the plank on the wall where
things are put so they can be found again and taken down.

Not a fork. Written from scratch in Kotlin and Jetpack Compose, using Mudita's own
[MMD](https://github.com/mudita/MMD) design system so it looks like the apps the phone
already ships with. Berend Sliedrecht's [MonoFiles](https://github.com/berendsliedrecht/MonoFiles)
showed there was a gap for one; this is a different answer to the same question.

| | |
|---|---|
| ![The start page: places, pins and servers](../screenshots/1-home.png) | ![Two files chosen in a folder on a server](../screenshots/2-choose.png) |
| ![A text file in the reader, turned by whole lines](../screenshots/3-reader.png) | ![About, with Privacy, Terms and Licenses](../screenshots/4-about.png) |

## Why it exists

The phone's own file manager is Android's, and it does nearly everything. It is also drawn for
a color screen that scrolls smoothly, which this one does not, and it has never heard of the
drives plugged into the servers in the next room. The lightweight E Ink file managers look right
and do a third of the work: one file at a time, no search, no share.

The bar here is the Android one — everything it does that a person reaches for on a phone —
drawn for sixteen grays and a list that moves four rows at a time, and with the servers in it
as places like any other.

## What it does

- **A start page of places**, not the top of a tree: recent files, Downloads, phone storage,
  the SD card, folders you pinned, and your servers.
- **Choose several things at once.** A long press starts choosing; a press adds or takes away;
  "All" takes the folder. Then copy, move, delete, share.
- **Copy and move by carrying.** Pick things up with Copy or Move, go anywhere — another folder,
  the SD card, a server — and Paste. A phone and a server are the same to it, so a copy from
  one to the other is the same two presses as a copy between two folders.
- **Copies that cannot half-happen.** A file is written under a temporary name and takes its
  real name only once every byte has arrived and the size is checked. A move is a copy and then
  a delete, and the original is deleted only after all of it has arrived. Stop a copy half way
  and what had arrived is kept, and nothing half-written is left behind. Long copies carry on
  with the screen off, with a notification that can stop them.
- **A trash for the phone's own files.** Delete on the phone's storage or the SD card moves
  things to a hidden `.Cabinet-trash` folder on the same volume (a rename, so even a big file is
  instant and takes no extra room), with a small note of where each came from. The start page's
  Trash lists them newest first: Restore puts one back where it was (never over something of the
  same name: it comes back as "name (restored)"), Delete forever and Empty the trash ask a second
  tap, and anything older than 7 days is removed when Cabinet starts and when the Trash opens.
  A server has no trash in this app: deleting there cannot be undone from Cabinet (the server's
  own trash may still hold it), and the button says so before the second tap.
- **Asks about names already taken**, before it starts: keep both, leave those out, or replace
  — and replace asks a second time in its own face, because it is the one that deletes.
- **Servers.** Any Samba or Windows share, signed in as a guest or with a user and password, and
  any Nextcloud or other WebDAV server. Browse, open, copy either way, rename, delete, make
  folders. A file on a server is fetched to the phone to be opened or shared. Away from home it
  reaches whatever the phone can reach, so a server's Tailscale address works with Tailscale on.
  A Nextcloud is added by its address, your user name and an app password made for the phone
  (in Nextcloud, Settings → Security → Devices & sessions). With Home (the launcher) signed
  in to a Nextcloud, "Use the phone's Nextcloud account" on the Add a server page
  takes that account instead, with no password to type; it follows Home's sign-in, and when Home
  signs out the server shows as signed out until Home is back.
  A swipe down at the top of a folder reads it again, on a server or on the phone.
- **Servers in Android's own file picker**, under *Cabinet*. A file chosen there can be saved back
  by the app that chose it — a password vault, an editor. The app writes into a copy on the
  phone; when it closes the file, the copy goes up under a name of its own and then takes the old
  one's place in one step, and only if nobody else saved the file on the server meanwhile.
  If someone did, theirs is left as it is and the app is told on its next read.
  If a save does not reach the server, a copy is kept on the phone, in Download/Unsent saves,
  and a notification says where.
- **Nearby: send and receive with [LocalSend](https://localsend.org).** Choose files or folders,
  *More → Send nearby*, and tap a computer or phone on the same Wi-Fi that has LocalSend open;
  its owner is asked to accept. To receive, open *Nearby* on the start page and choose this
  phone in LocalSend on the other device: you are asked first, with the names and the size, and
  what you accept lands in Downloads. Only while that page is open is the phone findable or
  listening; close it and nothing is. Transfers go over HTTPS, and each device is known by its
  certificate, so a file is sent only to the device that announced itself.
- **Away from Wi-Fi**, two phones with Cabinet make a network of their own. *Start a network here*
  on one (Wi-Fi Direct), then hold the other against it with its Nearby page open: the tap
  (NFC) hands over the network's name and password and who the phone is, and the second joins
  and sends as it would at home. A laptop can join the same network from its Wi-Fi settings,
  with the name and password the page shows, and use LocalSend. Android asks for the location
  permission, and for location to be on, to start or join one; Cabinet never reads a location, and
  location can go off again once the phones are connected.
- **Zip files.** Open one like a folder and copy out what you want, or *Extract here* for all of
  it. *Compress* makes one of whatever is chosen. It works the same for a zip on a server.
- **Spreadsheets, to look things up in.** A CSV, TSV, Excel (xlsx) or LibreOffice (ods) file
  opens as a list of its rows with *Find* at the top: type a few words and only the rows holding
  all of them stay. Tap a row to see it whole, each heading beside its value. Read only; *Open
  with* still hands the file to a spreadsheet app.
- **PDFs, read here.** A PDF opens a page to a screen, fitted whole. A swipe, or a tap near
  either edge, turns the page, and nothing slides in between. Two fingers zoom in on small print
  and one then moves the page about; turning the page puts it back to fit. *Page 12 of 80* at
  the foot is a tap away from typing a page to go to, and each PDF opens again at the page it
  was left at. PDFs from other apps — an email's attachment, a download — open here too, and
  Back goes straight back to the app they came from. A PDF locked with a password is not opened;
  it can be handed to another app from where it says so, and *Open with* still does that for
  any PDF.
- **Text and Markdown, read here.** A .txt, .md, .log, .json, .xml, .yml, .ini, .conf or similar
  file opens in a reader that turns by whole lines, like a list, with two buttons in the bar for
  smaller and larger text (16sp up; the choice is kept). Markdown is shown as plain reading:
  headings bold and larger, bullets, quotes, code in monospace, links as their words, no images.
  Files are read a line at a time, so one of many megabytes opens as quickly as a short one. UTF-8,
  or Windows-1252 for an old file; a file that is not text is said so, and *Open with another app*
  is offered. Other apps' text files open here too (a CSV still opens as a table).
- **Printing.** *More → Print…* on a PDF or a picture sends it through the phone's own print
  service, which finds most Wi-Fi printers by itself; a picture goes as one page, as big as the
  paper allows. Files on a server are fetched first.
- **Folders from other apps.** Anything Android's own folder picker can reach that no path can —
  Termux's home, for one — can be added to the start page, and then works like any other place.
- **Search** by name below the folder you are in, or everywhere on the phone: every word you type
  has to be in the name, in any order. Narrow it to documents, pictures, audio, video, archives
  or apps.
- **Sort** by name, date, size or type, and turn it round. Numbers sort as numbers, so chapter 2
  comes before chapter 10. Folders always come first.
- **Opens a file in the app that handles it**, or asks which with Open with. **Installs an
  APK** — the installer asks once whether to allow installs from here. A contact card (.vcf)
  opens in [Connections](https://github.com/wanderwildwood/enishi) to be added, and a GPS track
  (.gpx) in [Topo](https://github.com/wanderwildwood/chikei) to be imported.
- **Info**: size, where, when, and — on request, because it means reading the whole file — its
  SHA-256, set out in fours so it can be read against a checksum posted somewhere else.
- **Can be the phone's file manager.** It answers when something asks for "the files app",
  for "show the downloads", or to open a folder, and opens in the place it was asked for.
  Choose it once with *Always* and it keeps answering. The last row on the first screen says
  whether it does, asks the question when Android still would, and opens the other app's
  "Open by default" page — which the Kompakt's own settings leave out — when that app was chosen
  instead.
- **Answers other apps' Open, Save and Choose-a-folder**, in its own screens instead of Android's.
  When an app asks for a file (one or several, of the kinds it names), for a place to save one, or
  for a folder, Cabinet opens with the title saying which; a tap chooses, *Save as* has a name box
  and asks again before it replaces a file, *Choose a folder* takes the folder on screen. The app
  is handed that one file or folder and nothing else of the phone. Saving and folders are on the
  phone's storage; a file on a server can be chosen to open, as a read-only copy. Android's own
  picker answers the same requests, so the first time Android asks which to use; choose Cabinet with
  *Always*. Apps that carry a small client for it ask for Cabinet by name, and use Android's
  picker when Cabinet is not installed.
- **A grid of small pictures**, when you want one: *Sort and show → Show as a grid* lays any
  folder out three across, with photographs and videos on the phone as their own pictures and
  everything else as its icon and name. An app asking for a picture (a messaging app's "add a
  picture") gets the camera's folder as a grid, newest first; a press shows the picture whole,
  with *Choose* under it.
- **Rename, new folder, show hidden files**, and a path along the top where each step is a press
  back to it.

## What it does not do

No small pictures of files on a server: each would have to be fetched whole to be drawn. No
`Android/data`: Android 12 lets no app into another app's private folders. A zip is read, never
rewritten: to change what is in one, extract it, change that, and compress it again. A
spreadsheet is read, never edited, and the old Excel format (xls) is not read at all. A PDF is
read, not searched, annotated or filled in. Text is read, never edited. Nothing is
sent anywhere but to the servers you add and the nearby devices you send to.

## Where this is up to

The copy, move, delete and search engine is unit tested against real folders —
including a copy stopped half way, and a write that fails while replacing a file, where the old
file has to survive. Zips are made and read back byte for byte, and an archive that tries to
write outside the folder it is extracted into has those entries left out. A second suite runs against a real Samba share when one is named, and
passes: a five-megabyte folder there and back byte for byte, an upload stopped half way leaving
nothing on the server, a connection left idle for ninety seconds still answering at once.

Every screen has been driven on an Android 12 emulator the size of a Kompakt, against a real
server: the checksum the app worked out for a file on the server matched the server's own.

Nearby has been run against LocalSend's own command-line client, 1.18.2, in both directions:
a file, a folder and three hundred megabytes received and sent byte for byte, a decline from
either side, and a transfer stopped half way from either end, leaving nothing half-written in
Downloads.

## Building

```
./gradlew assembleDebug
```

A release build needs a keystore at `signing/signing.keystore` with a matching
`signing/signing.properties`. There is no fallback key in this repository: without one, a
release build comes out unsigned rather than wrongly signed.

## Getting it, and keeping it

Download <https://github.com/wanderwildwood/tana/releases/latest/download/tana.apk> and
sideload it. That address always points at the newest release, and every release publishes a
`.sha256` beside the APK if you would rather check than trust.

For updates without doing this by hand, add this repository to
[Obtainium](https://github.com/ImranR98/Obtainium):

    https://github.com/wanderwildwood/tana

It will offer each new release as it appears. **The application id is settled** — updates
install over what you have, keeping your settings and anything the app has stored.

Questions, ideas, or just saying hello: the wander the dev Discord, <https://discord.gg/UMW8yJg7dQ>

## License

GPL-3.0-only. See [LICENSE](../LICENSE).

Copyright (C) 2026 wander wildwood

This program is free software: you can redistribute it and/or modify it under the terms of the
GNU General Public License as published by the Free Software Foundation, version 3.

This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY;
without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See
the GNU General Public License for more details.

You should have received a copy of the GNU General Public License along with this program. If
not, see <https://www.gnu.org/licenses/>.

A file manager holds the keys to everything on a phone and, here, to the drives at home too.
Copyleft means nobody can ship this code with something added that they will not show you.

Samba servers are reached through [smbj](https://github.com/hierynomus/smbj) (Apache-2.0) and
[Bouncy Castle](https://www.bouncycastle.org/) (MIT), WebDAV ones through
[OkHttp](https://square.github.io/okhttp/) (Apache-2.0). Nearby speaks the
[LocalSend protocol](https://github.com/localsend/protocol) (MIT), written here from its
published description; none of LocalSend's code is in this app. Icons are from Material Symbols,
Apache 2.0.
