# The scoreboard takes optional fencer names and keeps results on the device

The Stage 1 spec (#1) put "Fencer names, clubs or profiles" and "Bout history, statistics and club mode" out of scope, and the glossary identified a fencer only as Red or Blue. The maintainer reversed both on 2026-12-03: the referee may name the two fencers (#47), and a finished bout's result is kept on the device to be looked up after the session (#103). The scoreboard stays a scoreboard for one bout and not a tournament system: names are optional, so #1's user story 47, "I want to be identified as Red or Blue, so that I do not have to enter a name before sparring", still holds, and the names and the results stay on the device, as the bout always has.

The names belong to the bout, not to the settings. They are stored with it, undo leaves them, and New bout clears them, because sparring partners change from bout to bout and a name left over would end up on the wrong result.

## Considered Options

- **Close the request as out of scope**: keeps #1 as written, but leaves the referee writing names and results on paper beside the scoreboard.
- **Names required before a bout**: every result would carry names, but sparring would wait for typing, against user story 47.
- **Names as part of the settings, remembered between bouts**: no typing for the same pair twice, but a name stays on the display, and on the next result, after the partners change.

## Consequences

- A fencer is Red or Blue, and by a name when the referee enters one (`GLOSSARY.md`). The point log keeps naming entries by colour.
- The stored bout gains the names, after the point log, so a bout saved by v1.7 or earlier is read back with no names.
- Names are personal data on the device. The privacy text stays true with names kept in the bout; #103 changes it, and the store listing, when results are kept.
- Clubs, profiles, a list of remembered names and declaring a winner stay out of scope.
