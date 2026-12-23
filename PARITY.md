# KLWP parity checklist for Obsidian Wall

This file lists every KLWP feature we could find in Kustom's own docs and help pages,
and where Obsidian Wall stands on each one. It is a count, not a feeling.

Sources used (captured 2026-12-23):
- https://docs.kustom.rocks/docs/reference (all reference pages: Functions index and every
  function page, Global Variables, Flows, Open app or shortcut, Dynamic colors, SVG Paths,
  Masks, Animations explained, Complex Animation, Shaders, Resources (kfile), Create APK)
- https://docs.kustom.rocks/docs/general_information/groups_explained/
- https://docs.kustom.rocks/docs/faq/faq_klwp/
- https://docs.kustom.rocks/docs/reference/open_app_or_shortcut/
- Community guides (jagwar.de Kustom beginner guide, wikiHow Kustom guide) for the item list
  and animation parameter names that the official docs do not repeat.

No KLWP code, assets, branding or preset files were used. Only the documented behaviour.

## How to read the state

- **DONE** — built and proved by a JVM unit test or by Mike's phone test (v0.1.0 items).
- **PART** — built weakly: some of the options or controls are there, the rest is not.
  The note says exactly what is missing.
- **MISSING** — not built yet. On the list for a later pass.
- **ABSENT** — deliberately not copied, with the reason. The usual reasons are: needs
  internet (we keep the zero-internet promise), needs a phone permission or paid service,
  needs root, or reads notification text.

## The list

Count from the table below: **156 KLWP lines** — **40 DONE**, **26 PART**, **78 MISSING**, **12 ABSENT**.

That is 40 of 156 lines done. The rest has a named next pass or a reason.

### A. Items and layers

| ID | KLWP feature | State | Obsidian Wall v0.3.0 |
| --- | --- | --- | --- |
| A01 | Text item with live text | PART | TEXT layer (DONE); no font pack, italic, alignment, letter spacing, shadow |
| A02 | Morphing text item | MISSING | Not built |
| A03 | Shape: rectangle and rounded rectangle | DONE | SHAPE RECT and ROUNDED |
| A04 | Shape: circle / oval | DONE | SHAPE CIRCLE |
| A05 | Shape: triangle | DONE | SHAPE TRIANGLE (v0.3.0) |
| A06 | Shape: line | DONE | SHAPE LINE (v0.3.0) |
| A07 | Shape: arc / sector | MISSING | Not built |
| A08 | Shape: SVG path (100x100 viewport, formulas inside) | MISSING | Not built |
| A09 | Shape: polygon, star and other presets | MISSING | Not built |
| A10 | Shape fill: solid colour | DONE | Colour swatches |
| A11 | Shape fill: gradient (linear, radial, sweep) | MISSING | Not built |
| A12 | Shape fill: bitmap texture | MISSING | Not built |
| A13 | Shape stroke / outline width | MISSING | Not built |
| A14 | Image item from storage | DONE | IMAGE layer, phone picker (Mike tested v0.1.0) |
| A15 | Image scale / crop modes (fit, fill, stretch) | PART | Centre-crop only |
| A16 | Image colour filters (tint, blur, grey, saturation) | MISSING | Not built |
| A17 | Icon item with font icon packs | PART | ICON layer with 32 built-in symbols (v0.3.0); no font packs |
| A18 | Progress bar item | DONE | PROGRESS BAR, value 0 to 100 |
| A19 | Progress ring / circular item | DONE | PROGRESS RING (v0.3.0) |
| A20 | Progress segments, min/max, stroke width, styles | PART | 0 to 100 only; no segments or stroke picker |
| A21 | Music player item (cover, title, artist, seek bar, buttons) | PART | Music words + music tap controls (v0.3.0); no cover art picture, no seek bar |
| A22 | Calendar / agenda item | MISSING | Not built |
| A23 | Web get / RSS item | ABSENT | Needs internet; our app keeps zero internet permission |
| A24 | Stack group (items in a row or column) | MISSING | Not built |
| A25 | Overlap group (items on top of each other, scale together) | MISSING | Not built |
| A26 | Komponent (reusable group with its own settings) | MISSING | Not built |
| A27 | Root pages (several screens, number of pages) | MISSING | One screen only |
| A28 | Background (image or colour behind items) | PART | Black canvas + drifting glow; no background image or colour picker |
| A29 | Tiling / repeat / mirror of a group | MISSING | Not built |
| A30 | Hide an item without deleting it | MISSING | Not built |
| A31 | Lock an item in the editor | MISSING | Not built |
| A32 | Rename a layer | MISSING | Layers have automatic names |
| A33 | Duplicate layer, copy and paste between presets | MISSING | Not built |
| A34 | Undo and redo | MISSING | Not built |
| A35 | Layer limit | PART | 40 layers per design (KLWP has no fixed cap) |
| A36 | Move, resize and rotate items by finger on the screen | DONE | Our feature, kept (Mike tested v0.1.0) |
| A37 | Numeric X/Y position entry | MISSING | Drag covers position; no number boxes |
| A38 | Anchor presets (top left, centre, bottom right and so on) | MISSING | Centre position only |
| A39 | Padding / margin inside an item | MISSING | Not built |
| A40 | Rotation, scale, skew, perspective | PART | Rotation field and rotation/scale animation; no skew or perspective |
| A41 | Opacity per item | DONE | 10 to 100% slider (0 in file is accepted) |
| A42 | Visibility formula | MISSING | Not built |
| A43 | Kode / advanced text editor | MISSING | Not built |
| A44 | Touch zone over the wallpaper (invisible hotspot) | DONE | Layer tap boxes with opacity control |

### B. Formulas and live data (KLWP function families)

| ID | KLWP feature | State | Obsidian Wall v0.3.0 |
| --- | --- | --- | --- |
| B01 | `$...$` formulas in text, bar values and touch fields | DONE | v0.3.0 formula engine |
| B02 | Math operators, brackets and precedence | DONE | + - * / % ^ ( ) |
| B03 | Compare and logic operators | DONE | = != < > <= >= & \| ! |
| B04 | IF conditions | DONE | `if(cond, a, b)`; the unused branch is not calculated |
| B05 | MU math utilities | DONE | ceil, floor, sqrt, round, min, max, abs, cos, sin, tan, acos, asin, atan, log, ln, pow, rnd, h2d, d2h |
| B06 | DF date format | DONE | `df(format)` and `df(format, seconds)` |
| B07 | TF time span | DONE | `tf(seconds, mm:ss)` with HH, mm, ss, h, m, s |
| B08 | TC text converter | PART | up, low, cap, len, sub, rep, ell, rev; KLWP has more commands |
| B09 | MI music info | PART | title, artist, album, state, pos, len, percent, package; cover, track, vol return empty |
| B10 | MQ music queue | MISSING | Not built |
| B11 | BI battery info | PART | level and charging only; no temperature, voltage, health, time |
| B12 | SI system info | PART | clock and Wi-Fi on/off; no model, volumes, dark mode, lock state, root size, Material You colours |
| B13 | GV global variables in formulas | MISSING | Globals not built |
| B14 | GH global history | MISSING | Globals not built |
| B15 | LV local variables | MISSING | Not built |
| B16 | FL for loops | MISSING | Not built |
| B17 | CM colour maker / CE colour editor | MISSING | Not built |
| B18 | BP bitmap palette | MISSING | Not built |
| B19 | DP date parser | MISSING | Not built |
| B20 | TU timer utilities | MISSING | Not built |
| B21 | NC network connectivity | PART | Wi-Fi on/off only |
| B22 | NI notification info | ABSENT | We do not read notification text by design |
| B23 | UC unread counters (SMS, missed calls, mail) | MISSING | Not built; needs extra phone permissions |
| B24 | CI calendar events | MISSING | Not built; needs calendar permission |
| B25 | WI current weather, WF forecast, AQ air quality | ABSENT | Need internet; zero-internet promise |
| B26 | AI astronomical info (sunrise, moon) | MISSING | Can be calculated offline; not built |
| B27 | LI location info | ABSENT | Needs location permission |
| B28 | FD fitness data | ABSENT | Needs health service link (paid/third-party dependency) |
| B29 | TS traffic stats | ABSENT | Needs network data; zero-internet promise |
| B30 | RM resource monitor | MISSING | Not built |
| B31 | SH shell command | ABSENT | Needs root on the phone |
| B32 | BR broadcast send and receive | MISSING | Not built |
| B33 | WG web get | ABSENT | Needs internet; zero-internet promise |
| B34 | CD complication data | ABSENT | Watch data; not a phone wallpaper source |
| B35 | Old words `$time$`, `$time12$`, `$date$`, `$day$`, `$batt$`, `$charging$`, `$wifi$` | DONE | Kept from v0.1.0, plus `$hour$`, `$minute$`, `$second$`, `$title$`, `$artist$`, `$album$`, `$state$`, `$pos$`, `$len$` |
| B36 | A bad word or formula stays visible as typed | DONE | Kept; no crash |

### C. Globals

| ID | KLWP feature | State | Obsidian Wall v0.3.0 |
| --- | --- | --- | --- |
| C01 | Globals tab: add, remove and edit globals | MISSING | Not built |
| C02 | Global types: Text, Number, Colour, Toggle, List, Image, Font | MISSING | Not built |
| C03 | `gv(name, default)` in formulas | MISSING | Not built |
| C04 | Touch sets, toggles or moves to next value of a global | MISSING | Not built |
| C05 | Global persistence across reboots and global history | MISSING | Not built |

### D. Animations

| ID | KLWP feature | State | Obsidian Wall v0.3.0 |
| --- | --- | --- | --- |
| D01 | One or more animations on the same item, combined | PART | One animation per layer |
| D02 | Action: fade in / fade out | DONE | FADE IN/OUT |
| D03 | Action: scroll / move by angle and speed | PART | SLIDE IN from 4 sides; no free angle, distance or speed value |
| D04 | Action: scale in / scale out | PART | Fixed PULSE (up to 12%); no scale amount |
| D05 | Action: rotate | PART | Full turn SPIN; no partial turn or anchor |
| D06 | Action: colour filter in / out | MISSING | Not built |
| D07 | Action: shader | MISSING | Not built |
| D08 | Complex animation (values at 0 to 100% keyframes) | MISSING | Not built |
| D09 | ReactOn: Bg Scroll (swipe between home screens) | MISSING | Not built |
| D10 | ReactOn: Gyroscope (tilt) | MISSING | Not built |
| D11 | ReactOn: Global Switch | MISSING | Needs globals |
| D12 | ReactOn: Formula | MISSING | Not built |
| D13 | ReactOn: Music visualizer | MISSING | Not built |
| D14 | ReactOn: Unlock / lock | MISSING | Not built |
| D15 | Parameters: speed / duration | DONE | Seconds per cycle, 1 to 20 |
| D16 | Parameters: Amount | MISSING | Not built |
| D17 | Parameters: Rule (before / after centre) | MISSING | Not built |
| D18 | Parameters: Centre (screen) | MISSING | Not built |
| D19 | Parameters: Anchor | MISSING | Not built |
| D20 | Parameters: ease curve picker | PART | Fixed smooth ease; no picker |
| D21 | Parameters: delay | MISSING | Not built |
| D22 | Parameters: limit and angle | MISSING | Not built |
| D23 | Our motions: BOB and GLOW BREATHE | DONE | Kept from v0.2.0 |
| D24 | Our repeat rules: ONCE, LOOP, COUNT | DONE | Kept from v0.2.0 |
| D25 | Our triggers: ALWAYS ON, APP OPEN, MUSIC PLAYING, BATTERY BELOW, CHARGING, TIME OF DAY, TAP LAYER | DONE | Kept from v0.2.0 |
| D26 | Preview of the animation while editing | PART | Live preview always plays; no separate play button |
| D27 | Motion only while the home screen is visible, about 15 fps | DONE | Our battery rule, kept |

### E. Touch actions

| ID | KLWP feature | State | Obsidian Wall v0.3.0 |
| --- | --- | --- | --- |
| E01 | Open app | DONE | App picker |
| E02 | Open URL | DONE | http and https only |
| E03 | Open shortcut, activity or settings page | MISSING | Not built |
| E04 | Enter an Android intent by hand | MISSING | Not built |
| E05 | Music controls (play/pause, next, previous, stop) | DONE | v0.3.0; needs notification access |
| E06 | Set / toggle global, previous / next list value | MISSING | Needs globals |
| E07 | Trigger a flow | MISSING | Needs flows |
| E08 | Kustom action (scroll page, etc.) | MISSING | Not built |
| E09 | Volume, ringer and other system toggles | MISSING | Not built; some need extra permissions |
| E10 | Send broadcast | MISSING | Not built |
| E11 | Our tap starts or stops the layer animation, tap action still runs | DONE | Kept from v0.2.0 |
| E12 | Several touch events on one item, long press and more | PART | Single tap only |

### F. Look and effects

| ID | KLWP feature | State | Obsidian Wall v0.3.0 |
| --- | --- | --- | --- |
| F01 | FX: blur, dim, saturation, contrast, brightness, colour filter | MISSING | Not built |
| F02 | Masks: Background, Blurred, Clip Next, Clip All | MISSING | Not built |
| F03 | Shaders (Vignette, Scanline, Pixelate, Duotone, CRT, Halftone, Heat Haze, Film Grain, VHS, Chromatic Aberration) | MISSING | Not built |
| F04 | Dynamic colours (Material You, wallpaper palette, image palette) | MISSING | Not built |
| F05 | Text shadow, glow and outline | MISSING | Not built |
| F06 | Font choice, italic, alignment, letter spacing | PART | Size and bold only |
| F07 | Gradient and pattern backgrounds | MISSING | Not built |
| F08 | Our dark editor look and drifting glow | DONE | Kept |

### G. Automation (Flows)

| ID | KLWP feature | State | Obsidian Wall v0.3.0 |
| --- | --- | --- | --- |
| G01 | Flows tab and manual trigger with several steps | MISSING | Not built |
| G02 | Flow triggers: cron, formula, periodic timer, broadcast | MISSING | Not built |
| G03 | Flow actions: set global, delay, pick file, JSON parse, notification, send data | MISSING | Not built |
| G04 | Flow actions that use the internet (HTTP get, remote JSON) | ABSENT | Need internet; zero-internet promise |
| G05 | Shared recipes that call web APIs | ABSENT | Need internet; zero-internet promise |

### H. Presets, files and sharing

| ID | KLWP feature | State | Obsidian Wall v0.3.0 |
| --- | --- | --- | --- |
| H01 | Built-in presets | DONE | Night Clock, Crimson Drift |
| H02 | Save, load, replace and delete user presets | DONE | Up to 30; Mike tested v0.1.0 |
| H03 | Import a preset from storage | DONE | Free here; KLWP Pro charges $6.99 one time for this. No payment in Obsidian Wall |
| H04 | Export a preset file | DONE | Export current through the phone save picker |
| H05 | Theme packs, preset groups, komponent export | MISSING | Not built |
| H06 | Import KLWP `.klwp` preset files | MISSING | KLWP file format is different; our preset file is our own format |
| H07 | Make a preset pack APK | PART | Free debug APK built by GitHub Actions; no Play Store upload |
| H08 | kfile local and remote resources in formulas | MISSING | Not built |
| H09 | One-tap backup and restore of all presets and globals | PART | Per-preset export only |
| H10 | Current design saves itself as you edit | DONE | Every edit saves at once |
| H11 | Old preset files keep loading after an update | DONE | v0.1.0 and v0.2.0 files load unchanged (unit tested) |

### I. App settings and behaviour

| ID | KLWP feature | State | Obsidian Wall v0.3.0 |
| --- | --- | --- | --- |
| I01 | Persistent notification while the wallpaper runs | ABSENT | We show none; nothing to turn off |
| I02 | Update rate / battery settings | PART | Fixed about 15 frames a second; no user setting |
| I03 | Language and date formats | PART | English words only; date tokens use phone time zone |
| I04 | Open a preset from another app (broadcast / content provider) | MISSING | Not built |
| I05 | Touch support on more launchers (five second delay workaround) | PART | Works on launchers that pass touches to live wallpapers; no workaround setting |
| I06 | Zero install permissions | DONE | Zero uses-permission entries in the APK (our promise, kept) |
| I07 | One-time notification access screen with ON/OFF status | DONE | Our screen, kept |
| I08 | No ads, no analytics, no paid service, no root | DONE | Our promise, kept |

## Working rules we keep

1. **On-screen drag stays.** KLWP uses numeric boxes and anchors. Obsidian Wall keeps tap,
   drag, red-resize and two-finger rotate on the preview. Numeric entry and anchors are on
   the list as extra controls, not as a replacement.
2. **Trigger animations stay.** KLWP reacts on scroll, tilt, globals and formulas. Our
   triggers (always, app open, music playing, battery below, charging, time of day, tap)
   stay as they are, and KLWP style triggers are added next to them.
3. **Zero internet stays until Mike says otherwise.** Web get, weather, air quality and
   web flows stay ABSENT because they need the internet permission. If Mike wants them, he
   says so and the permission claim changes with it.
4. **No payment.** Nothing here costs money. KLWP Pro costs $6.99 one time for import and
   extra features; Obsidian Wall does import, animations, presets and export for free.
5. **A phone pass is needed for every visual feature.** JVM tests prove the rules, not
   the look. Mike checks each build on the OnePlus 12.

## What was built in v0.3.0 (this pass)

- Formula engine (`core/Formula.kt`): math, compare, logic, `if`, `mu`, `df`, `tf`, `tc`,
  `mi`; old words and old text stay the same; a bad formula stays as typed.
- Music words and music tap controls (`Watch` and `WallNotifyListener`, `WallActions`).
- ICON layer, TRIANGLE and LINE shapes, RING progress (`WallModel`, `DesignRenderer`,
  `LayerActivity`, `MainActivity`).
- Help screen, README and release notes updated.

## Next passes, in order of value for the core loop

1. Globals (toggle, number, text, colour, list) + `gv()` + tap sets/toggles + global-switch
   and formula animation triggers. This unlocks most KLWP presets.
2. Several animations per layer, more actions (free move, scale in/out, rotate by amount,
   colour filter), ease, delay, amount, and gyroscope / music-visualizer triggers.
3. Groups (Overlap and Stack), layer hiding/locking/renaming, duplicate, undo/redo, and
   numeric position entry next to the on-screen drag.
4. FX and look: gradients, stroke, blur/dim/saturation, masks, dynamic colours, SVG paths.
5. Flows that work offline; kfile; slash preset groups; KLWP file import as a converter
   (read KLWP JSON fields and map them; this is a guess-free format check against real files).

## Never guess

Anything marked MISSING is not built. Anything marked DONE was proved by a unit test in
`app/src/test` or by Mike's phone test of v0.1.0. The phone pass of every v0.3.0 visual
feature is listed in README.md as not tested yet.
