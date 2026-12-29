# Running the app on an emulator

The sequence for checking on a device what the app looks like and what it does. Commands run from the repo root.

From step 3 on, every command is a verb of `scripts/emulator.sh`. The script reads the SDK path from `local.properties` and keeps adb on the emulator while a phone is plugged in. `scripts/emulator.sh adb <arguments>` runs any other adb command the same way. `local.properties has no sdk.dir` from the script means stop and report it, as the Gradle build needs the same line. A second device runs beside the first for checks between two devices: step 12. An Android 11 device checks what Android 8 to 11 does differently: step 13. An Android TV shows what the app does on a TV: step 14.

## 1. Emulator and system image, once per machine

```bash
SDK=$(sed -n 's/^sdk.dir=//p' local.properties); ls $SDK/emulator/emulator $SDK/system-images/android-36/default/x86_64/system.img
```

If either file is missing, **ask the maintainer before downloading**: the two packages are roughly 1 GB to download and 3 GB on disk, and the command accepts their SDK licences. After a yes:

```bash
SDK=$(sed -n 's/^sdk.dir=//p' local.properties); yes | $SDK/cmdline-tools/latest/bin/sdkmanager emulator "system-images;android-36;default;x86_64"
```

If `$SDK/emulator/emulator -list-avds` does not print `hema-scorepad`, create the virtual device:

```bash
SDK=$(sed -n 's/^sdk.dir=//p' local.properties); echo no | $SDK/cmdline-tools/latest/bin/avdmanager create avd --name hema-scorepad --package "system-images;android-36;default;x86_64" --device pixel_8
```

Done when `$SDK/emulator/emulator -list-avds` prints `hema-scorepad`. The virtual devices of the names before ADR 0046 are no longer used and can be deleted.

In GitHub Actions, begin at step 3: on the first boot of a run, `scripts/emulator.sh boot` does steps 1 and 2 itself, which adds about 35 seconds. Its virtual device is a `pixel_7` where the runner's tools have no `pixel_8`. The display is the same size, 1080 by 2400 at 420 dpi, and bounds are read from step 5 on every machine, never carried over from another.

## 2. KVM

```bash
SDK=$(sed -n 's/^sdk.dir=//p' local.properties); $SDK/emulator/emulator -accel-check
```

Done when the output contains `is installed and usable`.

If it contains `This user doesn't have permissions to use KVM (/dev/kvm)`, stop work and report this command to the maintainer, who runs it and logs in again:

```bash
sudo gpasswd -a "$USER" kvm
```

On any other output, stop work and report the output.

## 3. Start the headless emulator

```bash
scripts/emulator.sh boot
```

The emulator keeps running after the command returns, until step 11. The boot takes about 20 seconds. Done when it prints `booted`.

## 4. Install and launch

```bash
scripts/emulator.sh install
```

Done when it prints `Installed on 1 device.` and `Status: ok`.

The app installed is the test build, `io.github.iirorantanen.hemascorepad.test`, named "Test Scorepad". The scoreboard keeps the bout and the settings between app launches, and they survive an emulator restart. A check that starts from 0–0 and the default settings begins with:

```bash
scripts/emulator.sh fresh
```

It erases everything the app stored, launches the app as after a first install and reads the display. Done when it prints `Success` and `Status: ok` and exits 0.

After it, Simple mode is on, which hides every setting but the bout length and the point cap. Tap Simple mode, the first row of the settings, to switch it off and reach a setting it hides: `scripts/emulator.sh tap "Settings" && scripts/emulator.sh tap "Simple mode"`.

- `the display is not at 0-0`: something else is on the display, a system dialog for example. Step 5 reads it.
- `Failed`: the erase did not happen. Seen once, on 2026-11-25, with a build an earlier session had installed; after `scripts/emulator.sh install` the erase succeeded. The cause is unknown.

## 5. Read the display

As text, one line per element: its bounds in pixels, its text, and after the `|` its description for a screen reader.

```bash
scripts/emulator.sh display
```

Each score carries its fencer in the description (`[42,401][495,1631] 1|Red 1`), and the bout timer its reading (`3:00|Bout timer 3:00`). Done when the lines for Red, Blue and the bout timer are printed.

As a screenshot, read as an image. A relative path is taken from the repo root, its folder is made when it does not exist, and `build/` is ignored by git. The screenshot is saved at half the display's size, so a pixel in it is two in the bounds above; `full` as the last argument keeps the display's size, for a measurement in pixels:

```bash
scripts/emulator.sh shot build/display.png
```

A ticket that asks for the display to be unchanged gets two `full` screenshots in one boot: the first of `HEAD` (`git stash -u`, step 4, the screenshot, `git stash pop`), the second of the change after step 4 again. The two are compared below the status bar, from y = 150 down, because the clock above it changes:

```bash
scripts/emulator.sh compare build/before.png build/after.png
```

Done when it prints `identical`. `differs in [x1,y1][x2,y2]` gives the box that holds every differing pixel, in the form of the bounds above.

## 6. Tap

```bash
scripts/emulator.sh tap "Judge a bout"
```

The text is the whole text of an element, or its whole description, as step 5 prints it: `"Settings"` for the line `⚙|Settings`, `"Red 0"` for Red's half at 0. An element further down or up in what scrolls is scrolled to first. Done when it prints the element's line and step 5 shows what the tap changed.

- `more than one element is "My name"`: the refusal lists them, and nothing was tapped. The form `text|description` tells a label from its field: `"|My name"` is the field.
- `no element is "…"`: the refusal prints the display. It comes at once where nothing scrolls, and after up to half a minute in the full settings.

`tap` and `display` wait until the display is still, so calls joined with `&&` need no `sleep` between them. An `adb` command waits for nothing: a key press straight after a tap can arrive before the tap has opened anything.

Two elements with the same text and description, such as the `1` of the first pool and of the first fencer, are told apart by their place alone. The point comes from the bounds in step 5, and bounds change with rotation, so they are read again after step 7:

```bash
scripts/emulator.sh adb shell input tap <x> <y>
```

## 7. Rotate

```bash
scripts/emulator.sh adb shell wm user-rotation lock 1   # landscape
scripts/emulator.sh adb shell wm user-rotation lock 0   # portrait
```

The activity is recreated as on a real device. Done when `scripts/emulator.sh adb shell dumpsys window displays | grep -o 'mCurrentRotation=ROTATION_[0-9]*'` prints `ROTATION_90` for landscape and `ROTATION_0` for portrait.

## 8. Press a volume button

```bash
scripts/emulator.sh adb shell input keyevent KEYCODE_VOLUME_UP                   # a press
scripts/emulator.sh adb shell input keyevent --duration 1000 KEYCODE_VOLUME_UP   # a hold
```

`KEYCODE_VOLUME_DOWN` is the other button. `--longpress` is not a hold: it releases the button at once, and the app measures the hold itself. Done when step 5 shows what the button changed.

Whether a press changed the volume, and whether Android's volume slider shows:

```bash
scripts/emulator.sh adb shell cmd media_session volume --stream 3 --get
scripts/emulator.sh adb shell dumpsys window windows | grep -c VolumeDialog
```

With the slider hidden, the first press only shows it and the second changes the volume, so a check that the volume changes presses twice. The count is 0 with the slider hidden. `wm user-rotation lock 3` is the other landscape, `ROTATION_270`, with the top end of the device at the right of the display.

## 9. Read the most recent vibration

A vibration is recorded when it ends, and signals given close together play one after another. The read comes after the last signal has finished: one second after a single point. `Signal.kt` in the bout module holds the lengths of the longer signals and the pause between two signals.

```bash
scripts/emulator.sh adb shell dumpsys vibrator_manager | grep io.github.iirorantanen.hemascorepad.test | sort | tail -1
```

The dump groups vibrations by usage, and `sort` puts them back in time order. In the line:

- The first field is the time the vibration was requested. A time before the tap means the read came too early.
- The third field is the outcome. `finished` means the vibration played. `ignored_for_settings` means a device setting suppressed it and nothing played.
- `played:` lists the steps. A step with `amplitude=1.00` is a pulse and one with `amplitude=0.00` is a pause, each with its length in milliseconds.

A Red point is one pulse, recorded as `[Step=0ms(amplitude=0.00),Step=120ms(amplitude=1.00)]` at the lengths `Signal.kt` held when this was written. A Blue point is two pulses with a pause between them.

## 10. Read the launcher

The launcher is AOSP's, `com.android.launcher3`. It shows the app's label and its icon. Step 5 reads it like the display.

The app list, which shows the icon in colour:

```bash
scripts/emulator.sh adb shell input keyevent KEYCODE_HOME
scripts/emulator.sh adb shell input swipe 540 1900 540 600 200
```

Done when step 5 prints a line for `Test Scorepad|Test Scorepad`.

The themed icon, in one colour. The launcher themes icons on the home screen only, so the app gets a shortcut there first. The drag starts at the centre of the app's bounds in the app list:

```bash
scripts/emulator.sh adb shell input draganddrop <x> <y> 540 1300 3000
scripts/emulator.sh adb root
scripts/emulator.sh adb shell content update --uri content://com.android.launcher3.grid_control/icon_themed --bind boolean_value:b:true
scripts/emulator.sh adb shell input keyevent KEYCODE_HOME
```

Done when a screenshot of the home screen shows the icon in one colour on a plain square.

Restore the launcher afterwards. This removes the shortcut and switches themed icons off:

```bash
scripts/emulator.sh adb shell pm clear com.android.launcher3
```

Done when, after `KEYCODE_HOME`, step 5 prints no line for `Test Scorepad`.

## 11. Stop

```bash
scripts/emulator.sh stop
```

The command returns once adb lists the device no more, so a boot straight after starts a new one. Done when `scripts/emulator.sh adb devices` lists no `emulator-5554`.

## 12. A second device

A leading `2` addresses the second device, a phone like the first: Android 36, 1080 by 2400 at 420 dpi. Every verb of steps 3 to 11 takes it, and without the `2` each verb addresses the first device as before. `compare` and `ble` take no `2`.

```bash
scripts/emulator.sh 2 boot
scripts/emulator.sh 2 install
scripts/emulator.sh 2 display
scripts/emulator.sh 2 tap "<text>"
scripts/emulator.sh 2 stop
```

The second device is `emulator-5556`, the first `emulator-5554`. With both running, `scripts/emulator.sh adb devices` lists both, and `install` without the `2` still prints `Installed on 1 device.`. Stopping one leaves the other running. The second device has a virtual device of its own, `hema-scorepad-2`, as the emulator runs one virtual device once: its first boot creates it from the system image of step 1, with no download. Bounds read on one device hold on the other, as the displays are the same size.

### The two over Bluetooth LE

```bash
scripts/emulator.sh ble
```

With both devices booted, it switches Bluetooth on on both, installs the probe on both, starts the probe on the second device, which advertises, and then the probe on the first, which scans for it and connects. The probe is the module `probe`, tooling of its own: the app does not depend on it, and the app a referee installs holds none of it. It prints the first device's lines, then the second's:

```
scan: scanning
scan: found 7D:ED:82:15:76:E5
scan: connected to 7D:ED:82:15:76:E5
scan: connected

advertise: advertising
advertise: connected from 62:83:FD:C0:30:83
advertise: connected
```

Done when it exits 0, with `scan: connected` and `advertise: connected`. The addresses are random and change with each run. A probe that waits 60 seconds with no connection ends with `no connection in 60 seconds` and the command exits 1.

### A full scoreboard

Four judges need more devices than the runner holds, so the probe stands in for a scoreboard they filled. Once `ble` has installed it, this advertises on the second device for 60 seconds what the app's scoreboard 4444 with four judges advertises:

```bash
scripts/emulator.sh 2 adb shell am instrument -w -e role full io.github.iirorantanen.hemascorepad.probe/.Probe
```

Judge a bout on the first device then lists "Scoreboard 4444" with "Full: four judges". The fields are those `JudgeLink.kt` advertises; a change there changes `full` in `Probe.kt` too. `-e role named` advertises the same scoreboard by its local name, "4444541", in place of service data, as the desktop app on macOS and Linux is to (ADR 0042), and Judge a bout lists it the same way. The name is in the form `advertisedName` in the bout module writes, so a change to that form changes `named` in `Probe.kt` too. It sets the second device's Bluetooth name to that, and the name stays until the device is wiped.

### What the second device costs in GitHub Actions

Measured on the Work ticket runner on 2026-12-07, which has 4 CPUs and 16 GB of memory:

- The first boot of the second device takes about 36 seconds, its virtual device's creation included, and a boot after `2 stop` about 23 seconds. The first device's boot took 74 seconds in the same run, the download of step 1 included.
- With both devices running, the runner uses about 7.3 GB of its 16 GB, and 8.6 GB stays available. During `./gradlew check` with both running, at least 6.8 GB stayed available, and no swap was used. The two fit the runner with room to spare.

## 13. The Android 11 device

A leading `11` addresses a third device, a phone on Android 11 (API 30), for what the app does differently on Android 8 to 11: the Bluetooth permissions granted at install, and the location permission and Location that Judge a bout needs there. Every verb of steps 3 to 11 takes it, as the `2` does.

```bash
scripts/emulator.sh 11 boot
scripts/emulator.sh 11 install
scripts/emulator.sh 11 display
scripts/emulator.sh 11 stop
```

It is `emulator-5558`, with the virtual device `hema-scorepad-11` on the system image `system-images;android-30;default;x86_64`, the same display as the others. In GitHub Actions its first boot downloads that image and creates the virtual device, as the first device's does with its own. Elsewhere the image is a download like step 1's, after a yes:

```bash
SDK=$(sed -n 's/^sdk.dir=//p' local.properties); yes | $SDK/cmdline-tools/latest/bin/sdkmanager "system-images;android-30;default;x86_64"
```

Location switches off and on with:

```bash
scripts/emulator.sh 11 adb shell settings put secure location_mode 0
scripts/emulator.sh 11 adb shell settings put secure location_mode 3
```

Done when `scripts/emulator.sh 11 adb shell getprop ro.build.version.sdk` prints `30`.

## 14. The TV

A leading `tv` addresses an Android TV, on which the app opens on the list of Follow a bout (ADR 0056):

```bash
scripts/emulator.sh tv boot
scripts/emulator.sh tv install
scripts/emulator.sh tv display
scripts/emulator.sh tv shot build/tv.png
scripts/emulator.sh tv stop
```

It is `emulator-5560`, with the virtual device `hema-scorepad-tv` on the system image `system-images;android-34;android-tv;x86`, 1920 by 1080 at 320 dpi. In GitHub Actions its first boot downloads that image, as the Android 11 device's does. Elsewhere the image is a download like step 1's, after a yes, with that name in place of step 1's. `fresh` does not serve it: it looks for a bout at 0–0, which a TV never shows. `scripts/emulator.sh tv adb shell pm clear io.github.iirorantanen.hemascorepad.test` erases what the app stored.

The remote is its keys, never `tap`, which a TV has none of:

```bash
scripts/emulator.sh tv adb shell input keyevent KEYCODE_DPAD_UP      # and _DOWN, _LEFT, _RIGHT
scripts/emulator.sh tv adb shell input keyevent KEYCODE_DPAD_CENTER  # OK
scripts/emulator.sh tv adb shell input keyevent KEYCODE_BACK
```

`display` does not say which control has the highlight; a screenshot shows it. The TV finds and follows a scoreboard on the first device over Bluetooth LE: `scripts/emulator.sh tv adb shell cmd bluetooth_manager enable`, then switch Spectators on in the first device's settings. The app is in the TV launcher's Apps tab, by its banner. Whether the screen is kept on: `scripts/emulator.sh tv adb shell dumpsys window | grep mHoldScreenWindow` names the app's window, or `null`.

## What the emulator cannot show

The emulator has no motor, no hand and no hall. It shows which vibration was requested and where each element sits on the display, in pixels. How a signal feels, how the device sits in the hand, how the display reads from the floor and how a manufacturer's Android build behaves are checked on a real phone and tablet in issue #10.
