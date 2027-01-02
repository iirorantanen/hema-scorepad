# The scoreboard runs pools, then an elimination, on one device

ADR 0013 kept the scoreboard to a single pool and left out "elimination, seeding, more than one pool, registration, clubs, rankings across pools, export, and publishing results online". The maintainer asked on #159 for "a small but a full-featured tournament: Multiple pools, eliminations and finals", and on 2026-12-08 answered the triage questions "As recommended": build it, superseding that part of ADR 0013.

A **Tournament** is two to four pools run together on one phone, one bout at a time, as the pool is. The referee enters 6 to 32 names and chooses the count of pools; the scoreboard deals the fencers into Pool A, Pool B, … in snake order of entry, so a referee who enters the strongest first spreads them, and pool sizes differ by at most one. Each pool keeps its bout order and pool table as a single pool does. The **Ranking** orders every fencer across the pools by bouts won per bout fenced, then points scored minus received per bout fenced, then points scored per bout fenced, then entry order, since pools can differ in size by one. Once every pool bout is recorded, the top of the ranking go on to an elimination of 4, 8 or 16, seeded from the ranking, to a final and a bronze match. The ruleset, the bout length, the point cap and the doubles switch are fixed for the whole tournament at its start, as for a pool. The tournament is kept on the device until the referee ends it, as the pool is.

- ADR 0032 supersedes this order of the ranking: the ranking follows the tournament's table order, each count per bout fenced; under "Wins" it is the order above.
- ADR 0054 supersedes the bout length and the point cap fixed for the whole tournament: the elimination can have its own, fixed at Start elimination.
- ADR 0058 supersedes "a final and a bronze match" where the referee switches the bronze match off before Start elimination: the elimination then ends in a final alone.

What keeps the scoreboard apart from HEMA Scorecard and Hemagon still holds: it is fully mobile and needs no internet connection. A single pool stays as ADR 0013 describes it, and the tournament is free, not Deluxe (`GLOSSARY.md`).

## Considered Options

- **Keep ADR 0013 and close #159 as `wontfix`**: keeps the scoreboard small, but the maintainer wrote #159 after ADR 0013.
- **Pools only, with a ranking across them and no elimination**: less to build, but not the "eliminations and finals" #159 asks for.

## Consequences

- The work lands in three pieces: the pools and the ranking (#159), the elimination with the final and the bronze match (#166), and keeping the tournament on the device with the privacy text and the store listing naming it (#167). Until #167, a tournament of more than one pool lasts while the app runs, and the browser version does not reload onto a new release while one is open.
- What still stays out: registration, clubs, export and publishing results online, more than four pools or 32 fencers, and pools on several devices (#46).
- ADR 0025 supersedes "pools on several devices" above: a pool of a tournament can be handed to another scoreboard by text and run there (#208).
- #323 and #369 supersede "export" above, for a report the referee saves as a text file. Publishing results online stays out.
- Filling the name fields from a pasted list (#384) is not the "registration" kept out above, which means fencers signing up or a kept list of entrants: the list is stored nowhere, and only fills the fields the referee fills by hand. Nor is a list with ratings (#400): they order the names as they go into the fields, and are not kept.
