# Obsidian Wall

A live wallpaper maker for one phone. Built fresh for Mike (working name, easy to rename later).
Package id: `com.michaellearns.obsidianwall`. Kotlin, plain Android Views, no AndroidX,
no ads, no analytics, no paid services, no paid libraries. Free build on GitHub Actions.

This is our own app. It is not KLWP, and it contains no KLWP name, branding, code or assets.
It is a small v1: a live wallpaper, an editor, presets, tap actions and simple words in text.

- Download the latest APK from the Releases page:
  `https://github.com/michaellearns30-ship-it/obsidian-wall/releases/latest`
- v0.1.0 APK:
  `https://github.com/michaellearns30-ship-it/obsidian-wall/releases/download/v0.1.0/obsidian-wall-v0.1.0-debug.apk`
- It does **not** change your home screen by itself. Install it fresh and set it as your
  live wallpaper yourself (steps below).

## Install on the OnePlus 12 (phone only)

1. On the phone, open the v0.1.0 APK link above and tap the download.
2. If Android asks, allow your browser (Brave) to install unknown apps.
3. Open the APK and install. This is a **new, separate app**. Install it fresh. It is not
   an update of Obsidian Core or of any other app.
4. Open **Obsidian Wall** and tap **SET WALLPAPER**, then confirm on the phone's own screen.
   Or use Settings > Wallpaper > Live wallpaper and pick **Obsidian Wall**.
   Your old wallpaper stays available; switch back any time the same way.
5. Edit the design in the app. The home screen updates by itself; you do not need to set the
   wallpaper again after each change.

## Permissions

**The app declares zero Android permissions.** There are no `uses-permission` entries.

- The live wallpaper is a `WallpaperService` that declares `android.permission.BIND_WALLPAPER`
  on the service itself. Only the system can bind it, and it does nothing until you pick it
  as your live wallpaper. This is not a permission you grant at install.
- Images are picked with the phone's own file picker (`ACTION_OPEN_DOCUMENT`). No storage
  permission is needed or asked for. The app keeps read access to the one picture you pick.
- Preset files are exported and imported with the phone's own save/open picker. No storage
  permission is needed. Export also keeps a copy in the app's private storage.
- The manifest lists which apps can be opened (`<queries>` for launcher apps and for
  `http`/`https` links). This is how Android 11+ lets the app list your apps for the
  "Open app" tap action and open links. It is not a permission.
- No internet permission, no location, no contacts, no SMS, no notifications, no wake lock.
- Designs, presets and exported copies stay on the phone, in the app's private storage.

## What v0.1.0 has

### Live wallpaper

- Draws the current design behind the home screen icons and app icons stay on top.
- Live values: clock, date, battery percent, charging state and Wi-Fi on/off.
- Smooth motion: a slow drifting glow (three soft blobs) behind the layers. It can be
  turned off per design with **GLOW ON / GLOW OFF** in the layer screen.
- Low battery cost: about 15 frames a second while the home screen is visible, nothing
  when it is hidden, no wake lock, no busy loop. Battery and Wi-Fi are read again at most
  every 1.5 seconds.
- When you change the design in the editor, the wallpaper reloads it at once.
- Touch on the home screen runs the tap action of the layer under your finger.

### Editor (main screen)

- A preview of the design with the same shape as the phone screen. It shows the same
  picture as the wallpaper, with the real time, date and battery.
- **SET WALLPAPER** opens the system screen to set Obsidian Wall as the live wallpaper.
  The badge at the top says `LIVE ON HOME SCREEN` or `NOT SET`.
- **PRESETS** opens presets. **HELP** opens the word list and how-to.
- Touch on the preview:
  - Tap a layer to select it. Tap empty space to clear the selection.
  - Drag a layer to move it.
  - Drag the red corner square to resize it.
  - Twist two fingers to rotate the selected layer.
- Buttons under the preview (48 dp tall):
  - **EDIT**: words, color, size and the rest for the selected layer.
  - **LAYERS**: a list from top to bottom; tap one to select it.
  - **FWD**: bring the selected layer one step forward (toward the front).
  - **BACK**: send the selected layer one step back (toward the back).
  - **DELETE**: remove the selected layer, with a confirm question.
- Add buttons (54 dp tall): **ADD TEXT**, **ADD SHAPE**, **ADD IMAGE**, **ADD BAR**.
  Up to 40 layers.

### Layer screen (EDIT)

A small live preview at the top and big controls below. Every change saves at once and
shows on the home screen.

- **TEXT**: the words (for example `$time$` or `BAT $batt$`), font size 10 to 160 sp,
  NORMAL / BOLD, and a color row.
- **SHAPE**: RECT / ROUNDED / CIRCLE and a color row.
- **IMAGE**: **PICK IMAGE FROM GALLERY** opens the system picker. The picture is
  centre-cropped into the layer box.
- **BAR** (progress bar): value (`$batt$`, or a number like 50), fill color, track color.
  The bar fills 0 to 100.
- All types: width, height, rotation (-180 to 180 degrees), opacity (10 to 100%).
- **TAP ACTION**: NONE / OPEN APP / OPEN URL.
  - OPEN APP: **CHOOSE APP** opens a searchable list of installed apps.
  - OPEN URL: type a link. It must start with `http://` or `https://`.
- **GLOW**: GLOW ON / GLOW OFF for the drifting glow behind the layers.

### Presets

- Two built-in presets:
  - **Night Clock**: big clock, date, battery word and a battery bar, with a thin crimson
    accent line. Dark and simple.
  - **Crimson Drift**: soft circles, a slate card, clock, day, Wi-Fi word and a battery bar.
- **SAVE THE CURRENT DESIGN**: type a name and tap **SAVE AS PRESET**. The same name
  (ignoring case) replaces the old preset. Up to 30 of your own presets, 40 letters per name.
- Each preset row has **LOAD**. Your own presets also have **DELETE** (with a confirm
  question). Built-in presets cannot be deleted.
- **EXPORT CURRENT**: writes a copy in app storage at
  `filesDir/presets/<name>.obsidianwall.json`, then opens the phone's save picker so you
  can save the preset file anywhere (Drive, Downloads, and so on).
- **IMPORT FILE**: opens the phone's open picker and reads a preset file. A new preset
  with that name is added. A name already in use gets ` (2)`, ` (3)` and so on. A file that
  is not an Obsidian Wall preset is refused with a plain message.

Preset file shape (version 1):

```json
{
  "app": "obsidian-wall",
  "kind": "preset",
  "version": 1,
  "name": "Night Clock",
  "design": {
    "name": "Night Clock",
    "ambient": true,
    "ambientColor": 4280162859,
    "layers": [
      {
        "id": "nc-clock", "type": "TEXT",
        "x": 0.5, "y": 0.3, "w": 320.0, "h": 100.0,
        "rotation": 0.0, "opacity": 1.0, "color": 4294962406,
        "text": "$time$", "fontSize": 96.0, "bold": true,
        "shape": "RECT", "imageUri": "", "value": "$batt$",
        "trackColor": 4280953394,
        "action": { "kind": "NONE", "value": "" }
      }
    ]
  }
}
```

Layer types: `TEXT`, `SHAPE`, `IMAGE`, `PROGRESS`. Shapes: `RECT`, `ROUNDED`, `CIRCLE`.
Tap action kinds: `NONE`, `APP` (package name), `URL` (http or https link).
`x` and `y` are the layer centre as a fraction of the screen (0 to 1). `w`, `h` are dp.
Colors are ARGB numbers. A layer with a bad type is skipped when a file loads; the rest
of the preset still loads.

### Words you can type in text (and in a bar value)

Put a word between two dollar signs. Caps do not matter inside the word.

| Word | Shows | Example |
| --- | --- | --- |
| `$time$` | Time in 24 hours | `20:34` |
| `$time12$` | Time with AM or PM | `8:34 PM` |
| `$date$` | Day, date and month | `MON 22 DEC` |
| `$day$` | Day name | `Monday` |
| `$batt$` | Battery percent | `82` |
| `$charging$` | `CHARGING` when on charge, empty when not | `CHARGING` |
| `$wifi$` | `ON` or `OFF` | `ON` |

You can mix words and plain text: `BAT $batt$` shows `BAT 82`.
A word that is not in the list stays as you typed it (for example `$foo$`), so a mistake
is easy to see. The **HELP** screen in the app lists the same table.

## Left out for later (not in v1)

- Math inside formulas (for example `$batt$ * 2` or `100 - $batt$`). The bar value reads
  a percent word or a plain number only.
- Globals, Kode-style scripting, conditions, lists and data sources other than the seven
  words above.
- An animation editor: layers do not move on their own. The only motion is the slow glow.
- Per-layer animation, text wrapping, fonts from files, image tinting and gradients.
- Home screen swipe parallax and extra wallpaper pages (the wallpaper ignores swipe offset).
- Importing presets from other wallpaper apps.
- Landscape layouts, tablets, foldables, Play Store upload.
- Tap actions other than "open app" and "open URL" (no shortcuts, no toggles, no Tasker).

## Build

Needs JDK 17 and Android SDK platform 35, build-tools 35.0.0. Gradle 8.7 (installed by
`gradle/actions/setup-gradle` in CI), AGP 8.6.1, Kotlin 2.0.21, minSdk 26, targetSdk 35.
Only test dependencies are JUnit 4 and org.json (JVM test only).

```sh
gradle testDebugUnitTest
gradle assembleDebug
```

GitHub Actions (`.github/workflows/release.yml`) runs on push to `main`: it runs the unit
tests, builds the debug APK, checks the APK (right package, zero permissions, wallpaper
service with `BIND_WALLPAPER` and the `WallpaperService` action), uploads
`obsidian-wall-v<version>-debug.apk` and its `.sha256` as an artifact, and attaches both
to the GitHub Release for that version. The APK is debug-signed. Free tier only.

## Tested and not tested (v0.1.0)

Tested on JVM unit tests (58 tests, no phone), all passing:
- Formula words: each word renders the live value; charging and Wi-Fi off; mixing words
  with text; caps ignored; unknown and unclosed words stay as typed; battery clamped to
  0 to 100; progress reads a percent word or a number, clamps, and survives bad input;
  the help list matches the words the code understands.
- Tap rules: only `http` and `https` links are accepted; links with spaces, no scheme,
  `ftp:`, `javascript:` and empty hosts are refused; package names must look like Android
  package names.
- Geometry: move in screen fractions and clamp to the canvas; resize on axis and on a
  rotated layer; size limits; rotation wraps to -180..180; shortest turn for a twist;
  hit test picks the front layer, has a finger pad and follows rotation; resize handle
  position on axis and rotated; handle finger pad.
- Preset file and codec: full round trip of every field for all four layer types;
  colors above the signed Int range; file marker fields; foreign, broken, empty, wrong
  version, missing name and missing layer list are rejected; bad layers are skipped while
  good ones load; missing and duplicate ids get fresh ids; bad numbers are clamped;
  missing fields use defaults; layer cap; zero-layer preset is valid.
- Presets and layers: two built-ins exist and render real words; Night Clock has a big
  clock, date, battery word and battery bar; Crimson Drift uses shapes, words and a bar;
  name cleaning; save adds and replaces (ignoring case); saved designs are cleaned; the
  30-preset limit; delete only removes that preset; import gives unique names (including
  clashes with built-ins) and respects the limit; add, replace, remove, bring forward,
  send back, layer cap of 40, new-layer defaults and the next free spot.
- Debug APK builds locally, and the built APK has the package
  `com.michaellearns.obsidianwall`, the wallpaper service with `BIND_WALLPAPER` and the
  `WallpaperService` action, and zero `uses-permission` entries.

Not tested on a phone yet (Mike should check these on the OnePlus 12):
- Setting the wallpaper: tapping **SET WALLPAPER**, the system preview, confirming, and
  the badge changing to `LIVE ON HOME SCREEN`.
- The live wallpaper on the home screen: that the clock, date, battery and Wi-Fi words
  show the real values and update; that the glow drifts smoothly; that the icons stay on
  top and are readable; that it stops drawing when another app is open.
- Touch on the wallpaper: tapping a layer with "open app" really opens the app, and a
  layer with a link opens the browser.
- The editor on screen: touch targets, the preview size on the real screen, tapping to
  select, dragging, the corner handle, two-finger rotation, and the layer list dialog.
- The layer screen: sliders, color rows, shape and tap action buttons, typing words in
  the text field, the picture picker, the app picker with search, and the URL warning.
- Image layers: that a picked gallery picture stays after the app is closed and shows on
  the home screen (the app keeps read access to the picked file).
- Presets on the phone: save, load, delete, export through the phone's save picker, the
  copy in app storage, and import from a file picked on the phone.
- Battery use over a full day: the frame rate is about 15 a second while visible and zero
  when hidden, but the real cost has not been measured on the phone.

Report anything that fails, and it gets fixed in the next pass.
