# A spectator follows from Chrome

The browser version had no Bluetooth: a spectator needed an Android phone or tablet (ADR 0036). On 2026-12-10 the maintainer chose to let the browser version follow as a spectator, as a ticket of its own after the Android app's spectators ([answer 1 B on #282](https://github.com/iirorantanen/hema-scorepad/issues/282#issuecomment-7582888022)), with the scoreboard chosen in Chrome's chooser and its number read from a new readable characteristic ([answer 3 A on #279](https://github.com/iirorantanen/hema-scorepad/issues/279#issuecomment-7583983118)). The maintainer's try in Chrome on a computer ([2026-12-14](https://github.com/iirorantanen/hema-scorepad/issues/279#issuecomment-7710233384)) connected to the scoreboard, subscribed to the bout and got a 130-byte bout whole in one notification, and showed that Chrome's chooser lists the scoreboard as "Unknown or unsupported device", with an address that changes.

**Web Bluetooth.** In a browser that has `navigator.bluetooth`, the browser version follows a referee's scoreboard in the Android app as a spectator does on Android, through Web Bluetooth called from Kotlin/JS, with no new library (`Spectator.kt`). It writes the link version to the spectator characteristic and subscribes to the bout, as an Android spectator does: nothing on the referee's phone tells the two apart. A notification that is not a bout, as one cut short, leads to a read of the bout, which Chrome reads whole. Safari, Firefox and iPhones have no Web Bluetooth, and Chrome on Linux has it only behind `chrome://flags/#enable-experimental-web-platform-features`.

**The readable roles.** A web page cannot read the scan response's service data, which holds the scoreboard's number. The browser reads the readable characteristic that ADR 0039 gave the scoreboard's service, with the same five bytes: the link version, the count of judges holding a place, the number in two bytes, and the Judges and Spectators bits. Any device can read it, the same for each, and it changes as the service data does. The bout module writes and reads the five bytes (`Advertised`), and the service's UUIDs moved there, so both versions use one copy. The link version stays 5: a release that cannot read the characteristic has none to read, and the browser shows it as "Different release". A browser judge (#279) reads the same bytes.

**Choosing, then checking the number.** Follow a bout opens Chrome's chooser, filtered by the scoreboard's service. The chooser cannot tell scoreboards apart, so the browser connects to the device picked and shows "Scoreboard <number>" with Follow and Choose again, or why it cannot follow: "Different release" or "Scoreboard <number> has Spectators off". Follow then follows, with a history entry, so Back leaves.

**Join again** connects again to the device picked in the chooser, as Chrome can reconnect only to a device it chose. Where it cannot follow that device within ten seconds, or the device now has another number or Spectators off, it shows "Scoreboard <number> not found". Whether Chrome reconnects after the referee's phone changes its address is untried; the line says what the spectator sees either way.

## Considered Options

- **Filtering the chooser by the service data**, the number or the Spectators bit. Refused in triage: untried, and the number cannot be typed before the chooser opens. A later ticket, if the filter turns out to work.
- **A name advertised with the number**, so the chooser shows it. Refused in triage: it renames the referee's phone, and leaves less room in the advertisement.
- **Opening the chooser again at once** in place of Join again. Refused in triage: the Android spectator's Join again looks for ten seconds, then says "not found".

## Consequences

- The privacy text says the judges' or spectators' phones or computers get the bout over Bluetooth. The store listing, about the Android app, is unchanged.
- The browser version hosts nothing: a browser cannot advertise or accept a connection, so it shows no Spectators switch, nor Judges.
- Nothing of the link is stored, as ADR 0011 and ADR 0036 say: no scoreboard is remembered after a reload.
- While following, the page does not reload onto a new release, which would drop the link mid-bout.
- Checked only in Chromium without Bluetooth, with Web Bluetooth stood in by a script. The try in Chrome against a phone with this change, covering the chooser, the number step, following, Back, a drop and Join again, is still to come: it is an acceptance criterion of #285.
