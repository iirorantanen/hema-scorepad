# A phone films the bout

The maintainer asked for a video of the bout with the score shown live over it (#284). On 2026-12-10 the maintainer chose to build it in the Android app, with the microphone's sound and the video kept in the Movies folder ([answer](https://github.com/iirorantanen/hema-scorepad/issues/284#issuecomment-7583015690)), and then made filming separate from refereeing: a second phone, on a tripod, connects to the bout as a spectator's phone does and films there ([comment](https://github.com/iirorantanen/hema-scorepad/issues/284#issuecomment-7585718221)). On 2026-12-14 the maintainer chose CameraX 1.7.0 as the camera library.

**Film a bout** is in the settings below Follow a bout. The filming phone joins the referee's scoreboard as a spectator (ADR 0036): nothing on the link and nothing on the referee's phone is new, and the referee's line of spectators counts it. Its screen is its own, not the spectator's display: the rear camera's picture, Start filming and Swap.

**The strip is drawn into the frames.** CameraX's overlay effect draws the strip onto each frame before the picture and the video are cut from it, on a thread of its own, so the video shows the score in every player and on every site, and the picture shows the strip as the video has it. The picture and the video share one 16:9 cut of the camera's frame. Left to themselves they are cut differently, and the video lost the names at the strip's ends. What the strip holds is a rule of the bout module (`Strip`), which the browser version draws too (#287).

**Permissions.** The app asks for `CAMERA` and `RECORD_AUDIO`, and for `WRITE_EXTERNAL_STORAGE` up to Android 9 (`maxSdkVersion="28"`), each only when Film a bout is tapped. The video goes to the Movies folder through the media store, which needs the storage permission on Android 8 and 9 only. The camera and the microphone are declared as features the app does not require, so a device without them installs the scoreboard and shows no Film a bout.

**The video.** One MP4 per Start filming, with H.264 and AAC, both named to the recorder: left to itself it took the device's default, the microphone's sound in AMR on the emulator. A video ends at Stop filming, at Back and when the app leaves the foreground, and is kept each time. No foreground service films on in the background.

## Considered Options

- **Filming on the referee's phone**, with a Record video switch. Replaced by the maintainer: the referee's phone is in the referee's hand, and a phone on a tripod sees the bout.
- **Hand-written Camera2, MediaCodec and OpenGL**, with no new library. Refused by the maintainer: several hundred lines that only a real device tests.
- **The score as a subtitle track or a separate file.** Refused in triage: only frames with the strip drawn in show it everywhere.
- **A role of its own on the link for the filming phone.** Refused in triage: a spectator's snapshot already holds everything the strip shows.
- **The video in the app's own storage, shared from a list in the app.** Refused by the maintainer: a referee looks for a video in the gallery.

## Consequences

- The three permissions cannot be taken back once released. The privacy text and the store listing name them, and say the video stays on the filming phone.
- A video holds the fencers' names the referee entered, on a phone that is not the referee's. ADR 0035 already sends the names to every spectator.
- CameraX 1.7.0 brings Dagger, Guava and their annotations into the app, and three texts beside Apache-2.0: libyuv's BSD licence, in the native code of `camera-core`, the Checker Framework annotations' MIT licence, and the NOTICE of Jakarta Dependency Injection. The Licences show the three in full (`otherTexts` in `app/build.gradle.kts`), and the build still fails on any other library that is not Apache-2.0 alone.
- The scoreboard keeps its number until the app is closed, also when the referee switches Spectators off (#313): Join again on the filming phone finds it once Spectators is back on, and the strip comes back in the same video.
- Checked on two emulators on Android 16. Not checked on a real camera, nor on Android 8 and 9, where the media store takes the Movies folder as a path.
- The browser version films in a browser that can follow (#285), drawing the strip on a canvas, and saves an MP4 or WebM download (#287). The browser asks for the camera and the microphone at each use, so no permission is installed.
