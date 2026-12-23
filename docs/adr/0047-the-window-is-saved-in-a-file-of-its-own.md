# The window is saved in a file of its own

The desktop app opens its main window at the size and place it had when it was closed, maximised or full screen as it was (#353). That has to be saved somewhere, and what a release has written on referees' computers cannot be taken back. On 2026-12-23 the maintainer chose a file of its own ([answer](https://github.com/iirorantanen/hema-scorepad/issues/353#issuecomment-7987998185) to the [triage notes](https://github.com/iirorantanen/hema-scorepad/issues/353#issuecomment-7843047307)).

**The file.** `window.txt`, in the desktop app's data folder beside `bout.txt`. The `desktop` module alone writes and reads it. The window is no rule of the bout, so it does not go through `BoutStore`, the bout's text or the settings (ADR 0041).

**The line.** One line of six fields with a space between:

1. the placement: `windowed`, `maximised` or `fullscreen`;
2. the placement that leaving full screen brings back, `windowed` or `maximised`, which repeats the first field where that is not `fullscreen`;
3. the windowed window's place, x then y, and its size, width then height, as whole numbers in the units the system's window has in Java.

`fullscreen maximised 1500 -150 900 700` is a window full screen on a second screen, maximised before that, and 900 by 700 before that. A later release can add fields at the end of the line, which this one does not read.

**The screen is told by the place.** The saved window is used when the middle of its top edge lies on a screen connected now. A window maximised or full screen on another screen than its windowed place, as after the system's own shortcut that moves it there, is saved with a windowed place in the middle of the screen it is on.

**Unreadable is as none.** With the file missing, empty or unreadable, or the saved place on no screen, the window opens as before this change, windowed at the system's default size and place.

## Considered Options

- **In the saved bout, through `BoutStore`:** puts a line only the desktop app uses into the text the bout module reads in every version.
- **Java's `Preferences`:** the registry on Windows and a property list on macOS, outside the folder that `docs/behaviour.md` names and that removing the app leaves.

## Consequences

- Earlier releases ignore the file, and a later one can drop it: the window then opens as before.
- The window is saved each time it settles and when the app is closed, so a crash or a shutdown keeps it.
- A test build shares the file with an installed app, as it shares the bout. Where each launch opens its own scoreboard, on a drive whose files cannot be held, the window that changed last is the one saved.
- The spectator window is not saved.
