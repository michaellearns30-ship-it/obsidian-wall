# Obsidian Wall

A live wallpaper maker for one phone. Built fresh for Mike (working name, easy to rename later).
Package id: `com.michaellearns.obsidianwall`. Kotlin, plain Android Views, no AndroidX,
no ads, no analytics, no paid services, no paid libraries. Free build on GitHub Actions.

This is our own app. It is not KLWP, and it contains no KLWP name, branding, code or assets.
[PARITY.md](PARITY.md) holds the full KLWP feature checklist and the state of every line.

- **One fixed download link (always the newest version):**
  `https://github.com/michaellearns30-ship-it/obsidian-wall/releases/latest/download/obsidian-wall-debug.apk`
- SHA256 of that file (same fixed link):
  `https://github.com/michaellearns30-ship-it/obsidian-wall/releases/latest/download/obsidian-wall-debug.apk.sha256`
- Versioned copy for this build (v0.3.0):
  `https://github.com/michaellearns30-ship-it/obsidian-wall/releases/download/v0.3.0/obsidian-wall-v0.3.0-debug.apk`
- Releases page: `https://github.com/michaellearns30-ship-it/obsidian-wall/releases/latest`

The CI workflow attaches the same APK under two names: the versioned name (history) and
`obsidian-wall-debug.apk` (the fixed link above). New versions overwrite the fixed name in
each new release, so the fixed link never changes.

v0.3.0 keeps everything v0.1.0 and v0.2.0 do, and starts the KLWP parity work.

## Install v0.3.0 over v0.2.0 (phone only)

1. **Back up presets you made first.** Open **PRESETS** and tap **EXPORT CURRENT** for each
   preset you want to keep. Your design and presets stay when you install over v0.2.0
   (same signing key), but a backup is safe. **Do not uninstall the old version first.**
2. Download the fixed link above on the phone and install it.
3. Open **Obsidian Wall**. Your design and presets are still there. Select a text layer,
   tap **EDIT**, and try a formula like `$if(batt < 20, LOW, OK)$`.
4. The notification access bar is still there for APP OPEN, MUSIC PLAYING, the music words
   and the music tap actions. If it was already ON, it stays ON.

A fresh install works the same way: install the APK, open the app, tap **SET WALLPAPER**,
then confirm on the phone's own screen.

## Permissions (v0.3.0)

**The app declares zero Android permissions.** There are no `uses-permission` entries in
the APK. No internet, no storage, no location, no contacts, no SMS, no wake lock.

| Item | Kind | What it does |
| --- | --- | --- |
| `ObsidianWallService` | Wallpaper service with `BIND_WALLPAPER` on the service | Only the system can bind it, and only after you pick Obsidian Wall as your live wallpaper. |
| `WallNotifyListener` | Notification listener with `BIND_NOTIFICATION_LISTENER_SERVICE` on the service | Only the system can bind it, and only after **you** turn on notification access for Obsidian Wall in Settings. Off by default. |
| `<queries>` | App list for the pickers | Lets the app list your apps for "Open app" and open `http`/`https` links. Not a permission. |
| System pickers | `ACTION_OPEN_DOCUMENT` / `ACTION_CREATE_DOCUMENT` | Images and preset files go through the phone's own pickers. No storage permission. |

### Notification access: what it is for

It is one switch you turn on once on the phone's own settings page (the **NOTIFICATION
ACCESS** bar on the main screen, or inside the animation screen). It now feeds:

- the **APP OPEN** and **MUSIC PLAYING** animation triggers;
- the music words (`$title$`, `$mi(title)$` and the rest);
- the **MUSIC** tap action (play/pause, next, previous, stop).

What it can see: the notifications the phone shows. Obsidian Wall uses only: which app
posted the newest notification, and what the media player says it is playing (title,
artist, album, state, position). It does not use the text of messages, does not store
notifications, and is **not** an Accessibility service. Without root, this is the only
free way Android lets an app know that music is playing. If access is OFF, those triggers
and music words wait (music words are empty); everything else works. Turn it off in
Settings > Notification access at any time.

Designs, presets and exported copies stay on the phone, in the app's private storage.

## What is new in v0.3.0

### 1. Formulas

Between two dollar signs you can now write math, comparisons, conditions and functions.
Old words (`$time$`, `$batt$`, ...) work exactly as before. A word or formula with a
mistake stays as typed, so you can see it on the screen.

| Thing | You can write | Shows |
| --- | --- | --- |
| Math | `$batt + 1$`, `$100 - batt$`, `$2 * (3 + 4)$`, `$10 / 4$`, `$7 % 3$`, `$2 ^ 3$` | 83, 18, 14, 2.5, 1, 8 |
| Compare | `= != < > <= >=` | `true` or `false` |
| Logic | `&` (AND), `\|` (OR), `!` (NOT), brackets | `true` or `false` |
| If | `$if(batt < 20, LOW, OK)$` | `LOW` or `OK` |
| Math functions | `mu(ceil, floor, sqrt, round, min, max, abs, cos, sin, tan, acos, asin, atan, log, ln, pow, rnd, h2d, d2h)` | `$mu(round, 2.6)$` shows 3 |
| Date format | `df(hh:mm)`, `df(EEE dd MMM)`, `df(hh:mm, 0)` | date and time in your format (yyyy, MM, dd, HH, mm, ss, EEE, MMM, h, a) |
| Time span | `tf(seconds, mm:ss)` | `$tf(125, mm:ss)$` shows 02:05; also HH, h, m, s |
| Text | `tc(up, low, cap, len, sub, rep, ell, rev, text...)` | `$tc(up, abc)$` shows ABC; `$tc(sub, 1, 3, hello)$` shows ell |
| Music | `mi(title, artist, album, state, pos, len, percent, package)` | player info (needs notification access) |

Angles in `mu(cos, sin, tan, acos, asin, atan)` are in degrees. Words inside formulas are
not case sensitive. Text in quotes can use `"` or `'`. Unquoted `mm:ss` works as a format.

### 2. New words for text and bars

| Word | Shows | Word | Shows |
| --- | --- | --- | --- |
| `$time$` | 20:34 | `$hour$` | 20 |
| `$time12$` | 8:34 PM | `$minute$` | 34 |
| `$date$` | MON 22 DEC | `$second$` | 5 |
| `$day$` | Monday | `$title$` | track title |
| `$batt$` | 82 | `$artist$` | artist |
| `$charging$` | CHARGING or empty | `$album$` | album |
| `$wifi$` | ON or OFF | `$state$` | PLAYING, PAUSED, STOPPED or NONE |
| `$pos$` | track position, seconds | `$len$` | track length, seconds |

Music words need notification access. Without it they are empty.

### 3. Music tap action

In the layer screen, **TAP ACTION > MUSIC** offers **PLAY/PAUSE**, **NEXT**, **PREVIOUS**
and **STOP**. It controls the player that is playing, or the one that is paused. It needs
notification access. A layer with a TAP LAYER animation keeps both: the tap sends the
music command and starts or stops the animation.

### 4. New items and shapes

- **ADD ICON**: an ICON layer with 32 built-in symbols (star, heart, moon, note, play,
  pause, next, flag, gear and more). Pick the symbol, size and colour. Move and resize it
  on the screen like any layer. Font icon packs are not in this version.
- **SHAPE** now has RECT, ROUNDED, CIRCLE, TRIANGLE and LINE.
- **PROGRESS** now has a STYLE choice: **BAR** or **RING**. A ring fills a circle from the
  top. Its value can be `$batt$`, `$mi(percent)$` or a formula. Set the same width and
  height for a full circle.

The add row now reads: ADD TEXT, ADD ICON, ADD SHAPE, ADD IMAGE, ADD BAR.

### 5. Fixed download link

The release now includes `obsidian-wall-debug.apk` next to the versioned file, so the fixed
link above always downloads the newest build.

## Everything that was already here (still works the same)

### Live wallpaper and editor (v0.1.0)

- Draws the design behind the home screen icons. Live clock, date, battery and Wi-Fi.
- Slow drifting glow behind the layers (GLOW ON / GLOW OFF in the layer screen).
- Editor preview with the phone's shape. Touch: tap to select, drag to move, drag the red
  corner to resize, twist two fingers to rotate. Up to 40 layers.
- **SET WALLPAPER** opens the system screen. Badge: `LIVE ON HOME SCREEN` or `NOT SET`.
- Buttons: **EDIT**, **ANIM**, **LAYERS**, **FWD**, **BACK**, **DELETE**.
- Layer screen: words, font size 10 to 160 sp, NORMAL/BOLD, colours, image picker, bar
  value and colours, width, height, rotation, opacity, tap action, glow.
- Presets: **Night Clock** and **Crimson Drift** built in. Save up to 30 of your own
  (same name replaces), LOAD, DELETE. **EXPORT CURRENT** writes a copy in app storage and
  opens the phone's save picker. **IMPORT FILE** adds a preset file; a used name gets
  ` (2)`, ` (3)`. Up to 30 user presets, 40 characters per name.

### Animation editor and triggers (v0.2.0)

Select a layer, tap **ANIM**, pick one motion, speed (seconds, 1 to 20), repeat and trigger.
Live preview plays it while you set it.

| Motion | What it does |
| --- | --- |
| `FADE IN/OUT` | Fades in and back out. ONCE and COUNT end fully visible. |
| `SLIDE IN` | Slides in from LEFT, RIGHT, TOP or BOTTOM. |
| `PULSE` | Grows by up to 12% and back. |
| `SPIN` | One slow full turn per cycle. |
| `BOB` | Floats up and down by 12 dp. |
| `GLOW BREATHE` | The glow gets brighter and dimmer. Needs GLOW ON. |

| Trigger | The motion runs when |
| --- | --- |
| `ALWAYS ON` | The whole time the home screen is visible. |
| `APP OPEN` | A chosen app has the newest notification. Needs notification access. |
| `MUSIC PLAYING` | Any app is playing music or sound. Works with Spotify and others. Needs access. |
| `BATTERY BELOW` | Battery is lower than the picked percent (5 to 95). |
| `CHARGING` | The phone is on charge. |
| `TIME OF DAY` | Between two picked hours; wraps past midnight. |
| `TAP LAYER` | Tap the layer on the home screen to start it, tap again to stop. The layer keeps its tap action and does both. |

REPEAT: `ONCE`, `LOOP`, `COUNT` (1 to 20 times). Battery rule: all motion stops when the
home screen is hidden or the screen is off, and starts from the beginning when you come
back. The wallpaper draws about 15 frames a second. No wake lock. Battery and Wi-Fi are
read at most every 1.5 seconds; the listener checks media every 2 seconds while connected.
One animation per layer.

## Preset file shape

Still version 1. The `anim` key appears only on animated layers, so v0.1.0 and v0.2.0
files load unchanged. New in v0.3.0: layer type `ICON`, shapes `TRIANGLE` and `LINE`,
tap action kind `MUSIC` with value `TOGGLE`, `NEXT`, `PREVIOUS` or `STOP`. A PROGRESS
layer with `"shape": "CIRCLE"` is a ring.

```json
{
  "app": "obsidian-wall", "kind": "preset", "version": 1, "name": "Music Night",
  "design": {
    "name": "Music Night", "ambient": true, "ambientColor": 4280162859,
    "layers": [
      {
        "id": "m1", "type": "TEXT", "x": 0.5, "y": 0.3, "w": 320.0, "h": 100.0,
        "rotation": 0.0, "opacity": 1.0, "color": 4294962406,
        "text": "$if(mi(state) = PLAYING, title, time)$", "fontSize": 40.0, "bold": true,
        "shape": "RECT", "imageUri": "", "value": "$batt$", "trackColor": 4280953394,
        "action": { "kind": "MUSIC", "value": "TOGGLE" },
        "anim": {
          "motion": "PULSE", "side": "LEFT", "duration": 4.0, "repeat": "LOOP", "count": 3,
          "trigger": { "kind": "MUSIC", "pkg": "", "percent": 20, "from": 22, "to": 6 }
        }
      }
    ]
  }
}
```

Layer types: `TEXT`, `SHAPE`, `IMAGE`, `PROGRESS`, `ICON`. Shapes: `RECT`, `ROUNDED`,
`CIRCLE`, `TRIANGLE`, `LINE`. Tap kinds: `NONE`, `APP`, `URL`, `MUSIC`. Motions: `FADE`,
`SLIDE`, `PULSE`, `SPIN`, `BOB`, `GLOW`. Triggers: `ALWAYS`, `APP_OPEN`, `MUSIC`,
`BATT_BELOW`, `CHARGING`, `TIME_RANGE`, `TAP`. Bad values are pulled into range; a bad
layer type is skipped; a bad animation is ignored; the rest still loads.

## Build and release

Needs JDK 17, Android SDK platform 35, build-tools 35.0.0, Gradle 8.7, AGP 8.6.1,
Kotlin 2.0.21, minSdk 26, targetSdk 35. Test dependencies: JUnit 4 and org.json only.

```sh
gradle testDebugUnitTest
gradle assembleDebug
```

GitHub Actions (`.github/workflows/release.yml`) runs on push to `main`: unit tests, debug
APK build, APK checks (right package, zero `uses-permission` entries, wallpaper service
with `BIND_WALLPAPER`, notification listener with `BIND_NOTIFICATION_LISTENER_SERVICE`,
all screens), uploads artifact `obsidian-wall-v<version>-debug`, creates or updates the
release `v<version>` with `.github/release-notes.md`, and attaches the versioned APK,
`obsidian-wall-debug.apk` and both `.sha256` files. Debug-signed. Free tier only.

## Tested and not tested (v0.3.0)

Tested on JVM unit tests (117 tests, 0 failed) and one local build:

- `FormulaEngineTest` (12 tests, new): arithmetic precedence, live words inside math,
  comparisons, logic, `if` including the unused branch (no zero-divide error), every `mu`
  function, `df` with and without seconds, `tf` formats, all `tc` commands, every `mi`
  value and music words, hour/minute/second, bad formulas staying as typed, progress and
  number with formulas.
- `ItemParityTest` (7 tests, new): ICON layer build and clean, 32 distinct glyphs,
  TRIANGLE/LINE parse and round trip, RING progress round trip, whole design with new
  items through the preset file, music tap rules, an old preset without new fields.
- Still passing: `FormulaTest` 13, `AnimationTest` 40, `GeometryTest` 15,
  `PresetCodecTest` 11, `PresetsTest` 19. The help token test now expects the 16 words.
- Built debug APK locally: package `com.michaellearns.obsidianwall`, versionCode 3,
  versionName 0.3.0, zero `uses-permission` entries (checked with `aapt2 dump permissions`
  and `dump badging`).

**Not tested on a phone yet** (Mike checks on the OnePlus 12):

- Installing v0.3.0 over v0.2.0: design and presets still there, wallpaper still live.
- Formulas on the real wallpaper and preview: math, `if`, `mu`, `df`, `tf`, `tc`; a bad
  formula showing as typed; bar and ring values from formulas.
- Music words with Spotify: title, artist, album, state, pos, len while playing, paused
  and closed; empty when access is OFF or nothing is playing; whether the 2-second poll
  is fast enough for the position.
- Music tap action: PLAY/PAUSE, NEXT, PREVIOUS, STOP on Spotify and another player; with
  access OFF nothing happens; the layer's TAP animation still toggles.
- ICON layer: ADD ICON, the symbol grid, size, colour, drag and resize; that all 32
  symbols draw on this phone.
- TRIANGLE and LINE shapes; RING progress (with equal width and height).
- The Help screen text and the new formula section.
- All v0.2.0 items not yet tested by Mike (animation editor, each motion and trigger,
  notification access screen, battery use with motion on).

Report anything that fails, and it gets fixed in the next pass.
