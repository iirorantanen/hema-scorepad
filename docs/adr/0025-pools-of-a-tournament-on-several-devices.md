# Pools of a tournament on several devices

ADR 0016 kept a tournament on one device and left "pools on several devices" out. The maintainer asked on #208 for two or more referees to run a tournament, and on 2026-12-08 answered the triage questions "As recommended" ([comment](https://github.com/iirorantanen/hema-scorepad/issues/208#issuecomment-7521092648), questions in the [triage notes](https://github.com/iirorantanen/hema-scorepad/issues/208#issuecomment-7521005618)): build it, superseding that line of ADR 0016, as a hand-off by text with the version mark `HSP1`.

A referee hands one pool of an open tournament to another scoreboard with Hand over, which shares the pool as a **Shared pool**: a text the other referee pastes into Add shared pool. The pool then runs there as a single pool does, under the settings it came with, and stays "With another scoreboard" on the first scoreboard until Take back. The elimination does not start while a pool is handed over, and stays on the scoreboard that started the tournament. Handing the pool's scores back is #212. The text goes only where the referee sends it: the scoreboard sends nothing by itself, as with a shared ruleset (ADR 0011, `privacy.txt`).

**The shared pool.** Two lines: `Pool B of a tournament, for HEMA Scorepad`, then the pool line, with words apart by spaces:

- the version mark `HSP1`;
- the pool's letter, `A` to `D`;
- the tournament's mark: six letters and digits drawn at random at Start tournament and kept with the tournament, as the first line of the stored tournament, `tournament 7QK2PX`. A tournament stored before the mark gets one when a pool of it is first handed over;
- the pool's stored text, in URL-safe Base64 (RFC 4648), as the stored pool writes it (ADR 0013, ADR 0017, ADR 0022, ADR 0023): the settings line, holding the copy of the ruleset, the bout length, the point cap and the doubles switch, with every other setting at its default and simple mode off; `-` for no bout on the scoreboard; the names in the order dealt, which give the bout order; each recorded score with who lost it at a warning limit and its warnings; and the withdrawals.

Base64 holds no space, line break or character a messenger changes, so the names, which can hold any of them, arrive as written. Every later release keeps reading the stored pool's text in each form a release wrote, so it keeps reading `HSP1`. A later release whose pool text this release could not read, such as one with a new line or a new built-in ruleset, writes it under the next version mark, `HSP2`, so this release asks for a newer release in place of calling it no shared pool. A reader takes the last line starting `HSP`, so the pool line alone reads as the whole text, and reads past doubled spaces, tabs and non-breaking spaces. A higher version mark is refused as needing a newer release. The Android app and the browser version write and read the same text.

**Stored.** A handed-over pool's stored text gains a last line `handed over`. An added shared pool is stored as a pool, with a last line `shared <letter> <mark> <settings>`, the settings being the referee's own from before Add, which End pool brings back for the ruleset, the bout length, the point cap and the doubles switch. A pool or tournament with neither is stored as before. Neither pools nor tournaments are in a release yet, so no released text is affected.

## Considered Options

- **A live Bluetooth LE link between scoreboards**, as the judges' link. Refused: it is in the Android app only, it would send the fencers' names over Bluetooth against ADR 0011, and it needs the location permission on Android 8 to 11. ADR 0050 supersedes this refusal: a scoreboard can join a tournament over Bluetooth LE and be given a pool, and the text stays.
- **Typing the other pools' scores in by hand** on the scoreboard that started the tournament. Refused: slow and open to typing errors, with no check that the scores belong to that pool.
- **The pool line in readable words**, as the shared ruleset's. Refused: a name can hold spaces, line breaks and characters a messenger changes, and every later form of the stored pool would need a new version mark.

## Consequences

- Any pool can be handed over, each to its own scoreboard, and the pools not handed over still run on the first.
- A handed-over pool's bouts neither open nor record there, and no fencer of it is withdrawn, returned or renamed, until Take back. ADR 0052 changes this for a pool that comes back over Bluetooth: its scores, names and withdrawals follow the joined scoreboard's while it is handed over, and once they are back it does not hold the elimination up.
- The ruleset of an added shared pool is a copy in the bout (ADR 0012). It is not added to the custom rulesets.
- The mark is there for #212, so a pool handed back finds its tournament.
- A pool handed back is matched by the tournament's mark, the pool's letter and its count of fencers, and its names come with it by place, so a name corrected on the other scoreboard comes back with the scores (#389).
