# A judge joins from Chrome

The maintainer asked that a judge can follow a bout from Chrome on a computer (#279). On 2026-12-10 the maintainer chose to build judges in the browser version, after a try in Chrome against a phone running the Android app ([answer 1: B](https://github.com/iirorantanen/hema-scorepad/issues/279#issuecomment-7582978419)), and how the judge chooses a scoreboard ([answer 3: A](https://github.com/iirorantanen/hema-scorepad/issues/279#issuecomment-7583983118)). The try of 2026-12-14 connected, wrote the identifier and followed the bout ([report](https://github.com/iirorantanen/hema-scorepad/issues/279#issuecomment-7710233384)).

The browser version is a judge's device on the link of ADR 0011, through Web Bluetooth, which Chrome has on Windows, macOS, ChromeOS and Android, and on Linux behind a flag. Web Bluetooth has the central role only, so a browser joins a scoreboard and never hosts one. Safari, Firefox and iPhones have no Web Bluetooth and show no Judge a bout.

**Choosing a scoreboard.** Judge a bout opens Chrome's device chooser for the scoreboard's service. A web page cannot read a scan response, so the chooser lists each scoreboard as "Unknown or unsupported device", with an address that changes, and not by its number. The scoreboard's GATT service therefore gains a readable characteristic with the same five bytes as its scan response's service data: the link version, the count of judges holding a place, the number in two bytes, and the Judges and Spectators bits. After the pick the browser reads it, shows "Different release", "Scoreboard <number> has Judges off" or "Full: four judges" and drops the link, or joins and shows "Judging scoreboard <number>", which the judge checks against the referee's number; with the wrong one the judge presses Leave and chooses again. The bout module reads the five bytes, so both versions read them the same way. `JUDGE_LINK_VERSION` stays 5: no release speaks the link, and an Android judge never reads the characteristic.

**Join again** reconnects to the device chosen in the chooser, with the same identifier, and gives "Scoreboard <number> not found" after ten seconds, or when the device answers with another number. It needs no second pick while the scoreboard keeps its address.

## Considered Options

- **A name advertised with the number,** so the chooser lists the scoreboard by it. Refused: Android advertises the phone's Bluetooth name, so the scoreboard would rename the referee's phone.
- **Chrome's service-data filter,** narrowing the chooser by a typed number or the Judges bit. Refused for now as untried; a later ticket can add it if it works.
- **Opening the chooser again on Join again.** Refused: the judge would choose again after every drop, and the Android app's Join again keeps the judge's number without asking.

## Consequences

- A judge in Chrome follows the bout with no zones, no Confirm and no call, and sends no name (#316 adds the call, #317 My name). The referee sees such a judge as "Judge 1" to "Judge 4", and its call never holds up the referee's hits.
- Nothing of the link is stored in the browser either: no identifier, no scoreboard and no result of the referee's bout. After a reload no scoreboard is remembered.
- The page hidden drops the link and shows "Disconnected", as the Android judge's app leaving the foreground does. While joined, the page does not reload onto a new release and the settings do not open.
- The privacy text says the bout goes to judges' or spectators' phones or computers. The store listing, which describes the Android app, is unchanged.
- A spectator following from Chrome (#285) can read the same characteristic and reuse the same Web Bluetooth client.
