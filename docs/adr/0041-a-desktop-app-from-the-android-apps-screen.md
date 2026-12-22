# A desktop app from the Android app's screen

A referee on a computer had only the browser version, and a browser cannot accept a connection, so a scoreboard on a computer could host no judges and no spectators. On 2026-12-14 the maintainer asked for a desktop app for Windows, macOS and Linux, from the same source where possible ([#315](https://github.com/iirorantanen/hema-scorepad/issues/315)), and chose what it is, how it is released, and Deluxe and the privacy text "as recommended" ([the answer](https://github.com/iirorantanen/hema-scorepad/issues/315#issuecomment-7711391807) to [the questions](https://github.com/iirorantanen/hema-scorepad/issues/315#issuecomment-7711231750)). The brief named this record ADR 0039; that number had gone to the judge in Chrome by the time it was written.

**Compose Multiplatform on the desktop.** The desktop app is a third version of the scoreboard, built with Compose Multiplatform for the JVM. It draws the Android app's own screen: `Screen`, the view model behind it and the signal player moved out of the Android app into the module `screen`, a Kotlin Multiplatform module with an Android target and a JVM target, which both apps depend on. On Android the Compose Multiplatform libraries pass on to the Jetpack Compose ones, so the Android app draws with the same code as before. A feature a referee can see therefore still lands in two UIs, this shared screen and the browser version's (ADR 0002), not three.

**What a version does its own way** sits behind interfaces of the `screen` module that each app fills in:

- `Platform`: what the device has (vibration, volume buttons, a camera), the texts the build writes, the release line, the date format, sharing, the save dialog of Export report, and asking for what the link to judges needs. The Android app's is `AndroidPlatform`, which holds the Bluetooth permissions, the share sheet and Film a bout; the desktop app's is `DesktopPlatform`.
- `Link`: the link to judges and spectators. The Android app's `JudgeLink` is one, over Bluetooth LE. The desktop app has none, and the screen then shows none of My name, Judges, Spectators, Judge a bout, Follow a bout and Film a bout.
- `DeviceEffects`: the vibration and the tone of a signal. The desktop app's plays the tone and has no vibration.
- `BoutStore`, the bout module's: the desktop app's keeps each text as a file.

**The desktop app** (module `desktop`) is the window and what a computer has in place of a phone's: the Clicker's keys from the window, a minimised window, a locked computer and a sleep as leaving the foreground, and each system's own way of keeping the display awake. It holds no scoring or timing rule.

**Released as unsigned installers.** The Gradle build makes an `.msi`, a `.dmg` and a `.deb`, each on its own system, named HEMA Scorepad (ADR 0004) and numbered with the Android app's `versionName`, the one literal a release raises (ADR 0005). The Release workflow builds the three on GitHub's runners and adds them to the GitHub Release. The identity is `io.github.iirorantanen.hemascorepad`, the Android app's application ID (ADR 0003, ADR 0046): the macOS bundle identifier, the name of the Debian package, and the name of the folder the app saves in. On Windows, where an installer has no such name, a fixed upgrade code plays its part. The app does not update itself.

## Considered Options

- **A shell around the browser version** (Tauri or Electron): reuses the HTML UI, but hosting judges needs the same three native Bluetooth adapters, in a language the repository has none of, and the one candidate library was unverified.
- **No desktop app, and the link reversed**, so the judges' phones advertise and the referee's Chrome page connects to each: works only in Chrome, on Linux only behind a flag, and goes against the ticket.
- **One Compose UI for the browser too**: ADR 0002 refused Compose on Wasm for the load size in a hall with poor signal, its Beta status and its screen-reader support. Those are reasons of the web. A desktop app is installed once, and Compose for the desktop is stable, so they do not apply here, and the browser version keeps its HTML UI.

## Consequences

- The Android app's release build now holds Compose Multiplatform's Android libraries, which hold no code of their own, and its Licences name Compose Multiplatform. They ask for AndroidX Lifecycle 2.11.0 and Graphics Shapes 1.1.0, where the app had 2.10.0 and 1.0.1.
- The desktop app ships first with no Bluetooth. Hosting judges and spectators is #318 (Windows), #319 (Linux) and #320 (macOS), each of which fills in `Link` for its system. Judge a bout and Follow a bout stay out of the desktop app: a computer joins through Chrome (ADR 0039, ADR 0040).
- Deluxe reaches the desktop app with the Android app, through the shared screen. Neither has a place to enter a Deluxe code yet (#144).
- The desktop app's Licences trust a reading of its libraries' licences on 2026-12-15, where the Android app's build reads each library's POM, and name Skia alone of what its drawing library's native code holds (`desktop/build.gradle.kts`).
- The installers are unsigned: Windows SmartScreen and macOS Gatekeeper each ask the referee once. The `.dmg` is for Apple silicon only, as the runner that builds it is. The three installers and the window carry Fiore: `scripts/brand/derive.py` writes `desktop/icon.ico` for the `.msi` and `desktop/icon.icns` for the `.dmg`, and the `.deb` and the window take the browser version's `icon-512.png`.
- A locked computer is noticed on Windows, on Linux through the screen saver's `ActiveChanged` signal on the session bus, read with `dbus-monitor`, and on macOS only as a switch to another user: Java is not told of the macOS lock screen. Where a lock is not noticed, the bout timer runs on while the computer is locked.
- The press, hold and repeat rules of the Clicker's keys are written a third time, in the desktop app's `ClickerKeys`, beside the Android activity's and the browser version's.
- Checked on Linux only, from the build and from the `.deb`'s app image. The `.msi`, the `.dmg`, the display kept awake on Windows and macOS, and the installers job of the Release workflow are first run by the next release.
