Obsidian Wall v@V@ (debug APK, update over v0.1.0).

A live wallpaper maker for one phone. Built fresh for Mike. v0.2.0 adds animations and triggers to everything that v0.1.0 already does.

What is new in v@V@:
- Animation editor: select a layer, tap ANIM, and pick one motion: FADE IN/OUT, SLIDE IN (from the side you pick), PULSE, SPIN, BOB and GLOW BREATHE. Set the speed in seconds (1 to 20) and the repeat: ONCE, LOOP or COUNT (1 to 20 times). No code and no timeline.
- Triggers per layer: ALWAYS ON; APP OPEN (pick an app); MUSIC PLAYING (any app, Spotify and other players); BATTERY BELOW a percent; CHARGING; TIME OF DAY between two hours (can run past midnight); TAP LAYER (tap the layer on the home screen to start or stop the motion; the layer keeps its open app or open URL tap action).
- Notification access screen with one button that opens the phone's own Notification access page, and a status line that says ON or OFF. APP OPEN and MUSIC PLAYING use a notification listener that you turn on once in Settings. It is not an Accessibility service. If access is OFF, those two triggers wait and the animation screen shows a hint; all other triggers still work.
- Battery safety: motions run only while the home screen is visible. All motion stops when the home screen is hidden or the screen is off, and starts again when you come back. The wallpaper draws about 15 frames a second and holds no wake lock.
- Animations are saved in the current design, in presets and in exported preset files. v0.1.0 presets load unchanged.
- Permissions: no uses-permission entries in the APK: no internet, no storage, no location, no wake lock. The one thing you turn on yourself is notification access, in Settings, and you can turn it off there at any time.
- Everything from v0.1.0 still works the same: live wallpaper, editor, layer screen, presets, words, tap actions.

Install over v0.1.0 (phone only):
1. Back up any presets you made first: open PRESETS and tap EXPORT CURRENT for each one you want to keep. Your design and presets stay when you install over v0.1.0 (same signing key), but a backup is safe.
2. Download obsidian-wall-v@V@-debug.apk below and install it. Do not uninstall v0.1.0 first: uninstalling removes your design and presets.
3. Open Obsidian Wall. The home screen keeps showing your design. Select a layer and tap ANIM to add motion.
4. For APP OPEN or MUSIC PLAYING: tap the NOTIFICATION ACCESS bar on the main screen, then OPEN NOTIFICATION ACCESS SETTINGS, turn on Obsidian Wall, and come back. The bar then says ON.

Not tested on a phone yet: the animation editor, each motion and trigger, the notification listener (app open and music playing), tap to start or stop, and battery use with animations on. Mike tests on the OnePlus 12 and reports back. See the README for the full list.

Left out for later: math in formulas, globals, scripting, timelines with several motions in a row, swipe parallax, extra wallpaper pages, Play Store upload.
