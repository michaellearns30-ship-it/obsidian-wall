Obsidian Wall v@V@ (debug APK, update over v0.2.0).

A live wallpaper maker for one phone. Built fresh for Mike. This version starts the work to match KLWP while keeping every Obsidian Wall feature (on-screen dragging, triggers, animation editor, presets).

One fixed download link (always the newest version):
https://github.com/michaellearns30-ship-it/obsidian-wall/releases/latest/download/obsidian-wall-debug.apk

What is new in v@V@:
- Formulas: words between two dollar signs can now do math and more. Examples: $batt + 1$, $100 - batt$, $if(batt < 20, LOW, OK)$, $batt < 20$. Math: + - * / % ^ and brackets. Compare: = != < > <= >=. Logic: & | !. New functions: mu() for math (ceil, floor, sqrt, round, min, max, abs, cos, sin, tan, pow, rnd and more), df(hh:mm) for date and time in the format you pick, tf(seconds, mm:ss) for time spans, tc() to change text (up, low, cap, len, sub, rep, ell, rev) and mi() for music info.
- New words: $hour$, $minute$, $second$, $title$, $artist$, $album$, $state$, $pos$, $len$. All old words ($time$, $batt$, $wifi$ and the rest) work as before. A word or formula with a mistake stays as you typed it.
- Music info: $mi(title)$, $mi(artist)$, $mi(album)$, $mi(state)$, $mi(pos)$, $mi(len)$, $mi(percent)$, $mi(package)$ read the player that is playing, or paused. Needs notification access; without it they are empty.
- Music tap action: a layer tap can now control music: PLAY/PAUSE, NEXT, PREVIOUS, STOP. Needs notification access. The layer keeps its TAP LAYER animation toggle too.
- New ICON layer: ADD ICON adds a built-in symbol (star, heart, note, play, pause, next and more) with size and color. Move and resize it on the screen like any layer.
- New shapes: TRIANGLE and LINE, next to RECT, ROUNDED and CIRCLE.
- Progress RING: a progress layer can be a BAR or a RING. Set its value to $batt$, $mi(percent)$ or a formula.
- More animations and touch actions are still to come. See PARITY.md in the project for the full KLWP checklist and the state of each item.
- Everything from v0.1.0 and v0.2.0 still works the same: live wallpaper, on-screen drag, resize and rotate, layer screen, ANIM editor, triggers, notification access screen, presets, export and import.

Install over v0.2.0 (phone only):
1. Back up any presets you made first: open PRESETS and tap EXPORT CURRENT for each one you want to keep. Your design and presets stay when you install over v0.2.0 (same signing key).
2. Download obsidian-wall-debug.apk below and install it. Do not uninstall the old version first.
3. Open Obsidian Wall. Your design and presets are still there. Select a text layer and tap EDIT to try a formula like $if(batt < 20, LOW, OK)$.

Permissions: still zero uses-permission entries in the APK: no internet, no storage, no location, no wake lock. Notification access is still the one switch you turn on yourself in Settings; it now also feeds the music words and music controls.

Not tested on a phone yet: all new v@V@ features (formulas on the wallpaper, music words, music tap actions, ICON layer, TRIANGLE and LINE, RING progress). Mike tests on the OnePlus 12 and reports back. See README.md for the full list.
