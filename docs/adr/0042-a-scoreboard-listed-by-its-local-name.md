# A scoreboard listed by its local name

A judge's or spectator's Android device lists a scoreboard from the five bytes of service data in its scan response (ADR 0011, ADR 0036). The desktop app on macOS cannot send service data: CoreBluetooth advertises only a local name and service UUIDs. On Linux the maintainer chose to advertise the same way. So a scoreboard there could not be listed. On 2026-12-17 the maintainer chose to read the five values from the local name where there is no service data, keeping `JUDGE_LINK_VERSION` at 5 ([answer](https://github.com/iirorantanen/hema-scorepad/issues/320#issuecomment-7817888934) to the [triage notes](https://github.com/iirorantanen/hema-scorepad/issues/320#issuecomment-7817240690); [the same for Linux](https://github.com/iirorantanen/hema-scorepad/issues/319#issuecomment-7817888353)).

**The name's form.** The four-digit number, then the link version, then the count of judges holding a place, gone ones included, then the roles (1 Judges, 2 Spectators, 3 both, 0 neither), all as decimal digits with nothing between. "1234523" is scoreboard 1234, link version 5, two judges, Judges and Spectators on. The number comes first so that Chrome's chooser, which shows the name, shows it. `advertisedName` in the `bout` module writes it, beside `advertisedBytes` (ADR 0026).

**How it parses.** A name parses when it is all ASCII decimal digits and at least 7 long, with a version that fits a 32-bit integer: the first four digits are the number, the last is the roles, the one before it the count of judges, and the digits between are the version, so "12341023" is version 10. Any other name, and no name, reads as none, and the scan result is skipped. A later version's name therefore shows its number with "Different release", as the five bytes do. `readAdvertisedName` reads it.

**Read only where there is no service data.** A scan result that carries service data is read from it, whatever its name, so every Android scoreboard is listed exactly as v1.9 lists it. The Android scoreboard sets no name: its advertisement has no room for one beside the 128-bit service UUID, and the service data already serves.

**`JUDGE_LINK_VERSION` stays 5.** The five values and the texts over GATT do not change; only a second place to find them is added. A release that reads only service data skips such a scoreboard rather than misreading it, which was the reason for the step from 4 to 5 in ADR 0036.

## Considered Options

- **List by the service UUID alone, then connect and read the roles characteristic** (ADR 0039): would connect to every scoreboard nearby just to list it.
- **A second 128-bit service UUID whose bytes carry the values:** does not fit beside the first, and macOS moves an extra UUID into an area only Apple devices read.
- **Exactly 7 digits:** a scoreboard of version 10 would not show at all, where it should show as "Different release".
- **Raise `JUDGE_LINK_VERSION` to 6:** every v1.9 phone would show every Android scoreboard of the new release as "Different release", and would still not list one advertised by name.

## Consequences

- v1.9 and earlier do not list such a scoreboard, not even as "Different release": their scan skips a result with no service data before it reads a version. `docs/behaviour.md` says so.
- Once a release reads the name, its form is part of the released link: changing it takes a raise of `JUDGE_LINK_VERSION`.
- The desktop app on macOS (#346) and on Linux (#319) are to advertise by this name. Until one does, nothing a referee sees changes.
- The browser version is unaffected: it lists through Chrome's chooser and reads the five values from the roles characteristic after it connects (ADR 0039, ADR 0040).
