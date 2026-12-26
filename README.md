# Glass Launcher

An iOS-style Android home screen built with Kotlin + Jetpack Compose.
Separate app (package `com.glasslauncher`) — it can be installed next to Clean Launcher.

## What it does

- **Paged home screen** — 4-column grid of pinned apps, 5 rows per page, swipe left/right.
- **Dock magnification** — the dock icon under your finger grows and lifts, the way iOS 16 does it.
- **Edit mode** — long-press the wallpaper and every icon starts to wobble, each with a small minus button to take it off the home screen.
- **Paging with depth** — the page that is coming in sits a little smaller, so the pages feel like they are in space.
- **Page dots** — one dot per page, active page highlighted.
- **Notification badges** — the little red count on an icon, the way iOS shows unread notifications. Settings has a shortcut to the notification access page.
- **Glass dock** — translucent rounded shelf with 4 apps (no labels). Drag dock icons sideways to reorder; drag a home icon onto a slot to replace or swap it.
- **Search pill** — sits above the dock like iOS 16+; tapping jumps to the App Library page.
- **App Library** — the last page: a bold title that scrolls away, a search field, and a dense 4-column grid of every installed app.
- **Squircle icons** — app icons are clipped to a 24% rounded shape, labels are white with a soft shadow so they read on any wallpaper.
- **Long-press actions** — add/remove from home, hide from App Library, app info, uninstall.
- **Drag into a folder** — long-press an icon and drop it on a folder: the folder lights up under your finger and the icon moves in. It works across pages too.
- **Folders** — long-press an app and pick *Put in a new folder*: the folder takes the app's place on the grid and shows its apps on the tile. Tap a folder to open it, rename it, or delete it (its apps go back to the grid).
- **Custom names** — long-press an app and pick *Rename* to give it a name of your own; *Reset name* puts the system name back.
- **Drag to reorder** — long-press a home icon, drag: it follows your finger and the page rearranges live.
- **Settings** — gear top-right: show labels, icon size, sort A–Z, hidden apps.
- **First launch** — pins the first apps alphabetically so the home screen is populated immediately.

## Build

```bash
./gradlew assembleRelease
# APK: app/build/outputs/apk/release/app-release.apk (~1.2 MB)
```

Requires JDK 17 and Android SDK 35. Signed with the same personal key as Clean Launcher
(`keystore.properties`, kept out of git); without that file it falls back to the debug key.



- **Fits the screen** — the home grid follows the height of the screen: in landscape, or with a large
  accessibility font, the pages get shorter instead of clipping a row of icons.
- **Durable writes** — the home layout is written straight through, so a crash right after a drag
  cannot lose the order you just built.

## Robustness

- **Unit tests** — `./gradlew testDebugUnitTest` runs the JVM tests for the home-screen
  ordering rules (`HomeOrdering`) and the drop-slot maths (`PageSlots`). They need no
  device or emulator.
- **Continuous integration** — `.github/workflows/build.yml` runs the tests and the release
  build on every push and pull request, and uploads the APK as a build artifact.
- **Crash fallback** — uncaught exceptions are counted. After three failed starts the
  launcher comes up in **safe mode**: a plain, working list of your apps, with a button to
  try the full launcher again. A launcher that survives a few seconds is forgiven one
  crash, so three crashes spread over months never trigger safe mode.
- **Reset** — Settings → *Reset launcher* wipes the home screen, the dock, the hidden apps
  and all settings, after a confirmation dialog.
- **Rotation and configuration changes** — the activity handles orientation, size and
  density changes itself, so rotating the phone never restarts the launcher.
- **Accessibility** — every home icon exposes its name and its tap / long-press actions
  to TalkBack, and the icon no longer announces the label twice.

## Notes

- No Apple assets, fonts or icons are used — app icons are the real icons from your phone.
- The Recents button is system-owned; on OEM skins (realme UI, ColorOS, MIUI) the system
  may not show recents for any third-party launcher — that limitation also applies here.
- The glass dock is a translucent scrim, not a real backdrop blur (no cross-window blur on
  this Compose path).
