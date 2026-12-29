# Privacy

Last updated 29 December 2026.

Cabinet talks to the servers you add, to the devices nearby that you send to or accept files from, and to
nothing else.

That is the whole policy. The rest of this page is the evidence for it, because a privacy
policy that cannot be checked is just a promise.

## What it asks for, and why

`app/src/main/AndroidManifest.xml` declares eleven permissions.

- **All files access** (`MANAGE_EXTERNAL_STORAGE`) — to see and change what is on the phone's
  storage and SD card, which is what a file manager is for. Android asks you for this on a page
  of its own; the app cannot grant it to itself, and you can take it back there at any time.
- **Internet** (`INTERNET`) — to reach the servers you add and, on the Nearby page, the nearby
  devices you send to or receive from. Apart from those devices, the only addresses the app ever
  connects to are the ones you typed into it. There is no analytics, no crash reporting, no
  update check and no advertising.
- **Install packages** (`REQUEST_INSTALL_PACKAGES`) — so that tapping an APK hands it to
  Android's installer. Without it the installer refuses. The app never installs anything itself;
  the installer shows you the app and asks, and asks once whether to allow installs from here.
- **Foreground service** (`FOREGROUND_SERVICE`) — so a long copy or a Nearby transfer carries on
  with the screen off or the app put away, with a notification showing while it runs.
- **Multicast** (`CHANGE_WIFI_MULTICAST_STATE`) — so the Nearby page can hear other devices
  announce themselves on the Wi-Fi. Android drops those messages unless an app asks for them; the
  app asks only while that page is open.
- **Keep awake** (`WAKE_LOCK`) — so a Nearby transfer is not cut off when the screen goes dark.
  Held only while one is under way.
- **Location** (`ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`) — only for *Start a network
  here* and joining one by a tap. Android 12 will not let an app start or join a Wi-Fi Direct
  network without it, and without location being on. **Cabinet never asks where the phone is**:
  nothing in it calls Android's location services, and the permission is asked for only when
  you press that row or tap to join, never before. You can refuse it and everything else works.
- **Wi-Fi state** (`ACCESS_WIFI_STATE`, `CHANGE_WIFI_STATE`) — to start and join that network,
  and to say when Wi-Fi is off.
- **NFC** (`NFC`) — for the tap that joins one. While a phone has a network up and the Nearby
  page open, it answers a tap with the network's name and password, its own name, and its
  certificate's fingerprint; at any other time it answers nothing. A phone with the Nearby page
  open listens for that tap and reads nothing else.

## Server passwords

A server added with a user and password keeps that password in the app's own private storage
on the phone, which no other app can read, and **sealed** there with a key held in the phone's
keystore (AES-256-GCM). The key cannot be taken off the phone, so a copy of the app's settings,
by whatever route, carries no password anyone can read. The settings are also left out of
Android's backups (`allowBackup="false"`). The password is sent only to that server, when
signing in. A server added as a guest has no password to keep.

With Home (`com.wanderwildwood.iori`) signed in to a Nextcloud, "Use the phone's Nextcloud
account" adds that server with no password typed. Cabinet asks Home for the account only after
checking that the app answering really is Home, by its signing certificate. It keeps only that choice; the password stays Home's, is asked for when it is needed, and is let go when Home signs out.
Cabinet also asks Home whether its dark mode switch is on, a yes or no.

## Folders from other apps

A folder added from another app is one you chose in Android's own folder picker, and the access
that comes back covers that folder and nothing else. Removing it from the start page hands the
access back.

## Files fetched from a server

To open or share a file that lives on a server, the app copies it into its own cache on the
phone first and hands the copy to the app that will open it. Those copies are deleted the next
time the app starts, once they are a day old. The one copy that stays is a save that did not
reach the server, below under "Other apps and your servers".

## PDFs

A PDF is read on the phone, by Android's own PDF reader; nothing about it goes anywhere. The
page each one was left at is kept in the app's private storage, for the hundred read most
lately, under a hash of the file's name and size rather than the name itself. A PDF another
app hands over in a form that cannot be read in place is copied into the app's cache first, and
the copy is deleted when it is closed, or a day later if the app was stopped before it could be.

## Text files

A text or Markdown file is read on the phone, a line at a time, by the app itself; nothing about
it goes anywhere, and the app keeps nothing of it but the text size you chose. One another app
hands over is copied into the app's cache to be read, and the copy is deleted when it is closed,
or a day later if the app was stopped before it could be.

## Nearby

The Nearby page speaks [LocalSend](https://localsend.org)'s protocol, and does so only while it
is open. Then, and only then, the phone says on the Wi-Fi that it is there, under the name the
page shows, and listens for offers. Closing the page stops all of it. Nothing nearby can send to
the phone without your Accept; an offer you leave for two minutes is declined. What you accept
goes into Downloads, under its own name or a numbered one beside a name already there, and
nothing in a name can put a file anywhere else.

Transfers go over HTTPS. The phone makes itself a certificate the first time and keeps it in the
app's private storage; LocalSend devices know each other by the SHA-256 of their certificates, so
a send goes only to the device whose certificate matches the one it announced. A device on the
same Wi-Fi learns this phone's name and model while the page is open, as it would of any
LocalSend device.

### Away from Wi-Fi

A network started here is a Wi-Fi Direct network, with a fresh name and an eight-character
password each time, and it is taken down when the Nearby page closes. Anyone within Wi-Fi range
who has the name and password can join it, as with any Wi-Fi network, and can then offer files
like any device on your home Wi-Fi: every offer still asks Accept or Decline.

## The trash

Deleting from the phone's storage or the SD card moves the file into a hidden folder,
`.Cabinet-trash`, at the top of the same storage, with a small text note beside it saying where it
came from and when it was deleted. It stays there seven days and is then removed. It never leaves
the phone and nothing is sent anywhere; the storage access Cabinet already asks for is the only
permission it uses for this. Clearing Cabinet's data does not empty it; the Trash page or deleting
the folder does. Files deleted on a server are not moved: they are deleted there.

## Other apps and your servers

Cabinet lists your servers in Android's own file picker, so another app's Open and Save screens
can reach them. An app gets a file from a server, or writes one into it (or makes a folder,
renames, deletes), only through a file or folder you pick in that picker; Cabinet fetches or
sends it with the sign-in you gave, and never hands the password to the app. Deleting through
the picker removes the file from the server for good.

When an app saves a server's file and the save does not get there (the server cannot be
reached, someone else changed the file meanwhile, or the app does not finish closing it), what
the app wrote is kept on the phone so it is not lost: in Download/Unsent saves, or, if Download
has no room, inside Cabinet's own storage until a later start finds room in Download and moves
it there. A notification says where. That copy is a plain file
in shared storage, which other apps with storage access can read, and it stays until you delete
it: clearing Cabinet's data or uninstalling leaves the copy in Download.

## Other apps asking for a file

When another app asks for a file to open, a place to save one, or a folder, Cabinet shows its own
screens and hands back the one file, the files, or the folder you chose, and nothing else. The app
gets a read grant (and a write grant when it is saving, choosing a folder, or said it would write
the file back), which it may ask to keep across restarts; it reaches only what you chose, and a
folder only from that folder down. Before a folder is given, Cabinet names the asking app (or says "an app" when Android does not tell it), refuses the top of storage and the Download folder, as Android's own picker does, and asks you to confirm the folder by name. Cabinet never lets an app reach another app's private folders,
and refuses any path that climbs out of the phone's shared storage. You can see and remove what
an app was granted in Android's settings for that app. Cabinet learns nothing from this beyond the
request itself, and sends nothing anywhere.

## Links that leave the app

The llama at the foot of the About opens `square.link/u/AGu8oT10` in whatever browser you
have. That is a hand-off: this app does not fetch the page, and it learns nothing about
whether you went there. The page is Square's, and what Square learns from a visit is covered by
Square's own privacy policy.

The About also has the author's website (wanderthe.dev), the contact address, which opens your
mail app, and the app's source code on GitHub; the Licenses page links each library's website.
Each is handed to your browser or mail app in the same way, only when you press it.

<!-- shared-about privacy section -->
## Who we are

Cabinet is made by wander wildwood, an independent developer: one person, not a company. wander wildwood is the data controller for anything the app itself handles, and that is very little. What you put in Cabinet stays on your phone. The only things that go out are the ones described above: the files you open, copy or delete on a server you added, along with the sign-in you gave for it, and the files you send to a nearby device you chose, with this phone's name and model while the Nearby page is open. The developer receives nothing, so the developer holds no data about you.

## How to contact us

Write to email@wanderthe.dev about your data, this policy or anything else. The same address is in the app, under About.

## Your rights

If you are in the EU, the EEA or the UK, the GDPR gives you the right to:

- see the personal data held about you (access)
- have it corrected (rectification) or deleted (erasure)
- limit how it is used (restriction)
- object to its use (objection)
- get a copy to take elsewhere (portability)
- withdraw your consent at any time, where something rests on it
- complain to a data protection supervisory authority, for example the one where you live

Similar laws elsewhere, such as the CCPA in California, give you the right to know, delete and correct, and to opt out of the sale or sharing of your data. Nothing from Cabinet is sold or shared.

Since Cabinet keeps what it stores only on your phone, you can exercise most of these rights yourself: remove a server, and the sign-in kept for it, on the start page, empty the trash on the Trash page (it sits on the phone's storage, so clearing the app's data or uninstalling leaves it there), delete any copies in Download/Unsent saves (they are left there too), clear the app's data in Android's settings, or uninstall the app, which deletes all of it. For anything you cannot do yourself, write to the address above.

If you point Cabinet at a server of your own, what that server keeps is yours to manage.
<!-- /shared-about privacy section -->

<!-- shared-about legal section -->
## Legal basis (EU / EEA and UK)

The app gives the developer no personal data, so the developer needs no legal basis for it under the GDPR. What the app does on this phone, it does for you and for your own use. When it contacts a service or a server, it does so to provide a feature you use (Article 6(1)(b) GDPR).

## How long data is kept

What the app keeps on this phone stays until you delete it, clear the app's data in Android's settings or uninstall the app. Anything saved, shared or synced outside the app stays there until it is removed there. How long a service or a server keeps a request is set by whoever runs it.
<!-- /shared-about legal section -->
