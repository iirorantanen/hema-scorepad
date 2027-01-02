![HEMA Scorepad: the head of Fiore the Boar, the mascot, between a Red score and a Blue score drawn as on the display](docs/brand/readme-header.svg)

# HEMA Scorepad

HEMA Scorepad is a scoreboard for one bout of Historical European Martial Arts (HEMA) sparring, operated by a referee on the sideline. It comes as an Android app, as a browser version, which opens at a web address on an iPhone or an Android phone, and as a desktop app for Windows, macOS and Linux. It can also run a small tournament with no internet connection: one pool of three to eight fencers, or two to four pools on one phone or a pool on each of several, then an elimination to the final.

<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="270" alt="The display during a bout: Red 5 and Blue 3 on their halves, the bout timer at 2:47 and the control bar below">

## What it does

- The display is split into a Red half and a Blue half, each showing that fencer's score, and their name when the referee enters one, or the word Red or Blue when they have none.
- Simple mode, on for a new scoreboard, shows only the bout length and the point cap in the settings and scores every bout under Points only. Switched off, the settings reach everything the rest of this list names.
- Two rulesets are built in: Points only, where the referee awards each point, and Nordic 3–2, where the referee enters each fencer's hit and the scoreboard works out the points.
- Custom rulesets: the referee can create, edit and delete rulesets of their own, with their own hit values, hit points that each hit takes away in place of points, a lower hit that loses the difference, what a double gives, after how many doubles or exchanges the bout ends, what each warning costs, after how many warnings a fencer loses the bout or is disqualified, in a bout or across a pool's bouts, whether scores go below 0 and the score below 0 at which a fencer loses, bout length and point cap, and share one with another device as text.
- A signal follows each point, or each exchange that gives points: one vibration for Red, two for Blue, so the referee keeps watching the fencers.
- A bout timer counts down from the bout length, with a signal for the last exchange, or with "Count up" switched on in the settings counts up from 0:00, runs on past the bout length and pauses when the last exchange is entered. Its reading can be corrected while it is paused, and "Pause the bout timer", switched on in the settings, pauses it at each point, hit, deduction, double and warning.
- A point cap, or a custom ruleset's double limit, exchange limit, warning limit or losing score, ends the bout with a signal and stops the bout timer, which cannot be started again while a score is at the point cap or the losing score or the doubles, exchanges or a fencer's warnings are at their limit.
- The sound, switched on in the settings, lets the fencers hear the last exchange and the end of the bout.
- Doubles, switched on in the settings, are recorded with one tap and counted on the display.
- Warnings, switched on in the settings, are recorded for a fencer with one tap and counted on that fencer's half.
- Judges: under a ruleset with hits, Nordic 3–2 or one of the referee's own, up to four judges follow the bout with the fencers' names on their own phones, or in Chrome on a computer, connected over Bluetooth, and enter the hits they saw; each fencer's hit is the one most of the referee and the judges call, and the referee's otherwise.
- Spectators: under every ruleset, anyone nearby can follow the bout, with the fencers' names, the scores, the bout timer and, in a pool or tournament, which bout is on deck, on their own Android phone or tablet, on a TV running Google TV or Android TV, or in Chrome on a computer, connected over Bluetooth, with no controls; a tablet or a TV so serves as a second display. On a TV the app opens on the list of nearby scoreboards: pick one with the remote. Between a tournament's bouts they see the tournament view.
- Spectator window: the Android app can show the bout, with no controls, on a TV or a projector connected to the phone or tablet, by switching on Spectator window in the settings. The browser version on a computer can show it in a second window for a second screen, by the same switch. Between a tournament's bouts it shows the tournament view.
- Video: a second Android phone, on a tripod, or Chrome on a computer or an Android phone, joins the bout as a spectator's phone does and films it, with the fencers' names, the scores and the bout timer drawn into the video.
- Undo takes back the most recent entry, and the point log lists every point, deduction, exchange, double and warning that stands, and can be shared as text.
- A timer, started from the point log while the bout timer is not running, counts up from 0:00 apart from the bout, for an injury, a gear malfunction or whatever the referee times, until the referee stops it.
- Results keeps the final score of each bout, with the fencers' names, to look up after the session. One result or all of them can be deleted, or shared as text.
- A pool of three to eight fencers: the scoreboard sets the bout order, opens each bout with the two names, and totals the recorded scores in the pool table, ordered by wins or by a custom table order, which can be shared with another device as text. A tournament runs up to four pools, up to 32 fencers, ranks every fencer across them, and ends in an elimination of the top 4, 8 or 16 with a final and, unless it is switched off, a bronze match, or a double elimination, in which a fencer goes out only at their second lost bout. An elimination bout that runs out of time on equal scores can go on in an extra time of one minute, which the first entry that parts the scores ends. A pool of a tournament can be handed to another scoreboard as text, run there and handed back with its scores. Up to four Android phones, or computers with the browser version in Chrome, can instead join the tournament over Bluetooth, each as Referee or Table, and are given a pool with one tap, whose scores come back by themselves. The tournament view shows the whole tournament in one picture: the pool tables, then the elimination's rounds and the placings. Export report saves, as a text file, a single pool's pool table or the tournament's placings and ranking so far, and the bouts with their recorded scores.
- The bout, the results and the pool or tournament are saved on the device only, and the bout survives an interruption such as a phone call.
- The desktop app runs the same scoreboard in a window on a computer, which F11 makes full screen, scored with the mouse or, with the Clicker, from the keyboard. It can show the bout, with no controls, on a second screen. It has no vibration. On Linux it hosts judges, spectators and the scoreboards that join a tournament, whose phones need a release newer than v1.9; on Windows and macOS it has none. The [behaviour reference](docs/behaviour.md#desktop-app) lists where it differs.
- The Manual, under About in the settings, tells the referee how to use the scoreboard task by task, also with no network connection.

The [manual](https://iirorantanen.github.io/hema-scorepad/manual.html) is also on the site. The [behaviour reference](docs/behaviour.md) states exactly what the scoreboard does.

## Refereeing a bout

1. Tap ⚙ to open the settings and choose the bout length and the point cap. A new scoreboard opens them in Simple mode, under Points only: switch Simple mode off to enter the fencers' names if you like, choose the ruleset, and reach every setting the steps below name.
2. Tap Swap if the Red half is not on the Red fencer's side.
3. Tap the bout timer to start it, and tap it again to pause or resume it. With "Pause the bout timer" switched on in the settings, each point, hit, deduction, double and warning pauses it. While it is paused, −5 and +5 beside it correct its reading by 5 seconds.
4. Under Points only, tap a fencer's half to award a point: one vibration for Red, two for Blue.
5. Under Nordic 3–2, tap the 3 or 2 zone of each fencer who landed a hit in the exchange, then tap Confirm. The fencer with the higher hit gets the difference: 3 against 2 gives one point.
6. With Doubles switched on in the settings, tap Double at the top of the display to record a double: two medium vibrations, and the points the ruleset gives a double, none under the built-in rulesets.
7. To deduct a point, touch and hold that fencer's half: three vibrations. At 0 a hold does nothing, unless the custom ruleset's scores go below 0: then the score shows "−1", and the deduction that takes it to the ruleset's losing score, "A fencer loses at", ends the bout. Where a hold is not possible, Log has "Deduct from Red" and "Deduct from Blue" under its entries. With Warnings switched on in the settings, tap Warning at the top outer corner of a fencer's half to record a warning for that fencer: no vibration, and no points, unless the custom ruleset's warnings cost points: then it also takes the points the ruleset sets for that warning, with the three vibrations of a deduction. Under a custom ruleset with a warning limit, the warning that reaches it ends the bout, lost by that fencer; in a pool, if the ruleset disqualifies at the limit, recording the score asks whether to withdraw the fencer. A warning limit across bouts counts a fencer's warnings over their pool's recorded bouts and the bout on the scoreboard, shown under their name in the pool table, and always disqualifies; in a tournament the count carries on through the elimination.
8. Tap Undo to take back the most recent entry, and Log to see the point log.
9. When ten seconds remain, or the time the custom ruleset sets, or with "Count up" that long before the bout length, one long vibration signals the last exchange. When a fencer reaches the point cap, the bout timer stops, and a tap no longer starts it, and three medium vibrations signal the end of the bout. With Sound switched on in the settings, the fencers hear both as tones in the same rhythm.
10. Tap New bout and confirm it to start the next bout with the same settings and side arrangement, and no names. The finished bout's result is kept: open Results in the settings to look it up.
11. To run a pool, open Pool in the settings, choose Referee or Table under "Your role", enter three to eight names, or tap Paste names to paste them as a list, one name per line, with a rating after each name if you have them, as in "Anna 1480", to put the highest rating first, and tap Start pool. Tap a bout of the bout order to open it on the scoreboard, and when it ends, tap Next bout below the bout timer to record its score and open the next bout. The line "On deck:" below the bout timer names that next bout from the moment a bout is opened, so the next pair can get ready. For the last bout, tap Record score in its place. The pool table totals the recorded scores. To take back a score recorded on the wrong bout, touch and hold the bout. A misspelt name can be corrected with Edit names. If a fencer drops out, Withdraw a fencer takes them out of the pool. At any time before End pool, Export report saves the pool table and the bouts with their recorded scores as a text file. End pool clears it. To run a tournament of up to four pools, choose 2, 3 or 4 under Pools before entering the names, choose your role, which can then also be Tournament manager, and tap Start tournament: the scoreboard deals the fencers into Pool A, Pool B and so on in snake order, which spreads the levels evenly when the strongest are entered first, each pool runs as above, except that Next bout on a pool's last bout records it and opens the next pool's first bout, and Ranking ranks every fencer across the pools. To have another referee run a pool on their own phone, show the pool and tap Hand over, and send the text to them: on their scoreboard, Add shared pool in Pool takes the pasted text and their role and runs the pool there, and Take back runs it here again. Hand back on the other scoreboard, then Add shared pool on the first, brings the pool's scores into the ranking. To hand pools over with no text to send, switch on "Scoreboards can join" in Pool: on the other phone, Join a tournament in Pool, a role and this scoreboard's number ask to join, Accept takes them in, and Hand over then offers that scoreboard. The scores then come back by themselves, into the pool table and the ranking. Once every pool bout is recorded, choose under Elimination how many go on, under Format Single or Double, for Single whether there is a bronze match, and a bout length and a point cap for the elimination where they are to differ from the pools', and tap Start elimination: the top of the ranking fence in rounds, and Next bout records each bout and opens the next, which "On deck:" names with its round, up to the final and a bronze match, and the placings show under the final. With Bronze match switched off the semifinals lead straight to the final, and their losers are both third. When an elimination bout's time runs out on equal scores, Start extra time under the bout in Elimination gives it one more minute, and the first entry that parts the scores ends it. In a double elimination a fencer who loses once fences on in the second chance, and the final, between the last unbeaten fencer and the winner of the second chance, takes a second bout when the fencer from the second chance wins it. Tournament view shows the whole tournament in one picture at any time, and with Spectator window switched on in the settings, the second screen shows it between bouts, as spectators' devices do. At any time before End tournament, Export report saves the placings, once they show, the ranking, and the bouts of the pools and the elimination with their recorded scores as a text file. End tournament clears it.

## Install

The Android app is installed from an APK. A phone that cannot install it, an iPhone for example, opens the [browser version](#browser-version).

1. On an Android phone running Android 8.0 or newer, open the [latest release](https://github.com/iirorantanen/hema-scorepad/releases/latest).
2. Download `hema-scorepad-<version>.apk` and open it.
3. Allow the browser to install apps when Android asks.

To get each new release without that download, install the update app [Obtainium](https://github.com/ImranR98/Obtainium) and add `https://github.com/iirorantanen/hema-scorepad` to it. Obtainium follows the releases at that address and offers each new one. Android asks once to allow Obtainium to install apps.

On a TV or a box running Google TV or Android TV with Android 8.0 or newer, the same APK is installed by hand from a computer with [`adb`](https://developer.android.com/tools/adb):

1. On the TV, open the settings, find the Android TV OS build under System, About, and press OK on it seven times. Then switch on USB debugging, and wireless debugging where the TV has it, under System, Developer options.
2. On the computer, on the same network, connect to the TV's address, which its network settings show: `adb connect <address>`, or where the TV has wireless debugging, `adb pair <address>:<port>` with the code it shows and then `adb connect <address>:<port>`. Allow the computer when the TV asks.
3. Install the APK downloaded from the latest release: `adb install hema-scorepad-<version>.apk`. The TV then lists "HEMA Scorepad" among its apps. Install the next release the same way, over the one installed.

A TV only follows a bout, as a spectator. It needs a release newer than v1.9.

Android lists the app as "Scorepad". The full name does not fit under a launcher icon. The icon is the head of Fiore the Boar, the mascot, on black.

The desktop app is installed on a computer from the same [latest release](https://github.com/iirorantanen/hema-scorepad/releases/latest). Its installers are unsigned, so Windows and macOS each ask once before they let it run:

- **Windows**: download `hema-scorepad-<version>.msi` and open it. When Microsoft Defender SmartScreen says "Windows protected your PC", choose "More info" and then "Run anyway".
- **macOS**, on a Mac with Apple silicon: download `hema-scorepad-<version>.dmg`, open it and drag HEMA Scorepad to Applications. The first launch is refused. Open System Settings, then Privacy & Security, and choose "Open Anyway" beside the line about HEMA Scorepad, once.
- **Linux**, Debian or Ubuntu on a 64-bit Intel or AMD computer: download `hema-scorepad-<version>.deb` and install it with `sudo apt install ./hema-scorepad-<version>.deb`.
- **Any Linux** on a 64-bit Intel or AMD computer, Fedora, Arch or openSUSE for example: download `hema-scorepad-<version>.AppImage`, make it executable with `chmod +x hema-scorepad-<version>.AppImage` and run it. It installs nothing, so the one file can be carried on a USB stick and run from there. On a Linux computer of another kind, [build the desktop app](#build-the-desktop-app) from the source of the release.

The desktop app does not update itself. Install the next release the same way, over the one installed, or download the next release's AppImage in place of the old file: the bout, the settings, the results and the pool stay.

A release newer than v1.9 carries a new identity ([ADR 0046](docs/adr/0046-the-identifiers-carry-the-name-hema-scorepad.md)) and installs as a new app, which does not see the bout, the settings, the results or the pool that v1.9 or older saved. On Android it installs next to the older app, which stays until it is uninstalled. With Obtainium, add the repository to it again for the new app, and again for the test builds where it follows them. On a computer it starts with an empty folder, and the older folder stays where it is. Its `.deb` has a package name of its own, so remove the package of v1.9 or older before installing it.

On Linux the desktop app hosts judges, spectators and the scoreboards that join a tournament over Bluetooth. That needs BlueZ, the Bluetooth service most Linux desktops come with, and a Bluetooth LE adapter, and nothing to set: the app asks for no permission. Where either is missing, switching Judges, Spectators or "Scoreboards can join" on leaves it off with "This computer cannot host judges", "… spectators" or "… scoreboards", and with Bluetooth off, with "Bluetooth is off"; the app never switches Bluetooth on. The judges' and spectators' phones need a release newer than v1.9: a phone of v1.9 or earlier does not list a Linux scoreboard.

## Build the desktop app

A Linux computer that neither the `.deb` nor the AppImage serves runs the desktop app built from the source of a release. The build makes a folder that holds the app and its own Java runtime, for computers of the kind that built it. The steps are written for Linux; on Windows or macOS the command of step 3 builds the app too.

1. Install git, a full JDK 17 or newer with `jpackage`, its jmods and window support, not a headless JDK alone, and the two programs the app calls (step 5). The build needs no Android SDK and no Android Studio, and Gradle's wrapper downloads Gradle itself.

   - **Fedora**: `sudo dnf install git java-25-openjdk-jmods xdg-utils dbus-tools`
   - **Arch**: `sudo pacman -S git jdk21-openjdk xdg-utils dbus`
   - **openSUSE**: `sudo zypper install git java-21-openjdk-jmods xdg-utils dbus-1-tools`

   Where the build stops with "SDK location not found", write the line `sdk.dir=` followed by the path of an empty folder to the file `local.properties` in the source folder, and build again. The build reads nothing from that folder.

   Where an older Java is the system's default, point `JAVA_HOME` at the folder of this JDK, under `/usr/lib/jvm` or `/usr/lib64/jvm`.

2. Get the source of the latest release. The default branch, `main`, holds it:

   ```bash
   git clone https://github.com/iirorantanen/hema-scorepad.git
   cd hema-scorepad
   ```

   For an earlier release, check out its tag, for example `git checkout v1.9`. 1.9 is the first release with the desktop app. Do not build the branch `development`: it holds work not yet released.

3. Build the app:

   ```bash
   ./gradlew :desktop:createDistributable
   ```

   It writes the folder `desktop/build/compose/binaries/main/app/HEMA Scorepad`, which can be moved anywhere.

4. Start the app from that folder. Its settings show "Release" and the release number:

   ```bash
   "desktop/build/compose/binaries/main/app/HEMA Scorepad/bin/HEMA Scorepad"
   ```

5. The app calls two programs when it runs: `xdg-screensaver`, from `xdg-utils`, to keep the display awake during a bout, and `dbus-monitor`, from the D-Bus tools that step 1 names, to notice that the computer is locked. Without the first the display may sleep during a bout, and without the second locking the computer does not pause the bout timer.

6. To update, build the next release the same way and replace the folder with the new one. The bout, the settings, the results and the pool stay, as the app saves them in `$XDG_DATA_HOME/io.github.iirorantanen.hemascorepad`, or in `~/.local/share/io.github.iirorantanen.hemascorepad` where `XDG_DATA_HOME` is unset. A build of v1.9 or older saved in a folder of another name, which a later release does not read ([ADR 0046](docs/adr/0046-the-identifiers-carry-the-name-hema-scorepad.md)).

## Browser version

The browser version is the scoreboard at a web address:

<https://iirorantanen.github.io/hema-scorepad/>

It needs no install and no account, and collects no data: see the [privacy text](https://iirorantanen.github.io/hema-scorepad/privacy.html). It is made for current Safari on an iPhone and current Chrome on an Android phone.
Open the address once with a network connection. The browser then keeps the files of the scoreboard, and the scoreboard opens with no network connection, in a sports hall for example.

Add the scoreboard to the home screen. Opened from there it fills the screen, with no address bar.

On an iPhone, in Safari:

1. Open the address.
2. Tap the Share button. Where Safari shows none, tap the page menu button and then "Share".
3. Tap "Add to Home Screen". It is further down the list of actions.
4. Switch on "Open as Web App", where iOS shows that switch, and tap "Add".

On an Android phone, in Chrome:

1. Open the address.
2. Tap More (⋮) at the right of the address bar.
3. Tap "Install and create shortcut", then "Install". Earlier versions of Chrome name the menu item "Add to Home screen".

Open the scoreboard once from the home screen while the phone still has a network connection. A phone can keep the files for the home screen apart from those of the browser.

An iPhone gives no vibration, so a signal shows there only with the flash switched on, and the last exchange and the end of the bout are heard there with the sound switched on. It hosts no judges or spectators: those are only in the Android app. In Chrome, on a computer or an Android phone, it can judge a scoreboard of the Android app, follow one as a spectator, or film it: Judge a bout follows the referee's bout and sends the judge's call, as a judge's phone does, Follow a bout shows the spectator's display, and Film a bout films the bout with the score and saves the video as a download. There it can also join a tournament that the Android app or the desktop app on Linux runs, with Join a tournament in Pool: it is given a pool and sends the scores back by itself. On Linux, Chrome needs `chrome://flags/#enable-experimental-web-platform-features` switched on for these. Safari, Firefox and an iPhone have none of them. The behaviour reference lists [the other differences](docs/behaviour.md#browser-version).

## Development

Enable the pre-commit hook once per clone. It runs `./gradlew check` (the bout tests, on the JVM and in JavaScript, the browser test, which taps a half of the built browser version in WebKit, Safari's engine, the measure of which bout rules those tests run, the Kotlin format check, Android lint, the comparison of the artwork with its master, the test of the release script, the test of the emulator script's `tap`, the check that no two ADRs carry the same number, the tests of the desktop app's file store, Clicker keys, full-screen key and check for an open scoreboard, the comparison of the words the Android app, the browser version and the bout module each write, the build of the Play edition's bundle and the test that each build of the Android app knows its edition, and the licence check: every library in the release build of the Android app declares the Apache License, Version 2.0 and holds no NOTICE file, every library of the desktop app comes from a project its Licences name, and every npm package in the lock is a tool of the build) and refuses the commit when that fails. The hook runs on the development machine only. GitHub runs the same check on every push to `development`, on every pull request and before a release build.

```bash
git config core.hooksPath .githooks
```

On a Linux development machine the WebKit that Gradle downloads for the browser test needs system libraries, and the check fails with "Host system is missing dependencies" until this command has installed them, with Node.js on the path and through `apt-get` with `sudo`:

```bash
./gradlew kotlinNpmInstall && node build/js/node_modules/playwright/cli.js install-deps webkit
```

Format the Kotlin code. The check names the file and line of anything not in this format, import order included:

```bash
./gradlew ktlintFormat
```

Run the bout tests on the JVM and in JavaScript. Gradle downloads the Node.js that runs the JavaScript tests:

```bash
./gradlew :bout:allTests
```

Measure which bout rules the tests run. The check fails when a line or a branch of the bout module is run by no bout test, and names the file and line. The measure comes from the JVM run of the bout tests, and the app module is not measured:

```bash
./gradlew :bout:boutCoverage
```

A line named as run in part has code no test reaches, most often one side of a branch. The HTML report shows which:

```bash
./gradlew :bout:koverHtmlReport
```

Compare the words the Android app, the browser version and the bout module each write. A text of two or more words that the browser version shares with the Android app or the desktop app comes from the bout module ([ADR 0026](docs/adr/0026-words-both-versions-share-come-from-the-bout-module.md)), and the check fails, naming the text and each file and line, when more than one of the three writes it.

```bash
python3 scripts/ui-words.py
```

Run the desktop app from the build. It needs a Java with window support: on Ubuntu the package `openjdk-21-jdk`, not `openjdk-21-jdk-headless` alone. Its settings show "Test build". It saves in the same folder as an installed desktop app, so while that app is open the run opens no window and brings the open one forward instead:

```bash
./gradlew :desktop:run
```

Make the desktop app's installer for the system the build runs on: `packageDeb` on Linux, `packageMsi` on Windows, `packageDmg` on macOS. The installer is written under `desktop/build/compose/binaries/main/`, unsigned, and numbered with `versionName`:

```bash
./gradlew :desktop:packageDeb
```

Make the AppImage, on 64-bit Intel or AMD Linux. It is written as `desktop/build/compose/binaries/main/AppImage/hema-scorepad-<versionName>.AppImage`. The first build downloads `appimagetool` and AppImage's runtime, each at a pinned release, and stops where a download's SHA-256 is not the one `desktop/build.gradle.kts` names:

```bash
./gradlew :desktop:packageAppImage
```

Build the app and install it on a connected device or emulator:

```bash
./gradlew :app:installDebug
```

This installs a test build: "Test Scorepad", with the application ID `io.github.iirorantanen.hemascorepad.test`. It installs next to the released app as an app of its own, so it does not see the bout or the settings the released app saved. Its settings show "Test build" where a release shows its number.

Every push to `development` makes a test build once the check has passed, and a second job of the [Check workflow](.github/workflows/check.yml) publishes it on GitHub Releases as the only file of the pre-release tagged `test-build`, titled "Test build <short commit>", in place of the one before. <https://github.com/iirorantanen/hema-scorepad/releases/download/test-build/hema-scorepad-test.apk> therefore downloads the newest published test build, and needs no login. The pre-release is never marked as the latest release, so the link under Install still opens the newest release. A push whose check fails publishes nothing and leaves the earlier test build there. Only that second job holds a token that writes to the repository, and it builds nothing: it takes the APK the check built.

Obtainium follows the test builds when the repository's address is added to it a second time, with "Include prereleases" and "Use release title as version string" switched on and "Filter release titles by regex" set to `^Test build`, and its other switches left as they are. Obtainium has no filter by tag, and the tag of the pre-release never changes, so the title is what tells it one test build from the next.

Each test build is also downloaded from its run of the Check workflow, under Artifacts, as `hema-scorepad-test-<short commit>.apk`, for 14 days; that download needs a GitHub login. A test build's settings show "Test build" and the first seven characters of the commit. Test builds from GitHub and from a development machine are signed with the same debug key, `app/debug.keystore`, so one installs over the other. A pull request makes no test build.

The Android app has two editions, each an app of its own with its own bout and settings, so a device holds both. The main edition, `io.github.iirorantanen.hemascorepad`, is the one above and under Install, from F-Droid and GitHub Releases. The Play edition, `io.github.iirorantanen.hemascorepad.play`, is for Google Play, where it is not yet: it is the same app with the same label, icon and version, but it will have no Deluxe ([ADR 0008](docs/adr/0008-play-edition-is-a-separate-app.md)) and has no TV entry: on a TV the main edition alone opens on the list of Follow a bout ([ADR 0056](docs/adr/0056-a-tv-follows-the-bout.md)). The code reads the edition from `BuildConfig.PLAY_EDITION`. Both editions are build types in [`app/build.gradle.kts`](app/build.gradle.kts), so the main edition's tasks and files are the ones above. The Play edition's test build, "Test Scorepad Play", with the application ID `io.github.iirorantanen.hemascorepad.play.test`, installs next to both editions and the main edition's test build, signed with the same debug key:

```bash
./gradlew :app:installPlayDebug
```

Build the Play edition's bundle, signed with the upload key, which Google Play takes in place of the release key. It is written to `app/build/outputs/bundle/play/app-play.aab`, and stays unsigned without the four upload key values, which can also be set as the environment variables `ORG_GRADLE_PROJECT_playUploadStoreFile` and so on. The release key's values never sign the bundle, and the upload key's never sign the main edition's APK:

```bash
./gradlew :app:bundlePlay -PplayUploadStoreFile=/path/to/play-upload.jks -PplayUploadStorePassword=… -PplayUploadKeyAlias=hema-scorepad-play-upload-key -PplayUploadKeyPassword=…
```

The repository owner creates the upload key once with [`scripts/setup-play-upload-key.sh`](scripts/setup-play-upload-key.sh). It checks `gh` before it generates anything, refuses to overwrite an existing `play-upload.jks`, which git ignores, asks for the password without echoing it, and stores the keystore, its password and its alias as the repository secrets `PLAY_UPLOAD_KEYSTORE_BASE64`, `PLAY_UPLOAD_KEYSTORE_PASSWORD`, `PLAY_UPLOAD_KEY_ALIAS` and `PLAY_UPLOAD_KEY_PASSWORD`. Keep a copy of the keystore and its password: a lost upload key is replaced through Google Play.

Once a week Dependabot opens pull requests against `development` that update the Gradle libraries and the GitHub Actions, as [`.github/dependabot.yml`](.github/dependabot.yml) sets. The maintainer merges them by hand. GitHub reads that file from the default branch, `main`, so the target applies from the next release; until then a Dependabot pull request against `main` is retargeted to `development` by hand. GitHub documents that Dependabot opens a security update against the default branch whatever the file sets, so such a pull request is retargeted by hand too.

Serve the browser version of the scoreboard on the development machine. The command prints the address, `http://localhost:8080/` while that port is free, and a second address that a phone on the same network can open. It keeps running and builds the page again after a change to the code:

```bash
./gradlew :browser:jsBrowserDevelopmentRun --continuous
```

Check that the browser version works with no network connection. The page from the command above has no service worker, the script that keeps the files of the site in the browser: the build adds it to the site only. Build the site and serve it from the development machine. The port is not the one above, because a service worker keeps answering at its address after the server has stopped:

```bash
./gradlew :browser:jsBrowserDistribution
python3 -m http.server 8081 --bind 127.0.0.1 --directory browser/build/dist/js/productionExecutable
```

Open `http://localhost:8081/` in a browser on the development machine, stop the server and open the address again: the scoreboard opens and awards points. A browser runs a service worker only at `localhost` or over HTTPS, so this check does not work from a phone on the same network.

To check a new release, start the server again, change a file of the browser version and build the site again. Switch to another tab and back: a page on a bout that has not begun reloads onto the new release, with any open pool or tournament as it was. A page with an entry in the point log, or a bout timer that has run or been corrected, keeps its release until a new bout is confirmed, or undo or a correction back to the bout length takes the bout back to not begun.

The version code and the version name of a release are written in `defaultConfig` in [`app/build.gradle.kts`](app/build.gradle.kts), as `versionCode` and `versionName`: plain literals, one per line, because F-Droid reads them from the file without running Gradle ([ADR 0005](docs/adr/0005-fdroid-publishes-the-release-signed-apk.md)). `main`, the default branch, is the latest release, and on it they are those of that release. A release is made from `development` with [`scripts/release.sh`](scripts/release.sh), run from a clone or by the Make release workflow below, never by editing them by hand, and only after the maintainer has used the test build of that commit. `development` may be broken between releases, and a fault there is fixed forward with a further commit. A fault found in a release is fixed on `development` too, and its fix waits until `development` is fit to release. For version name 1.7, with `development` checked out:

```bash
scripts/release.sh 1.7
```

The script stops, changing nothing, unless `development` is checked out with no changes and matches `origin/development`, the tag does not exist, and `main` on the remote is an ancestor of `development`. Before it changes anything, it lists the files changed since the latest version tag reachable from `development` that are under `.github/`, `scripts/` or `gradle/`, or are named `*.gradle.kts`: the files that run beside the signing key or on the maintainer's machine. With at least one such file it prints them and waits for a typed `yes`; any other answer stops it with nothing changed. With none it asks nothing. The list is worked out before the version commit, so the script's own change to the version literals is not in it. Then it raises the version code by one, sets the version name and commits the two on `development`, which runs the pre-commit hook where it is enabled. It tags the commit with `v` and the version name, and pushes `development`, `main` and the tag in one atomic push, `main` moved forward to the same commit, so either all three reach GitHub or none does. It needs no local `main` branch. When GitHub refuses the push, the script takes back its commit and its tag. The commits that reach `main` close the tickets they name with `Closes #<number>`.

[`scripts/release-test.sh`](scripts/release-test.sh), which `./gradlew check` runs, tests the release script end to end against a throwaway remote: a release with and without a listed file, a `no` to the question, the three ways to start it wrongly, a push GitHub refuses, a clone that holds an older `test-build` tag than the remote, and the plan the Make release workflow asks for: the next number, a given one, one that is no release number and one whose tag exists.

The same release is made with no clone by [`.github/workflows/make-release.yml`](.github/workflows/make-release.yml), which runs the release script on the head of `development`. The script it runs is the one on `main`, as the workflow file is, so a change to either takes effect at the next release, and nothing from `development` runs beside the token. The repository owner starts it under Actions, "Make release", "Run workflow", or with `gh`. A run that any other account starts stops with nothing changed.

```bash
gh workflow run make-release.yml
```

With "Release number" left empty, the release number is the highest `v*` tag by version order with its last part raised by one: v1.7 gives 1.8, and v1.9 gives 1.10. A number that is given replaces it, and is checked as the script checks its argument:

```bash
gh workflow run make-release.yml -f number=2.0
```

The run stops where the script stops, with nothing changed, and its summary names the release and its commit. With at least one listed file the summary shows the list, and before the run changes anything it waits for the owner's approval of the environment `release-approval`, which GitHub asks for on the page of the run. A rejection ends the run with nothing changed. With no listed file the run does not wait. It then makes the version commit in the owner's name, tags it and pushes as the script does from a clone, and the tag starts the Release workflow below. When `development` has moved since the run started, the script stops or GitHub refuses the push, and nothing changes.

`scripts/release.sh --plan` prints what the run works out first, and changes nothing: the version name, then the listed files, one per line. With no version name it takes the next one. Without `--plan` the script always needs the version name.

GitHub shows "Run workflow" for a workflow file on the default branch, `main`, and a run uses that file. The workflow depends on repository settings. The repository owner sets them once:

- A fine-grained personal access token of the owner's, for this repository only, with the repository permissions "Contents" and "Workflows" set to read and write. The two rulesets named below let only the owner push `main` and create a `v*` tag, and GitHub starts no workflow from a tag that a run pushes with its own token, so the run pushes with the owner's. "Workflows" is needed because the push moves `main` over commits that change a workflow file. With an expired token the run stops with nothing changed.
- Under Settings, Environments, an environment `release` holds the token as the secret `RELEASE_TOKEN`. Its "Deployment branches and tags" is "Selected branches and tags", with one rule of ref type "Branch" and name pattern `main`, and it has no required reviewer. Only a run of a workflow file on `main` reads the token, and only the owner pushes `main`.
- An environment `release-approval` has the owner as its one required reviewer, with "Prevent self-review" off, as the owner both starts the run and approves it. It holds no secret. GitHub creates an environment that a job names and the repository lacks, with no reviewer, and a run would then not wait: this environment is set up before the token is stored.

Pushing a `v*` tag runs [`.github/workflows/release.yml`](.github/workflows/release.yml). It publishes the Android app, the browser version and the desktop app from the commit the tag names, so all three are the same release:

1. The first job compares the tag, without its `v`, with `versionName` in the build file, and stops with both values named when they differ. It then runs the check, `./gradlew check`.
2. It builds the site with `./gradlew :browser:jsBrowserDistribution`, and then the signed APK. See [ADR 0001](docs/adr/0001-dedicated-release-signing-key.md) for how releases are signed.
3. It publishes the APK as a GitHub Release.
4. A second job publishes the site to GitHub Pages, at <https://iirorantanen.github.io/hema-scorepad/>. That job is handed no signing secret.
5. Four more jobs, two on a Linux runner and one each on a Windows and a macOS runner, build the desktop app's `.deb`, `.AppImage`, `.msi` and `.dmg` with `./gradlew :desktop:packageDeb`, `packageAppImage`, `packageMsi` and `packageDmg`, and add each to the GitHub Release as `hema-scorepad-<version>` with its ending. They are handed no signing secret, and the four are unsigned ([ADR 0041](docs/adr/0041-a-desktop-app-from-the-android-apps-screen.md), [ADR 0045](docs/adr/0045-an-appimage-for-linux.md)).

A step that fails stops the steps after it, so nothing is published before the check passes, and neither the site nor an installer is published without the APK. An installer whose job fails is missing from the release until that job is run again.

The site is the directory `browser/build/dist/js/productionExecutable` as the build writes it. The source map `browser.js.map` is published with it. A browser's developer tools fetch it; the scoreboard does not, and the service worker does not keep it.

Publishing the site depends on repository settings. The repository owner sets them once, before the first tag that publishes the site:

- Under Settings, Pages, "Build and deployment", the source is "GitHub Actions".
- Under Settings, Environments, `github-pages`, "Deployment branches and tags" is "Selected branches and tags", with one rule of ref type "Tag" and name pattern `v*`. The workflow runs on a tag, and GitHub's default for that environment lets only the default branch deploy. If the environment is not listed, create it under that name.
- After the first release that publishes the site, the repository's website link, under "About" on the repository page, is set to the address.

When the second job fails on a setting, the GitHub Release is already published. Correct the setting and re-run the failed job within one day: GitHub keeps the built site for that long.

A ticket labelled `ready-for-agent` can be worked with no person at the keyboard. [`.github/workflows/work-ticket.yml`](.github/workflows/work-ticket.yml) runs two Claude sessions, one after the other. The first, with the skill in [`.claude/skills/work-ticket/`](.claude/skills/work-ticket/SKILL.md), takes one ticket, makes the change on a branch `factory/<number>-<name>`, checks it on the emulator and in a browser and commits it. The second, with the skill in [`.claude/skills/land-ticket/`](.claude/skills/land-ticket/SKILL.md), pushes the branch, puts the pictures on the ticket and opens a pull request against `development`. Once the pull request's checks pass, it reads once what the Review workflow below found in it: it fixes each finding that is right in a further commit, waits for the checks again, and lists each rejected finding with its reason under "Judgement calls" in the pull request. Then it merges the pull request into `development` by rebase, so each commit lands with its message unchanged; when `development` has moved in the meantime, the run rebases its branch first and waits for the checks again. The Review workflow, and no person, reads the pull request before it lands on `development`, and a commit the run pushes after the review is not reviewed. A run whose check keeps failing leaves a draft pull request, which it does not merge. The GitHub token of a session lasts one hour, and each session gets its own, so the time the change takes to build is not taken from the time to land it. A second session that still waits for a check after its hour cannot merge, and ends with its pull request open. The workflow fails such a run and says so on the ticket, and the pull request waits for the maintainer to merge it. The commit of a run that ended before its push is in the artifact `ticket-pictures` on the page of the run, as `commit.bundle`, kept for 14 days. A ticket closes when its commit lands on `development`: the commit carries `Closes #<number>` on a line of its own, and [`.github/workflows/close-tickets.yml`](.github/workflows/close-tickets.yml) closes each ticket that a commit pushed to `development` names so, with a comment that names the commit. This holds for every commit, the night run's or a person's. A closed ticket no longer blocks the tickets that wait for it, before the release that ships its change. GitHub itself closes such a ticket only when the commit reaches `main`, the default branch. Until its commit lands, the ticket stays open and assigned, so no run takes it again. Start a run under Actions, "Work ticket", "Run workflow", with a ticket number, or with none for the lowest-numbered ticket that is ready:

```bash
gh workflow run work-ticket.yml -f ticket=76
```

The workflow also starts by itself every night at 01:17 UTC and takes the lowest-numbered ready ticket that the repository owner or the Claude GitHub App wrote, and no other account's. A night does nothing while a pull request from a `factory/` branch is open, drafts included, or when no ticket is ready. GitHub disables the schedule of a public repository after 60 days with no activity in the repository: Actions, "Work ticket", "Enable workflow" turns it on again.

The three night workflows, this one and the Triage ticket and Propose ticket workflows below, check out `development`. GitHub reads the file of a scheduled workflow from the default branch, `main`, so a change to a night workflow takes effect at the next release. A run started by hand from another branch, as with `gh workflow run triage-ticket.yml --ref development`, does not try the change out before that: the Claude GitHub App gives its token only to a workflow file identical to the one on `main`, and the action then ends its step as passed without starting Claude. In the Actions run list, the title of a run started with a ticket number names it, as in "Work ticket #76"; the summary on the page of every run links its ticket, or says that the run took or created none. GitHub shows the summary when the job has ended: while a Triage ticket run is running, the name of its Claude step names the ticket, as in "Triage ticket #52".

A ticket labelled `needs-triage` is triaged the same way. [`.github/workflows/triage-ticket.yml`](.github/workflows/triage-ticket.yml) runs Claude with the skill in [`.claude/skills/triage-ticket/`](.claude/skills/triage-ticket/SKILL.md) every night at 00:17 UTC, on the lowest-numbered ticket in the queue that [`scripts/triage-queue.sh`](scripts/triage-queue.sh) prints. The queue holds tickets that the repository owner or the Claude GitHub App wrote, and no other account's; the Check workflow tests that rule with [`scripts/triage-queue-test.sh`](scripts/triage-queue-test.sh). The run settles a decision itself by taking the option it recommends, a matter of taste with no precedent in the app included, and asks the maintainer only a reserved decision: one a later ticket cannot take back once a release is out, such as what the app stores or a permission; one that changes what the project says of itself or sells, such as the privacy text or the store listing; one that goes against an ADR, the glossary, `.out-of-scope/`, the behaviour reference or the ticket itself; whether to build at all, or what the referee gets where the ticket does not say; and a split of a ticket into more than three new tickets. A ticket with a reserved decision open gets it as a question in a comment under "Triage Notes", and the label `needs-info`. The maintainer answers in a comment on the ticket, which puts it back in the queue; "as recommended" is an answer, and a comment that names a settled decision overrules it, up to the night the ticket is worked. Once no reserved decision is open, a run rewrites the ticket's body as an Agent Brief and labels it `ready-for-agent`, and the Work ticket workflow takes it from there, the same night at the earliest. A ticket whose work needs the maintainer, such as a change to a workflow or a library the ticket does not name, gets the brief with a line on why and the label `ready-for-human` instead. A decision the run settled shows in three places: the triage notes on the ticket, with its options and its reason; the opening paragraph of the brief, marked as settled in triage; and the judgement calls of the pull request that works the ticket. No person reads the brief before the ticket is worked. A run also closes and splits tickets. A ticket whose every behaviour already holds on `development` gets a comment that names the file showing each behaviour, and is closed as completed. A ticket for a concept that `.out-of-scope/` already rejects gets a comment with a link to the entry and the label `wontfix`, and is closed as not planned. A rejection on the run's own judgement is a reserved decision, asked with closing recommended, and the run closes the ticket the same way once the maintainer's comment rejects it. The run writes nothing to `.out-of-scope/`. A ticket too large for one pull request is split, unless whether to build it at all is still asked: it keeps the smallest piece that is useful by itself and is triaged as that piece in the same run, and each other piece becomes a new ticket labelled `needs-triage` that names the ticket it was split out of, with a blocker edge where a piece needs another. A ticket that a Work ticket run found too large for one pull request comes back labelled `needs-triage` with the split it proposes in a comment, and that comment puts the ticket in the queue again. Reopening a ticket is the maintainer's. Start a run by hand with a ticket number, or with none for the next in the queue:

```bash
gh workflow run triage-ticket.yml -f ticket=52
```

A third night workflow proposes the tickets. [`.github/workflows/propose-ticket.yml`](.github/workflows/propose-ticket.yml) runs Claude with the skill in [`.claude/skills/propose-ticket/`](.claude/skills/propose-ticket/SKILL.md) every night at 23:17 UTC, an hour before the Triage ticket workflow. A run finds one feature, bug fix or refactoring and creates one ticket for it: a stub labelled `needs-triage` and one of `bug` and `enhancement`, which names where the idea came from and the decisions it leaves open for triage. The Claude GitHub App writes the stub, so the triage queue takes it. The run shows that the idea is new: it does not hold on `development`, no ticket that the repository owner or the Claude GitHub App wrote asks for it, open or closed, and `.out-of-scope/` does not reject it. A bug names the code path that produces it. The run reads the tracker through [`scripts/own-tickets.sh`](scripts/own-tickets.sh) alone, which prints the tickets of those two authors and no comment, so no text of another account reaches the stub; the Check workflow tests that rule with [`scripts/own-tickets-test.sh`](scripts/own-tickets-test.sh). The run changes no other ticket and no file of the repository. Every night creates a stub, however many wait: a triage night takes one ticket, the lowest number first, so a stub is triaged the same night only when nothing older is in the queue. Start a run by hand under Actions, "Propose ticket", "Run workflow", or:

```bash
gh workflow run propose-ticket.yml
```

A pull request into `development` is reviewed before it lands. [`.github/workflows/review.yml`](.github/workflows/review.yml) runs Claude with the skill in [`.claude/skills/review-pull-request/`](.claude/skills/review-pull-request/SKILL.md) when such a pull request is opened, or a draft is marked ready for review. It reviews the pull requests of the repository owner and of the Claude GitHub App, which are those a Work ticket run opens, and skips every other author's, Dependabot's included: GitHub hands no secret to a run that Dependabot starts. A draft is reviewed when it is marked ready, not when it is opened, and a push to an open pull request starts no other review. The session saw none of the work. It runs the `code-review` skill of the mattpocock-skills plugin on the diff from `development`, against `CODING_STANDARDS.md` and each ticket that a commit of the pull request names with `Closes #<number>`, or against `CODING_STANDARDS.md` alone when no commit names one. The Claude GitHub App posts each finding as a comment on the line it concerns, and one summary comment that names what the review was held against and lists the findings, or says that there are none. The review changes and approves nothing. Its check, Review, passes whatever the review finds and fails only when the review did not run to its end or posted nothing, and it does not gate the merge: the Work ticket run above answers the findings, and the maintainer does on any other pull request. On a pull request the action takes `.claude/`, the skill included, from `development`, so a pull request does not change the skill that reviews it. GitHub reads the workflow file from the pull request, and the Claude GitHub App gives its token only to a workflow file identical to the one on `main`: the first review runs after the release that brings the file to `main`, and until then every run fails with nothing posted, as does the run of a pull request that changes the file.

The log of a run is public, as the repository is, and shows none of what Claude read, ran or wrote. Every run of the four workflows that run Claude, the three night workflows and Review, saves that as its transcript, subagents included: the artifact `transcript` on the page of the run, kept for 14 days. A run that was cut off saves what Claude Code had written by then. An artifact of a public repository is public too, and a transcript can hold the token of the Claude subscription, which is in the environment of every command Claude runs. The run therefore encrypts the transcript with `gpg` to the public key in [`.github/transcript-key.asc`](.github/transcript-key.asc), and only the maintainer's private key opens it. That key pair does nothing else. When the private key is lost, a new pair replaces it: `gpg --armor --export` writes the public half to the file, and the transcripts encrypted to the old key stay closed.

A transcript is what a retro of a run reads, with the `retro` skill of the mattpocock-skills plugin for example. Download and decrypt it into `build/`, which git ignores, with the number at the end of the run's address:

```bash
run=47371771682
gh run download $run -n transcript -D build/transcript-$run
gpg --decrypt build/transcript-$run/transcript.tar.gz.gpg | tar -xz -C build/transcript-$run
```

`build/transcript-<run>/projects/` then holds the transcript as Claude Code wrote it, one `.jsonl` file per session. `claude-execution-output.json` beside it holds the same messages as the action collected them, and is there only when the run reached its end. Of a Work ticket run, it holds the last session alone.

The four workflows depend on repository settings, and Review needs none besides these. The repository owner sets them once:

- The [Claude GitHub App](https://github.com/apps/claude) is installed on the repository. The pull request comes from it, so the Check and Review workflows run on the pull request, and the app merges it into `development`. The comments of a review come from it too.
- The secret `CLAUDE_CODE_OAUTH_TOKEN` holds a token from `claude setup-token`. A run counts against the limits of that Claude subscription. Each run installs the latest Claude Code and asks for the model `opus`, so it runs on the latest Opus the subscription gives. A night can start one run of each night workflow, and each pull request that is reviewed starts one Review run.
- Under Settings, Rules, two rulesets let only the owner push to `main`, and only the owner create, move or delete a `v*` tag, because a tag starts a release with the signing key. No ruleset covers `development`, so the Claude GitHub App can merge there.

The store listing for F-Droid is in [`fastlane/metadata/android/en-US/`](fastlane/metadata/android/en-US/): the name, the short and the full description, the icon and the phone screenshots F-Droid shows for the app. F-Droid reads them from the source of the release it publishes. The descriptions are drawn from the [behaviour reference](docs/behaviour.md), and the screenshots are taken on the emulator ([`docs/agents/emulator.md`](docs/agents/emulator.md)).

[`docs/fdroid/io.github.iirorantanen.hemascorepad.yml`](docs/fdroid/io.github.iirorantanen.hemascorepad.yml) is a draft of the build recipe F-Droid keeps for the app in its `fdroiddata` repository. From it F-Droid rebuilds each `v*` tag and publishes the APK of that release from GitHub Releases only when the rebuild matches it, signature aside ([ADR 0005](docs/adr/0005-fdroid-publishes-the-release-signed-apk.md)). Its build entry holds placeholders until the recipe is submitted.

The artwork is in [`docs/brand/`](docs/brand/):

- `fiore.svg` is the master of Fiore the Boar: the head in colour and, under the id `fiore-mono`, its one-colour form.
- `icon.svg` is the icon, the head on black, in the square an Android launcher masks.
- `readme-header.svg` is the picture at the top of this file.
- `social-preview.png` is the picture GitHub shows with a link to the repository. It is uploaded by hand in the repository settings and is rendered from `social-preview.svg`.

The icon, the two pictures, the two layers of the Android launcher icon in `app/src/main/res/drawable/`, the three PNG files of the browser version's icon in `browser/src/jsMain/resources/`, the icons of the desktop app's installers for Windows and macOS, `desktop/icon.ico` and `desktop/icon.icns`, and the icon of the store listing, `fastlane/metadata/android/en-US/images/icon.png`, each hold a copy of the master's shapes. After a change to the master, write them again. The command needs Python 3 and the JDK:

```bash
python3 scripts/brand/derive.py
```

The check fails when one of those files differs from what the command writes, and names the file. It also fails when the head without its feather no longer fills the circle of 33 dp that no launcher mask cuts: `CX`, `CY` and `VIEWPORT` in the script place the head in the launcher icon. A PNG file is drawn by `scripts/brand/Png.java` and compared by its pixels, and so is each PNG the `.ico` and the `.icns` hold: 16, 32, 48 and 256 px in the `.ico`, and 128, 256, 512 and 1024 px in the `.icns`. `icon-maskable-512.png` shows the head smaller than the other two: a home screen may cut that file down to a circle of 0.4 of its width, and the head stays inside it. The one-colour form is computed by `scripts/brand/Mono.java`, where the shapes it is made of are typed a second time: a change to the shape of the head is repeated there.

Render the social preview again after a change to its SVG. The digits and the name take the default font of the machine that renders it:

```bash
google-chrome --headless --hide-scrollbars --window-size=1280,640 --screenshot=docs/brand/social-preview.png docs/brand/social-preview.svg
```

Write a page that shows the icon and the themed icon at 192 px and 48 px, in a round and a rounded-square mask:

```bash
python3 scripts/brand/sheet.py build/icon-sheet.html
```

The project's vocabulary (bout, fencer, referee, signal and so on) is defined in [GLOSSARY.md](GLOSSARY.md).

## Credits

The way this project is built, with agents that propose, triage and work its tickets, rests on [Matt Pocock's skills](https://github.com/mattpocock/skills). The skills in `.claude/skills/` and the agent docs in `docs/agents/` began as modified versions of his skills, and the workflows that work tickets and review pull requests also run his `mattpocock-skills` plugin. Thank you, Matt: the project could not have been built this way without your work.

## Licence

HEMA Scorepad is under the [MIT licence](LICENSE). The licence covers the code and the artwork, Fiore the Boar included.

The skills in `.claude/skills/` and the docs in `docs/agents/` derived from Matt Pocock's skills are also under the MIT licence of [mattpocock/skills](https://github.com/mattpocock/skills), copyright (c) 2026 Matt Pocock; its text is in [licences/mattpocock-skills-MIT.txt](licences/mattpocock-skills-MIT.txt).
