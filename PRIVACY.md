# Privacy policy — Glass Launcher

**Last updated:** 2025

Glass Launcher is a home screen app for Android. It shows the apps that are already installed on
your phone and lets you arrange them the way you like.

## What the app does not do

- It does not collect, send or share any personal information.
- It has no analytics, no advertising and no tracking.
- It makes no network requests at all. The app works entirely offline.
- It asks for no account, no email address and no location access.

## What stays on your phone

Everything the app saves is written to the private storage of the app and never leaves
your device:

- the apps and folders you put on your home screen
- the apps you hide and the names you give them
- your settings (icon size, columns, theme)
- a counter of crashes, so the launcher can offer a safe mode after a repeated failure

You can wipe all of it at any time with **Settings → Reset launcher**, or by
uninstalling the app.

## Optional permissions

Two features are switched off by default and are only used after you turn them on:

- **Notification access** — used to show the number of unread notifications on an app
  icon, and to show the newest notification of an app when its icon is long-pressed.
  The launcher reads the title and the text of a notification to show it; it never
  sends it anywhere, and nothing is stored on disk.
- **Accessibility service** — used on a few phones (realme ones in particular) to open
  the recent-apps screen, which those phones hide when a third party launcher is set.
  The service never reads what is on the screen.

Both are granted by Android itself in the system settings, and both can be switched off
again at any time.

Two more things are worth naming:

- **Your wallpaper** — the picture you pick is copied into the private storage of the
  app, so it keeps working when the permission to read the gallery runs out. It never
  leaves the phone.
- **Icon packs** — when themed icons are switched on, the launcher asks the installed
  icon pack for its drawables. It reads pictures only, and it does not send anything
  back.

The home screen can also be written to a file you choose, and read back from one. That
file holds the names of your apps and the layout you made; it goes wherever you put
it, and the launcher never reads anything else from it.

## Permissions in the manifest

The app asks for the package visibility that Android requires from a launcher, so that
it can list the apps you installed and open them.

## Children

The app is a utility for adults and is not directed at children.

## Contact

Questions about this policy can go to the issue tracker of the project:
https://github.com/benjiecaranoo

## Changes

If a future version collects anything it does not collect today, this page will say so
before that version is published.
