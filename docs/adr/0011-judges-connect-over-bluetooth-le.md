# Judges connect over Bluetooth LE

The scoreboard ran on one device and linked to no other. The maintainer decided on 2026-12-03 (#46) that judges join the referee's scoreboard from their own phones under Nordic 3–2. On 2026-12-08 the maintainer extended judges to every ruleset with hits (#239). This first piece connects one judge, on Android 12 and later, who follows the bout read-only.

One device, the referee's, holds the bout: the bout timer, the point log, doubles, warnings, deductions, undo, the fencers' names and any pool, exactly as on a scoreboard with no judge. The judge's device receives a snapshot of the bout from a GATT characteristic of the referee's device, carrying a link version, and shows it read-only. The bout rules in the shared `bout` module stay its one source; the judge's device works nothing out of its own.

The link is Bluetooth LE with no Android pairing: the referee's device advertises the scoreboard by a four-digit number, and the judge's device lists the numbers and connects to one with a tap. Bluetooth LE is declared as not required, so the app still installs and runs on a phone without it.

`minSdk` stays at 26 (ADR 0003). On Android 8 to 11, scanning for Bluetooth LE needs the location permission; #164 adds it with its line in the privacy text. Until then judges show on Android 12 and later only, where `BLUETOOTH_SCAN` is declared `neverForLocation` and no location permission is asked for.

The fencers' names are not sent to a judge: the snapshot holds the score, the point log, the bout timer reading, the counts of doubles and warnings, "Last exchange" and the side arrangement. ADR 0009's "Names are personal data on the device" still holds.

- ADR 0035 supersedes this paragraph: the snapshot holds the fencers' names, and a judge's device shows them (#278).

## Considered Options

- **Android pairing, or Bluetooth Classic**: Android's pairing dialog on both phones before every session, for a link that holds a few bytes.
- **Wi-Fi or a server**: needs the internet permission or a network, against an app that works in a sports hall with neither.
- **Raising `minSdk` to 31**: no location permission at all, but drops the phones on Android 8 to 11 that run the scoreboard today.
- **Judges in the browser version too**: Safari on an iPhone has no Web Bluetooth, and Chrome cannot accept a connection, so a browser can neither host a scoreboard nor reach every judge.

## Consequences

- Judges are in the Android app only; the browser version shows nothing of them.
  - Replaced by ADR 0039: a judge can join from the browser version in Chrome, through Web Bluetooth. Hosting judges stays in the Android app only.
  - Replaced by ADR 0044: the desktop app on Linux hosts judges too, through BlueZ.
- The manifest declares `BLUETOOTH_SCAN`, `BLUETOOTH_CONNECT` and `BLUETOOTH_ADVERTISE`, and still no internet permission. The privacy text and the store listing say the bout leaves the device to judges' phones over Bluetooth and nowhere else.
- Both editions and test builds speak the same link. A release that does not speak a scoreboard's link version shows it as "Different release" and does not join it.
- Nothing of the link is stored: Judges is off at every app launch, and no judge or scoreboard is remembered.
- More than one judge (#163), Android 8 to 11 (#164), drop-outs and Remove (#110) and judges entering hits (#102) build on this link.
