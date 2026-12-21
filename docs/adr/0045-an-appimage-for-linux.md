# An AppImage for Linux

The desktop app reached Linux only as a `.deb` (ADR 0041), so a referee on Fedora, Arch or openSUSE had no file to run. On 2026-12-16 the maintainer chose an AppImage and a Flatpak beside it, the AppImage for being "easily transferrable by usb stick" and the Flatpak for updating itself ([#336](https://github.com/iirorantanen/hema-scorepad/issues/336), [the answer](https://github.com/iirorantanen/hema-scorepad/issues/336#issuecomment-7771339617)).

**One file that runs anywhere.** Each release adds `hema-scorepad-<version>.AppImage` to the GitHub Release, beside the `.deb`: the app image the `.deb` installs, with its own Java runtime, in one file for 64-bit Intel or AMD Linux. A referee makes it executable and runs it, with nothing installed, on a distribution the `.deb` does not reach, or from a USB stick on a computer that is not theirs. It is one more unsigned file on the release, with no store, account, review or secret, as ADR 0041 releases the installers.

**No sandbox.** An AppImage runs as the `.deb`'s app does, so the desktop app needed no change. It saves in the same folder, and a referee who moves between the two keeps the bout, the settings and the results. It keeps the display awake with the host's `xdg-screensaver` and notices a lock with the host's `dbus-monitor`, and bundles neither: both only reach services of the host's desktop, and where one is missing the app does what it already does without it. It hosts judges and spectators through the host's BlueZ, as the `.deb`'s app does (ADR 0044).

**Built by `packageAppImage`** (`desktop/build.gradle.kts`), which wraps Compose's app image with `appimagetool` and AppImage's static type-2 runtime, so the file needs no `libfuse2`, which Ubuntu 22.04 and later lack. Both are downloaded at a pinned release and checked against a SHA-256 the build file names. The file carries the `.desktop` entry "HEMA Scorepad" and Fiore's `icon-512.png`, for a tool such as AppImageLauncher or Gear Lever that adds an AppImage to the menu, and installs no menu entry by itself. It embeds no update information: the app does not update itself (ADR 0041).

## Considered Options

- **A Flatpak**: chosen too, for updating itself, and follows in [#337](https://github.com/iirorantanen/hema-scorepad/issues/337). Its sandbox brings decisions the AppImage does not: where it is published, its permissions for the screen saver, the session bus and Bluetooth, a save folder of its own, and how it is built.
- **A Snap**: not chosen. It mostly reaches Ubuntu, which the `.deb` serves, and needs a Snap Store listing with a store secret for the Release workflow.
- **The AppImage with the architecture in its name**, as AppImage's convention has it: the `.msi`, the `.dmg` and the `.deb` carry none, and README states it.

## Consequences

- The Release workflow has a fourth desktop job, on the Linux runner. It downloads `appimagetool` and the runtime from GitHub at each release; a release of either that is withdrawn fails that job alone, and the release then lacks the AppImage until the pins are raised.
- The pins are raised by hand: Dependabot does not see them.
- x86_64 only, as the `.deb` and the runner that builds it.
- A referee updates by downloading the next release's file.
- Checked on Linux from a local build: the file ran, its settings showed the release number, and a bout saved from it came back in the `.deb`'s app image and the other way. Hosting judges from the AppImage was not tried. The job of the Release workflow is first run by the next release.
