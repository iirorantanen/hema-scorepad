# Spectators follow over Bluetooth LE

The maintainer asked that anyone can follow the bout from their own device, with a view of no controls that also serves as an external monitor (#282). On 2026-12-10 the maintainer chose the judges' Bluetooth LE link for it, with the browser version following in Chrome as a ticket of its own, #285 ([answer](https://github.com/iirorantanen/hema-scorepad/issues/282#issuecomment-7582888022) to the [triage notes](https://github.com/iirorantanen/hema-scorepad/issues/282#issuecomment-7582393012)).

A spectator is a new role on the link of ADR 0011. The referee switches **Spectators** on in the settings, under every ruleset, and the scoreboard advertises under the same four-digit number as for judges. A spectator's phone opens **Follow a bout**, taps the number, and follows the bout: the same snapshot a judge reads, names included (ADR 0035), drawn in the referee's side arrangement with no zones, no Confirm, no control bar and no line while it follows. A spectator holds no judge's place, is accepted with no question, and counts toward neither the four judges nor "Full: four judges".

**On the link.** The advertisement's service data gains a fifth byte that says which of Judges and Spectators is on, so Judge a bout lists only scoreboards with Judges on and Follow a bout only those with Spectators on. A spectator's device writes to a characteristic of its own before it subscribes to the bout, as a judge's writes its identifier, so a watch or headphones connected to the referee's phone are neither. `JUDGE_LINK_VERSION` goes from 4 to 5. No release speaks the link yet (ADR 0035), but a test build that reads the advertisement as four bytes would list a scoreboard with Spectators on alone as one to judge; with 5 it shows such a scoreboard as "Different release" instead.

## Considered Options

- **Widen Judges to every ruleset and let spectators join through it.** Refused in triage: Judges stays as it is, and the referee decides when the bout leaves the device.
- **Spectators through the advertisement alone, with no connection.** Refused in triage: legacy advertising leaves too few bytes for the names, and extended advertising is missing on some phones.
- **A local network or the internet, so any browser can follow.** Refused by the maintainer: it needs the internet permission, against ADR 0011, the privacy text and the store listing.

## Consequences

- ADR 0011's other consequences still hold: Android app only, no internet permission, the same link in both editions and test builds, nothing of the link stored. Spectators is off at every app launch, and no spectator or scoreboard is remembered.
  - Replaced by ADR 0044 for "Android app only": the desktop app on Linux hosts spectators too, through BlueZ.
- The privacy text and the store listing say the bout goes to judges' or spectators' phones over Bluetooth and nowhere else.
  - Added to by ADR 0051: the spectators' devices get the open tournament too, and whether the bout has begun.
- How many spectators can follow is what the referee's phone accepts beside its judges, often a few. There is no list of spectators and no Remove.
- Choosing another ruleset keeps the spectators connected; simple mode switches Spectators off, as it hides the switch.
- The browser version following in Chrome (#285) builds on this link.
  - Built: ADR 0040 records the browser version following in Chrome, and the readable roles it adds to the service.
- A TV follows the bout as a spectator's device, with the same app and the same link: ADR 0056.
- A scoreboard that cannot send service data is listed by its local name, with `JUDGE_LINK_VERSION` still 5: ADR 0042.
