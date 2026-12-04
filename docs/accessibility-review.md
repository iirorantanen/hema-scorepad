# Accessibility review

A review of the scoreboard for accessibility and inclusive design, made for issue #66. It records what was measured, what was tried and what was found. It claims no conformance to any standard. Each finding is a ticket, or a comment on an open one; this record fixes nothing.

- **Date:** 2026-12-04.
- **Commit reviewed:** `3742178` on `development` ("feat: share the point log as text"), the Android app and the browser version of the same commit. #79, the settings rework, had not landed: the settings are reviewed as they are.
- **Yardstick:** WCAG 2.2 level AA. Contrast of 4.5:1 for text, and 3:1 for large text (24 px, or 18.66 px bold, and above) and for outlines and other parts of a control. Colour is not the only way to tell things apart, and text still works when resized to 200%. Tap targets are at least 48 dp in the Android app and 48 CSS px in the browser version.
- **Android app:** the test build on the emulator of `docs/agents/emulator.md`, a `pixel_7` of 1080 × 2400 px at 420 dpi, so 1 dp is 2.625 px. Bounds come from `scripts/emulator.sh display` and `uiautomator dump`. "Default" is font scale 1.0, "largest" is 2.0, the largest Android 16 offers.
- **Browser version:** the built site, served as in `docs/agents/browser-check.md`, in Chromium through Playwright, at 375 × 812 CSS px. 200% zoom is a viewport of 188 × 406 CSS px (812 × 375 and 406 × 188 in landscape), which lays the page out as 200% zoom does. Colours and sizes come from `getComputedStyle`, bounds from `getBoundingClientRect`.
- **Displays:** the scoreboard in portrait and landscape, under Points only and Nordic 3–2, with doubles on and with names; a hit entered and Confirm; "Last exchange"; the point log; the new-bout question; the settings; the licences and the privacy text. Each at the default and the largest size.
- **Pictures:** on the branch `ticket-pictures`, directory `ticket-66/`, commit `0173d74`.

## Findings

| # | Finding | Versions | Ticket |
|---|---|---|---|
| F1 | Nothing but colour tells the Red half from the Blue half | both | #115 |
| F2 | The divider and the edges of the zones, Confirm and Double are below 3:1 against black | both | #116 |
| F3 | In landscape at the largest font size, under Nordic 3–2 with names, the scores are cut off | Android | #117 |
| F4 | At 200% zoom the names cover the scores, and the zones fall below 48 px and lose their digits | browser | #118 |
| F5 | In the point log an entry runs into its score | both | #119 |
| F6 | After the names are cleared the two scores can stay different sizes | Android | #120 |
| F7 | The new-bout question does not say it clears the names | both | #121 |
| F8 | A deduction needs a held touch: no keyboard way, no screen reader way in the browser, none for a referee who cannot hold | both | #122 |
| F9 | No live region tells a screen reader what a tap changed; Double and Confirm come late in the reading order; ⚙'s name in the Android app is the glyph | both | #123 |
| F10 | A whole bout refereed with TalkBack and with VoiceOver, by a person | both | #124 |
| F11 | The scoreboard is in English only | both | #125 |
| F12 | A long right-to-left name is cut at its start | browser | #126 |
| F13 | On an iPhone a signal gives nothing until the flash is switched on; the sound alone has nothing to see | browser | #127 |
| F14 | A fencer who cannot hear gets nothing in place of the sound | both | #128 |
| F15 | In the settings: the volume buttons switch is 46.9 dp; at 200% zoom 24 px of the settings are cut off; the switches and ruleset choices as #79 settles | both | [#79, comment](https://github.com/iirorantanen/hema-scorepad/issues/79#issuecomment-7417718238) |

## Colour

Red `#FF5252` and Blue `#4DA3FF` are the same in both versions (`Fencer.colour` in the Android `Screen.kt`, `.red` and `.blue` in `scoreboard.css`).

| Where | Red told from Blue by | Result |
|---|---|---|
| A half, no names | colour only; Swap changes the side | **fail**, F1 |
| A half, with names | colour and the name | pass |
| A flash of a point | colour and which half lights | pass |
| A flash of any other signal | white over the whole display, in the signal's rhythm | pass |
| A lit zone | colour and its place in that fencer's half | pass |
| The point log | the words "Red" and "Blue", and colour | pass |
| The settings' name fields | the words "Red" and "Blue", and colour | pass |
| A screen reader | "Red 3", "Blue hit 2" | pass |

The two colours simulated with the matrices of Machado et al. (2009) at full severity, and in greyscale. ΔE is CIE76 in CIELAB.

| Vision | Red | Blue | ΔE | Luminance contrast |
|---|---|---|---|---|
| Typical | `#FF5252` | `#4DA3FF` | 110.1 | 1.22:1 |
| Protanopia | `#827850` | `#79A9FF` | 74.1 | 1.88:1 |
| Deuteranopia | `#AE9E4D` | `#5F98FD` | 101.1 | 1.05:1 |
| Tritanopia | `#FF1D54` | `#00B9C5` | 123.7 | 1.57:1 |
| Greyscale | `#909090` | `#A0A0A0` | 6.1 | 1.22:1 |

Under each colour-vision deficiency the hues stay far apart, red turning olive or khaki and blue staying blue, so a referee with one of them can still tell the halves by colour. In greyscale they are nearly the same grey: F1.

## Eyesight

### Contrast

The same colours are in both versions: Compose's `Color.LightGray`, `Color.Gray`, `Color.DarkGray` and `Color.Yellow` are `#CCCCCC`, `#888888`, `#444444` and `#FFFF00`, and the style sheet uses the same values. Ratios are WCAG 2.2's.

| Text, outline or control | Colour on background | Ratio | Needs | Result |
|---|---|---|---|---|
| Red score, name, unlit zone digit | `#FF5252` on `#000000` | 6.58:1 | 3:1 | pass |
| Blue score, name, unlit zone digit | `#4DA3FF` on `#000000` | 8.00:1 | 3:1 | pass |
| Red zone digit on an unlit zone | `#FF5252` on `#202020` | 5.11:1 | 3:1 | pass |
| Blue zone digit on an unlit zone | `#4DA3FF` on `#202020` | 6.21:1 | 3:1 | pass |
| Digit on a lit Red zone | `#000000` on `#FF5252` | 6.58:1 | 3:1 | pass |
| Digit on a lit Blue zone | `#000000` on `#4DA3FF` | 8.00:1 | 3:1 | pass |
| Lit Red zone against an unlit one | `#FF5252` on `#202020` | 5.11:1 | 3:1 | pass |
| Lit Blue zone against an unlit one | `#4DA3FF` on `#202020` | 6.21:1 | 3:1 | pass |
| Unlit zone, and the gap between two zones | `#202020` on `#000000` | 1.29:1 | 3:1 | **fail**, F2 |
| Divider | `#444444` on `#000000` | 2.16:1 | 3:1 | **fail**, F2 |
| Bout timer, running | `#FFFFFF` on `#000000` | 21.00:1 | 3:1 | pass |
| Bout timer, paused | `#888888` on `#000000` | 5.92:1 | 3:1 | pass |
| Bout timer, paused against running | `#888888` against `#FFFFFF` | 3.54:1 | 3:1 | pass |
| "Last exchange" | `#FFFF00` on `#000000` | 19.56:1 | 3:1 | pass |
| Control bar label | `#CCCCCC` on `#000000` | 13.08:1 | 4.5:1 | pass |
| Confirm and Double, text | `#FFFFFF` on `#202020` | 16.29:1 | 4.5:1 | pass |
| Confirm and Double, box | `#202020` on `#000000` | 1.29:1 | 3:1 | **fail**, F2 |
| Dialog title and text | `#FFFFFF` on `#202020` | 16.29:1 | 4.5:1 | pass |
| Dialog note, release number, control label | `#CCCCCC` on `#202020` | 10.15:1 | 4.5:1 | pass |
| Red label and point log entry in a dialog | `#FF5252` on `#202020` | 5.11:1 | 4.5:1 | pass |
| Blue label and point log entry in a dialog | `#4DA3FF` on `#202020` | 6.21:1 | 4.5:1 | pass |
| Name field, text | `#FFFFFF` on `#000000` | 21.00:1 | 4.5:1 | pass |
| Name field, outline against the dialog | `#888888` on `#202020` | 4.60:1 | 3:1 | pass |
| Name field, outline against the field | `#888888` on `#000000` | 5.92:1 | 3:1 | pass |
| Flash, Red | `#FF5252` on `#000000` | 6.58:1 | 3:1 | pass |
| Flash, Blue | `#4DA3FF` on `#000000` | 8.00:1 | 3:1 | pass |
| Flash, white | `#FFFFFF` on `#000000` | 21.00:1 | 3:1 | pass |
| Browser version, focus ring on the scoreboard | 1 px `#FFFFFF` outside 2 px `#101010`, on `#000000` | 21.00:1 | 3:1 | pass |
| Browser version, focus ring in a dialog | 1 px `#FFFFFF` outside 2 px `#101010`, on `#202020` | 16.29:1 | 3:1 | pass |

The paused and running bout timer differ in shade only, at 3.54:1, and the running one changes its reading every second; a screen reader hears "start" or "pause" in the browser version and "Start the bout timer" or "Pause the bout timer" as the action in the Android app.

### Sizes

| Text | Android app | Browser version |
|---|---|---|
| Score | fills its half: 911 px tall in portrait, 99 px in landscape under Nordic 3–2 with names | fills its half: 201 CSS px in portrait |
| Bout timer | 56 sp bold | 56 px bold |
| "Last exchange" | 24 sp bold, yellow | 24 px bold, yellow |
| Name on a half | 24 sp bold | 24 px bold |
| Control bar labels | 18 sp | 18 px |
| Confirm | 24 sp bold | 24 px bold |
| Double | 18 sp | 18 px |
| Dialog title | 20 sp bold | 20 px bold |
| Dialog text and point log | 18 sp | 18 px |
| Licences and privacy text | 14 sp | 14 px |

At font scale 2.0 Android scales large text less than small: the bout timer's text grows from 172 px to 188 px tall, while a control bar control grows from 126 px to 156 px. Each text below 24 sp passes 4.5:1 above, and the licences, at 14 sp, are 16.29:1. Their lines are broken by hand at 80 characters, so they wrap raggedly on a phone; AA asks nothing of that.

### Resized to 200%

| Display | Android app, font scale 2.0 | Browser version, 200% zoom |
|---|---|---|
| Portrait, Points only, names, doubles | pass: the control bar takes a second row | pass |
| Portrait, Nordic 3–2, names, doubles | pass; Confirm covers the inner corner of each 3 zone by 119 px, as by 100 px at the default size | **fail**: names over the scores, zones 45 px, F4 |
| Landscape, Points only, names, doubles | pass: score 264 px | **fail**: names over the scores, scores 47 px, F4 |
| Landscape, Nordic 3–2, names, doubles | **fail**: scores 55 px, cut to the top of the digit, F3 | **fail**: scores 40 px, zones 24 px with no digit, over the bout timer, F4 |
| Point log | **fail**: "BlueRed 0 –", F5; at the default size already "no hit0", F5 | **fail**: "RedRed 1", cut off, F5 |
| New-bout question | pass | pass |
| Settings | pass: labels wrap, controls touch | **fail**: 24 px cut off at the right, F15 |
| Licences and privacy text | pass: the text scrolls, Close stays | pass: the text scrolls, Close stays |

The browser version's `main` has `touch-action: none`, so a pinch does not zoom the scoreboard; page zoom and the browser's text size do. Reading the display with the names cleared turned up F6 at the default size: the two scores stayed different sizes.

## Hearing

A signal is a vibration, a flash when the flash is on, and for the last exchange and the end of the bout a sound when the sound is on (`DeviceEffects.kt` in both versions, `docs/behaviour.md`).

| Where | Vibration | Flash | Sound | Seen or felt for every signal |
|---|---|---|---|---|
| Android app | every signal | when on | when on, 2 signals | yes: the vibration, also for the two sounded |
| Android app, vibration off in Android's settings | none | when on | when on | with the flash on; with it off the referee has switched vibration off for the whole phone, and `docs/behaviour.md` names the flash as the way then: not a finding |
| Browser, Chrome on Android | every signal, unless the phone's sound mode stops it | when on | when on, after a first tap | yes, as the Android app |
| Browser, iPhone, defaults (flash off, sound off) | none | off | off | **no**: nothing at all, F13 |
| Browser, iPhone, sound on, flash off | none | off | 2 signals | **no**: points give nothing, the two sounded are only heard, F13 |
| Browser, iPhone, flash on | none | every signal | when on | yes: the flash |

The flash lights at most three times in any one second (`docs/behaviour.md`), within WCAG 2.3.1. No signal plays at 0:00, in sound or otherwise, by design.

A fencer who cannot hear misses what the sound gives the others: the last exchange and the end of the bout. The flash and "Last exchange" are on the referee's phone, facing the referee: F14. A referee who cannot hear misses nothing in the Android app, where every sounded signal also vibrates.

## Screen reader

The bout was played through what a screen reader is given, not with one: in the Android app through the descriptions, roles, states and actions of `uiautomator dump`, with the action labels read from `Screen.kt` (the dump does not show them); in the browser version through Chromium's accessibility tree, each step done by role and accessible name. A step counts as done when the tree offers it with a name that says what it does, and doing it changed the bout as the step says.

| Step | Android, Points only | Android, Nordic 3–2 | Browser, Points only | Browser, Nordic 3–2 |
|---|---|---|---|---|
| Open the settings | done; its text "⚙" is its name, "Open the settings" only its action label, F9 | done, the same | done, "Open the settings" | done |
| Enter both names | done, "Red's name", "Blue's name" | not repeated: same fields | done, "Red's name" | done, both |
| Choose the ruleset | done; which one is chosen only in the value above, F15 | done | done; the value is a status | done |
| Switch doubles on | done; the button is "Switch on", the setting only in its action, F15 | not repeated: same control | done, "Switch the doubles on" | done |
| Close the settings | done, by back; no Close control, F15 | done, by back | done, "Close the settings" | done |
| Start and pause the bout timer | started, "Bout timer 0:30"; ran to 0:00 without a pause | not repeated: same control | done, "Bout timer 3:00, start", then ", pause" | done |
| "Last exchange" | done: said by a live region | not repeated | not repeated: same `aria-live` region | not repeated |
| Award a point | done, "Red 0"; no live region says the new score, F9 | — | done, "Red 0, award a point, hold to deduct a point from Red"; the button's name changes, no live region says it, F9 | — |
| Enter a hit | — | done, "Red hit 3", checked when lit | — | done, "Red hit 3, enter the hit, hold to deduct a point from Red", pressed when lit |
| Confirm the exchange | — | done, "Confirm the exchange: Red 3, Blue no hit"; after all four zones, F9 | — | done; after all four zones, F9 |
| Deduct a point | done, as a long-click, "Deduct a point from Red" | done | **not done**: the name says "hold to deduct", but activating the half awards a point, F8 | **not done**, F8 |
| Record a double | done, "Double 0, record a double"; last in the reading order, F9 | done | done; after the halves, F9 | done |
| Undo | done; no live region says what was undone, F9 | done | done; no live region says it, F9 | done |
| Point log, open and read | done: each entry and its score as text | done | done: a list in a dialog with a heading | done |
| Point log, close | done, by back | done | done, "Close the point log" | done |
| Swap sides | done; the reading order follows the sides | done | done; the reading order follows the sides | done |
| New bout, question and confirm | done, "Start a new bout?", Cancel, New bout | done | done, "Keep the current bout", "Clear the current bout" | done |

Every step was done, except two. The deduction in the browser version could not be done: F8. Pausing the bout timer in the Android app was not tried, because the 0:30 bout timer ran out first; it is the same control and action as starting it, "Pause the bout timer" while running. The Android app's deduction is an action TalkBack offers, which was not tried with TalkBack. Whether a screen reader says the changed name of the control that has the focus, as the browser version's score after a tap, the tree cannot show. A trial of a whole bout with TalkBack and with VoiceOver is F10.

## Touch and motor

### Bounds, Android app

In px of the 1080 × 2400 display, and in dp. Portrait, except the zone in landscape. In landscape the control bar, Double and Confirm had the same sizes; the dialogs were measured in portrait only.

| Control | Default | Result | Largest | Result |
|---|---|---|---|---|
| Undo | 152 × 126, 57.9 × 48.0 dp | pass | 224 × 156, 85.3 × 59.4 dp | pass |
| Log | 126 × 126, 48.0 × 48.0 dp | pass | 172 × 156, 65.5 × 59.4 dp | pass |
| Swap | 157 × 126, 59.8 × 48.0 dp | pass | 233 × 156, 88.8 × 59.4 dp | pass |
| New bout | 242 × 126, 92.2 × 48.0 dp | pass | 374 × 156, 142.5 × 59.4 dp | pass |
| ⚙ | 126 × 128, 48.0 × 48.8 dp | pass | 126 × 170, 48.0 × 64.8 dp, second row | pass |
| Double | 248 × 127, 94.5 × 48.4 dp | pass | 369 × 127, 140.6 × 48.4 dp | pass |
| Confirm | 312 × 199, 118.9 × 75.8 dp | pass | 424 × 237, 161.5 × 90.3 dp | pass |
| Bout timer | 1080 × 214, 411 × 81.5 dp | pass | 1080 × 230, 411 × 87.6 dp | pass |
| Zone, portrait | 537 × 472, 204.6 × 179.8 dp | pass | 537 × 419, 204.6 × 159.6 dp | pass |
| Zone, landscape | 1061 × 174, 404.2 × 66.3 dp | pass | 1061 × 159, 404.2 × 60.6 dp | pass |
| Settings: name field | 546 × 126, 208.0 × 48.0 dp | pass | 546 × 126 in the tree, about 152 px drawn, 58 dp | pass |
| Settings: Points only | 273 × 126, 104.0 × 48.0 dp | pass | 425 × 156, 161.9 × 59.4 dp | pass |
| Settings: Nordic 3–2 | 277 × 126, 105.5 × 48.0 dp | pass | 331 × 248, 126.1 × 94.5 dp | pass |
| Settings: −30 s, +30 s | 157 × 126, 59.8 × 48.0 dp | pass | 233 × 156, 88.8 × 59.4 dp | pass |
| Settings: −1, +1 | 126 × 126, 48.0 × 48.0 dp | pass | 130 × 156, 49.5 × 59.4 dp | pass |
| Settings: Switch off, bout length and point cap | 253 × 126, 96.4 × 48.0 dp | pass | 289 × 248, 110.1 × 94.5 dp | pass |
| Settings: Switch on, flash and sound | 247 × 126, 94.1 × 48.0 dp | pass | 382 × 156, 145.5 × 59.4 dp | pass |
| Settings: Switch on, volume buttons | 247 × 123, 94.1 × 46.9 dp | **fail**, F15 | 382 × 156, 145.5 × 59.4 dp | pass |
| Settings: Switch off, doubles | 253 × 126, 96.4 × 48.0 dp | pass | 393 × 156, 149.7 × 59.4 dp | pass |
| Settings: Licences | 228 × 126, 86.9 × 48.0 dp | pass | 350 × 156, 133.3 × 59.4 dp | pass |
| Settings: Privacy | 195 × 126, 74.3 × 48.0 dp | pass | 294 × 156, 112.0 × 59.4 dp | pass |
| Point log: Share | 163 × 126, 62.1 × 48.0 dp | pass | 240 × 156, 91.4 × 59.4 dp | pass |
| New bout: Cancel | 186 × 126, 70.9 × 48.0 dp | pass | 279 × 156, 106.3 × 59.4 dp | pass |
| New bout: New bout | 242 × 126, 92.2 × 48.0 dp | pass | 374 × 156, 142.5 × 59.4 dp | pass |
| Licences: Close (the privacy text has the same dialog) | 160 × 126, 61.0 × 48.0 dp | pass | 237 × 156, 90.3 × 59.4 dp | pass |

### Bounds, browser version

In CSS px. "Default" is 100% at 375 × 812, "200%" is 188 × 406, landscape 812 × 375 and 406 × 188.

| Control | Default | Result | 200% | Result |
|---|---|---|---|---|
| Undo | 63 × 48 | pass | 63 × 48 | pass |
| Log | 48 × 48 | pass | 48 × 48 | pass |
| Swap | 65 × 48 | pass | 65 × 48 | pass |
| New bout | 102 × 48 | pass | 102 × 48, second row | pass |
| ⚙ | 48 × 48 | pass | 48 × 48, second row | pass |
| Double | 97 × 48 | pass | 97 × 48 | pass |
| Confirm | 138 × 76 | pass | 138 × 76 | pass |
| Bout timer | 375 × 81 | pass | 188 × 81 | pass |
| Score, landscape, Points only | 405 × 234 | pass | 202 × 47 | **fail**, F4 |
| Score, landscape, Nordic 3–2 | 405 × 133 | pass | 202 × 40 | **fail**, F4 |
| Zone, portrait | 187 × 159 | pass | 93 × 45 | **fail**, F4 |
| Zone, landscape | 405 × 50 | pass | 202 × 24 | **fail**, F4 |
| Settings: name field | 218 × 48 | pass | 87 × 48 | pass |
| Settings: ruleset choices | 114 × 48, 112 × 48 | pass | 63 × 66, 61 × 66 | pass |
| Settings: −30 s, +30 s | 69 × 48 | pass | 48 × 66 | pass |
| Settings: −1, +1 | 48 × 48 | pass | 48 × 66 | pass |
| Settings: switches | 104 × 48 to 105 × 48 | pass | 48 × 66 to 105 × 48 | pass |
| Settings: Licences, Privacy | 94 × 48, 81 × 48 | pass | 66 × 48, 58 × 48 | pass |
| Settings: Close | 65 × 48 | pass | 65 × 48 | pass |
| Point log: Share, Close | 68 × 48, 65 × 48 | pass | 63 × 48, 61 × 48 | pass |
| New bout: Cancel, New bout | 77 × 48, 102 × 48 | pass | 54 × 66, 70 × 66 | pass |
| Licences and privacy: Close | 65 × 48 | pass | 65 × 48 | pass |

### Touch and hold, keyboard

- **Deducting without holding.** Both versions deduct with a touch held for 400 ms on a half or a zone; the Android app's volume buttons deduct with a hold too. A referee who cannot hold a touch has no other way: F8. The Android app also offers the deduction as an accessibility action, for TalkBack.
- **Keyboard alone, browser version.** Tab reaches every control in the order of the page, and a dialog closes with Escape. Enter and Space award a point; holding either for 1.2 s awards one as well, and nothing deducts: F8.
- **Spacing.** At the largest font size some controls of the Android settings touch with no gap; each is still at least 48 dp.

## Inclusive design

Every text the referee sees was read in both `Screen`s and `index.html`, with `README.md`, the store listing (`fastlane/metadata/android/en-US/`) and `privacy.txt`.

- **Language.** English only, in both versions and the store listing: F11. A name in Arabic shows shaped and in the right order; a long one is cut at its start, not its end: F12. A name in another script is marked as English on the page: F11.
- **Culture.** The bout timer reads m:ss, which needs no translation. Red and Blue follow a convention of HEMA tournaments, and `GLOSSARY.md` fixes them; F1 asks for a cue besides colour, not for other colours.
- **Gender.** The texts call a fencer and a referee "the fencer" and "the referee", and use "their" (`README.md`, `docs/behaviour.md`, `GLOSSARY.md`). No text gives a fencer or a referee a gender. Pass.
- **Age.** Covered by eyesight and by touch and motor above: the large font, 200% zoom and the tap targets.
- **Turned up along the way.** The new-bout question leaves out that New bout clears the names: F7. In the Android app the two scores can stay different sizes after the names are cleared: F6.

## Not tried, and why

- **TalkBack and VoiceOver themselves.** The emulator's system image has no TalkBack, and the review had no iPhone: F10 asks a person to try both.
- **Safari and an iPhone.** The browser check runs Chromium only (#72): pinch zoom, Safari's text size, the flash and the sound on an iPhone were read from the code and `docs/behaviour.md`, not seen.
- **A real phone and hall.** How a signal feels, how the display reads from the sideline and in glare (`docs/agents/emulator.md`, "What the emulator cannot show").
- **Typing a right-to-left name in the Android app.** `adb shell input text` types no Arabic, so F12 is seen in the browser version only.
- **Names in Chinese, Japanese or Korean.** The runner's Chromium has no font for them and drew boxes; phones have such fonts.
- **Font scales between 1.0 and 2.0, and tablets.** Only the default and the largest were measured, on a phone.
- **The Android app with a hardware keyboard or a switch.** Not tried.
- **A screen reader reading a changed name of the focused control.** Whether it says the new score after a tap in the browser version is left to F10.
