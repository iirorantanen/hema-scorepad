# A TV follows the bout

The maintainer asked for an app for Google TV that works as a spectator's screen (#391). A spectator's phone already shows what the TV should show: the bout, with no controls (ADR 0036). On 2026-12-28 the maintainer chose the smallest version, in the main edition only ([answer](https://github.com/iirorantanen/hema-scorepad/issues/391#issuecomment-8166431699) to the [first triage notes](https://github.com/iirorantanen/hema-scorepad/issues/391#issuecomment-8166232765)); the rest was settled in triage, there and in the [second notes](https://github.com/iirorantanen/hema-scorepad/issues/391#issuecomment-8166570561).

**The same app.** The Android app has a TV launcher entry and a banner, and starts differently where Android says the device is a TV (`FEATURE_LEANBACK`), which Google TV and Android TV both do. The application ID, `minSdk`, the permissions and the link stay as they are, and `JUDGE_LINK_VERSION` stays 5.

**It opens on the list of Follow a bout**, in place of the device's own bout, which never shows there. A TV has nothing else to do, and reaching Follow a bout through the settings would need simple mode switched off with a remote. As the own bout never shows, no key reaches it either: a change to it would go unseen.

**The main edition only.** Google Play reviews an app with a TV entry against rules of its own, and a failed TV review can hold up updates for phones too. One rule lets the TV's screen saver start while no video plays, which may not fit a score that must stay in sight. So the entry is in `app/src/tv/`, merged into the main edition and its test build alone, and the Play edition gets a ticket of its own after #43.

**The list stays fresh.** On a phone the list is open for a moment; on a TV it can be open for hours. There a scoreboard not heard from leaves the list, and the scan starts again each 15 seconds, as Android stops one that runs long.

## Considered Options

- **A separate TV app** with its own application ID and listing. Refused by the maintainer: Google recommends one app for phones and TVs, and an application ID is permanent.
- **The whole scoreboard on the TV**, scored with the remote. Refused by the maintainer: every control and dialog would need reworking for a remote.
- **The Play edition opening on the list too, without the entry.** Refused in triage, by the maintainer's choice of the main edition only.
- **The TV joining again by itself after a dropped link.** Refused in triage: nothing reconnects by itself (ADR 0036). Join again has the highlight, so one press of OK does it.

## Consequences

- The TV app is installed by hand from GitHub Releases until F-Droid or Google Play has it.
- The privacy text and the store listing name TVs beside phones. Play's listing leaves those words out until the Play edition follows on a TV too.
- The screen stays on only while the TV follows a bout; on the list the TV's screen saver may start.
- Tried on an Android TV emulator that followed a phone emulator over Bluetooth LE. Still to try: a real Google TV, whose Bluetooth may find or hold a scoreboard less well.
