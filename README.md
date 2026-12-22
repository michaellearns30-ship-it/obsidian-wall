# Obsidian Wall

A live wallpaper maker for one phone. Built fresh for Mike (working name, easy to rename later).
Package id: `com.michaellearns.obsidianwall`. Kotlin, plain Android Views, no AndroidX,
no ads, no analytics, no paid services, no paid libraries. Free build on GitHub Actions.

This is our own app. It is not KLWP, and it contains no KLWP name, branding, code or assets.

- Download the latest APK from the Releases page:
  `https://github.com/michaellearns30-ship-it/obsidian-wall/releases/latest`
- v0.2.0 APK:
  `https://github.com/michaellearns30-ship-it/obsidian-wall/releases/download/v0.2.0/obsidian-wall-v0.2.0-debug.apk`
- v0.2.0 SHA256:
  `https://github.com/michaellearns30-ship-it/obsidian-wall/releases/download/v0.2.0/obsidian-wall-v0.2.0-debug.apk.sha256`
- v0.1.0 APK (old): `https://github.com/michaellearns30-ship-it/obsidian-wall/releases/download/v0.1.0/obsidian-wall-v0.1.0-debug.apk`

v0.2.0 keeps everything v0.1.0 does and adds animations and triggers.

## Install v0.2.0 over v0.1.0 (phone only)

1. **Back up presets you made first.** Open **PRESETS** and tap **EXPORT CURRENT** for each
   preset you want to keep. Your design and saved presets stay when you install over v0.1.0
   (same signing key), but a backup is safe.
2. Download the v0.2.0 APK link above on the phone and install it. **Do not uninstall
   v0.1.0 first**: uninstalling removes your design and presets.
3. Open **Obsidian Wall**. The home screen keeps showing your design. Select a layer and tap
   **ANIM** to add motion.
4. Only for the APP OPEN and MUSIC PLAYING triggers: tap the **NOTIFICATION ACCESS** bar on
   the main screen, then **OPEN NOTIFICATION ACCESS SETTINGS**, turn on Obsidian Wall, and
   come back. The bar then says `NOTIFICATION ACCESS: ON`.

A fresh install (new phone, or after uninstalling) works the same way as v0.1.0: install
the APK, open the app, tap **SET WALLPAPER**, then confirm on the phone's own screen.

## Permissions (v0.2.0)

**The app declares zero Android permissions.** There are no `uses-permission` entries in
the APK. No internet, no storage, no location, no contacts, no SMS, no wake lock.

What the APK does contain, and what it means:

| Item | Kind | What it does |
| --- | --- | --- |
| `ObsidianWallService` | Wallpaper service with `BIND_WALLPAPER` on the service | Only the system can bind it, and only after you pick Obsidian Wall as your live wallpaper. Not a permission you grant at install. |
| `WallNotifyListener` | Notification listener with `BIND_NOTIFICATION_LISTENER_SERVICE` on the service | Only the system can bind it, and only after **you** turn on notification access for Obsidian Wall in Settings. Off by default. Not a permission you grant at install. |
| `<queries>` | App list for the pickers | Lets the app list your apps for "Open app" and open `http`/`https` links. Not a permission. |
| System pickers | `ACTION_OPEN_DOCUMENT` / `ACTION_CREATE_DOCUMENT` | Images and preset files go through the phone's own pickers. No storage permission. |

### Notification access: what it is for

The **APP OPEN** and **MUSIC PLAYING** animation triggers need a notification listener.
Android lets you turn it on once on the phone's own settings page. The app has a setup
screen for it (the notification access bar on the main screen, or inside the animation
screen): status **ON** or **OFF**, one button **OPEN NOTIFICATION ACCESS SETTINGS**, and
plain words on what it sees.

- **What it can see:** a notification listener can read the notifications the phone shows:
  which app posted one, and its title, text and buttons. Obsidian Wall uses only two facts:
  (1) which app posted the newest notification, and (2) whether a music or media app says
  it is playing. It does not use the text of notifications and does not store them.
- **What it cannot do:** it cannot see other apps' screens or your taps. It is **not** an
  Accessibility service and it does not use Accessibility.
- **Why it is needed:** without root, this is the only free way Android lets an app know
  that another app is in use or that music is playing. It needs no payment and no service.
- **If it is OFF:** the APP OPEN and MUSIC PLAYING triggers do nothing and wait; the
  animation screen shows the hint "Waiting for notification access". All other triggers
  work. The app itself asks nothing else.
- **How to turn it off:** Settings > Notification access, turn Obsidian Wall off. Or remove
  the app. Nothing is stored and nothing leaves the phone: the app has no internet permission.

Designs, presets and exported copies stay on the phone, in the app's private storage.

## What is new in v0.2.0: animation and triggers

### Animation editor

Select a layer, tap **ANIM**, pick one motion, its speed, a repeat rule and a trigger. No
code and no timeline. The live preview at the top plays the motion while you set it.
Every change saves at once and shows on the home screen.

| Motion | What it does |
| --- | --- |
| `FADE IN/OUT` | Fades from invisible to full and back. ONCE and COUNT end fully visible. |
| `SLIDE IN` | Slides in from the side you pick (LEFT, RIGHT, TOP, BOTTOM) to its place. |
| `PULSE` | Gentle pulse: grows by up to 12% and back. |
| `SPIN` | One slow full turn per cycle. |
| `BOB` | Floats up and down by 12 dp. |
| `GLOW BREATHE` | The drifting glow behind the layers gets brighter and dimmer. Needs **GLOW ON** in the layer screen (EDIT > GLOW). |

- **OFF** removes the animation. With no motion a layer looks the same as in v0.1.0.
- **Speed:** seconds for one cycle, 1 to 20.
- **REPEAT:** `ONCE` (plays once when the trigger starts, then the layer rests), `LOOP`
  (plays again and again while the trigger is on), `COUNT` (plays 1 to 20 times each time
  the trigger starts).
- One animation per layer. A layer can keep its open app or open URL tap action and also
  have an animation.

### Triggers

| Trigger | The motion runs when |
| --- | --- |
| `ALWAYS ON` | The whole time while the home screen is visible (the normal look, now moving). |
| `APP OPEN` | A chosen app has the newest notification. Pick the app from the phone's app list. A music app posts its player notification when it plays, so a music note or wave moves while Spotify plays. |
| `MUSIC PLAYING` | Any app on the phone is playing music or other sound. Works with Spotify and other players (any app with a media session). |
| `BATTERY BELOW` | The battery is lower than the percent you pick (5 to 95). |
| `CHARGING` | The phone is on charge. |
| `TIME OF DAY` | The hour is between the two hours you pick. If the second hour is before the first, it runs past midnight (for example 22:00 to 06:00). |
| `TAP LAYER` | You tap the layer on the home screen to start it; tap again to stop it. A layer with a TAP animation keeps its tap action (open app or open URL) and does both. The editor preview always plays a TAP animation. |

`APP OPEN` and `MUSIC PLAYING` need notification access (see above). Note on APP OPEN:
the listener sees apps that post notifications. An app that posts no notification cannot be
seen. For music apps this matches when they play, because they post their player notification.

### Battery safety

- Motions run only while the home screen is visible.
- All motion stops when the home screen is hidden or the screen is off. When you come back,
  the motions start again from the beginning.
- The wallpaper draws about **15 frames a second** (`FRAME_MS = 66`), the same as the glow
  in v0.1.0. The preview in the app also draws at about 15 frames a second, and only while
  it is on screen.
- No wake lock, no busy loop. Battery and Wi-Fi are read at most every 1.5 seconds. The
  notification listener checks the media state every 2 seconds and only while it is connected.
- Layers with no animation keep the v0.1.0 look; the cost does not change with the number
  of animations.

## What was already in v0.1.0 (still here)

### Live wallpaper

- Draws the current design behind the home screen icons; app icons stay on top.
- Live values: clock, date, battery percent, charging state and Wi-Fi on/off.
- Slow drifting glow (three soft blobs) behind the layers. **GLOW ON / GLOW OFF** in the
  layer screen.
- When you change the design in the editor, the wallpaper reloads it at once.
- Touch on the home screen runs the tap action of the layer under your finger.

### Editor (main screen)

- Preview with the same shape as the phone screen, with the real time, date and battery.
- **SET WALLPAPER** opens the system screen to set Obsidian Wall. The badge at the top says
  `LIVE ON HOME SCREEN` or `NOT SET`.
- **NOTIFICATION ACCESS** bar under the title: status ON or OFF; tap it to open the setup
  screen.
- **PRESETS** opens presets. **HELP** opens the word list, how-to and the trigger list.
- Touch on the preview: tap to select, drag to move, drag the red corner square to resize,
  twist two fingers to rotate.
- Buttons under the preview: **EDIT**, **ANIM**, **LAYERS**, **FWD**, **BACK**, **DELETE**.
- Add buttons: **ADD TEXT**, **ADD SHAPE**, **ADD IMAGE**, **ADD BAR**. Up to 40 layers.

### Layer screen (EDIT)

- **TEXT**: the words (for example `$time$` or `BAT $batt$`), font size 10 to 160 sp,
  NORMAL / BOLD, color row.
- **SHAPE**: RECT / ROUNDED / CIRCLE and a color row.
- **IMAGE**: **PICK IMAGE FROM GALLERY** opens the system picker; centre-cropped.
- **BAR** (progress bar): value (`$batt$`, or a number like 50), fill color, track color.
- All types: width, height, rotation (-180 to 180 degrees), opacity (10 to 100%).
- **TAP ACTION**: NONE / OPEN APP / OPEN URL.
- **GLOW**: GLOW ON / GLOW OFF for the drifting glow behind the layers.

### Presets

- Two built-in presets: **Night Clock** (big clock, date, battery word, battery bar) and
  **Crimson Drift** (soft circles, slate card, clock, day, Wi-Fi word, battery bar).
- **SAVE THE CURRENT DESIGN**: type a name and tap **SAVE AS PRESET**. The same name
  (ignoring case) replaces the old preset. Up to 30 of your own, 40 letters per name.
- Each preset row has **LOAD**; your own presets also have **DELETE**. Built-ins cannot be
  deleted.
- **EXPORT CURRENT**: writes a copy in app storage at `filesDir/presets/<name>.obsidianwall.json`,
  then opens the phone's save picker. **IMPORT FILE**: reads a preset file; a name already in
  use gets ` (2)`, ` (3)` and so on. A foreign file is refused with a plain message.
- Animations are saved in the current design, in presets, and in exported preset files.
  **Old v0.1.0 preset files load unchanged** (they simply have no animations).

Preset file shape (still version 1; the `anim` key appears only on layers that have an
animation, so v0.1.0 files do not have it):

```json
{
  "app": "obsidian-wall",
  "kind": "preset",
  "version": 1,
  "name": "Music Night",
  "design": {
    "name": "Music Night",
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
        "action": { "kind": "NONE", "value": "" },
        "anim": {
          "motion": "PULSE", "side": "LEFT", "duration": 4.0,
          "repeat": "LOOP", "count": 3,
          "trigger": { "kind": "APP_OPEN", "pkg": "com.spotify.music", "percent": 20, "from": 22, "to": 6 }
        }
      }
    ]
  }
}
```

Layer types: `TEXT`, `SHAPE`, `IMAGE`, `PROGRESS`. Shapes: `RECT`, `ROUNDED`, `CIRCLE`.
Tap action kinds: `NONE`, `APP` (package name), `URL` (http or https link).
Motions: `FADE`, `SLIDE`, `PULSE`, `SPIN`, `BOB`, `GLOW`. Sides: `LEFT`, `RIGHT`, `TOP`,
`BOTTOM`. Repeats: `ONCE`, `LOOP`, `COUNT`. Trigger kinds: `ALWAYS`, `APP_OPEN`, `MUSIC`,
`BATT_BELOW`, `CHARGING`, `TIME_RANGE`, `TAP`. `duration` is seconds (1 to 20), `count` is
1 to 20, `percent` is 5 to 95, `from` and `to` are hours 0 to 23. Bad values are pulled into
range; a layer with a bad motion stays and simply has no animation; a layer with a bad type
is skipped; the rest of the preset still loads.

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

A word that is not in the list stays as you typed it (for example `$foo$`). The **HELP**
screen in the app lists the same table.

## Left out for later

- Math inside formulas (for example `$batt$ * 2` or `100 - $batt$`).
- Globals, Kode-style scripting, conditions, lists and data sources other than the words
  above.
- Timelines with several motions in a row, more than one animation per layer, motion on
  screen tilt, and animations for the whole design other than GLOW BREATHE.
- An animation for the layer position itself beyond the six motions listed (no custom paths).
- "Open app" as a true foreground check: the listener sees notifications, not the app window.
- Swipe parallax and extra wallpaper pages.
- Importing presets from other wallpaper apps.
- Landscape layouts, tablets, foldables, Play Store upload.
- Tap actions other than "open app", "open URL" and the TAP LAYER animation toggle.

## Build

Needs JDK 17 and Android SDK platform 35, build-tools 35.0.0. Gradle 8.7 (installed by
`gradle/actions/setup-gradle` in CI), AGP 8.6.1, Kotlin 2.0.21, minSdk 26, targetSdk 35.
Only test dependencies are JUnit 4 and org.json (JVM test only).

```sh
gradle testDebugUnitTest
gradle assembleDebug
```

GitHub Actions (`.github/workflows/release.yml`) runs on push to `main`: it runs the unit
tests, builds the debug APK, checks the APK (right package, zero `uses-permission` entries,
wallpaper service with `BIND_WALLPAPER` and the `WallpaperService` action, notification
listener service with `BIND_NOTIFICATION_LISTENER_SERVICE` and the
`NotificationListenerService` action, and the new screens), uploads
`obsidian-wall-v<version>-debug.apk` and its `.sha256` as an artifact, and attaches both
to the GitHub Release for that version. The APK is debug-signed. Free tier only.

## Tested and not tested (v0.2.0)

Tested on JVM unit tests (98 tests, no phone), all passing. New in v0.2.0 (40 tests in
`AnimationTest`):
- Trigger rules: ALWAYS; APP OPEN needs access, the right package and a non-blank package;
  MUSIC needs access and playing state; BATTERY BELOW is strict and clamps; CHARGING;
  TIME OF DAY includes the start hour, excludes the end hour, wraps past midnight and
  handles equal hours and out-of-range hours; TAP is never a state; which triggers need access.
- Motion curves: ease; fade in and out for LOOP; fade for a finite count stays visible at the
  end; slide remaining distance; pulse; spin; bob up first; glow breathe stays 0.55 to 1.0;
  slide-off distance for each side.
- Runtime: a design with no animations is an empty frame; ALWAYS loop; ONCE runs once then
  rests; COUNT runs exactly that many cycles; a one-time fade ends fully visible; loop fade
  goes in and out; APP OPEN starts when the app appears, resets when it goes, and starts
  from zero when it comes back; MUSIC runs while playing; both do nothing without access;
  battery, charging and time triggers; slide starts fully off screen on each side and ends
  in place; TAP starts and stops, ONCE on tap stops itself; preview plays TAP animations;
  GLOW BREATHE moves the glow only when glow is on; layers without an animation keep their
  normal look.
- Cleaning and words: all values clamped in range; layers get their animation cleaned too;
  hints for no app chosen, waiting for access and glow off; the description line; every
  motion and trigger, repeat and side survives the preset codec; a literal v0.1.0 preset
  file loads unchanged with no animation; a bad animation is ignored and the layer still
  loads; defaults and clamping on load.

From v0.1.0 (58 tests, all still passing): formula words, tap rules, geometry, preset file
codec, presets and layer list edits.

Checked on the built debug APK locally: package `com.michaellearns.obsidianwall`, version
0.2.0, wallpaper service with `BIND_WALLPAPER`, notification listener service with
`BIND_NOTIFICATION_LISTENER_SERVICE`, and zero `uses-permission` entries.

Not tested on a phone yet (Mike should check these on the OnePlus 12):
- Installing v0.2.0 over v0.1.0: that the design and presets are still there, and that the
  home screen keeps working.
- The animation editor: the ANIM button, motion buttons, speed, repeat, COUNT, slide side,
  trigger buttons, each trigger's options, the app picker for APP OPEN, and the live preview.
- Each motion on the real home screen: FADE, SLIDE from each side, PULSE, SPIN, BOB and
  GLOW BREATHE (with GLOW ON). That they look smooth at about 15 frames a second.
- Triggers on the phone: ALWAYS ON; APP OPEN with Spotify (playing and paused, app closed);
  MUSIC PLAYING with Spotify and another player; BATTERY BELOW; CHARGING; TIME OF DAY
  (including past midnight); TAP LAYER to start and stop, with and without a tap action.
- Notification access: the setup screen, the ON/OFF status, the phone's settings page, the
  "waiting for notification access" hint when off, and that triggers work after it is on.
- That motions stop when the home screen is hidden or the screen is off, and start again
  when you come back.
- Battery use over a day with animations on.
- Everything in the v0.1.0 list (wallpaper, editor touch, layer screen, image picker,
  presets export/import), which Mike already tested as working on 2026-12-22.

Report anything that fails, and it gets fixed in the next pass.
