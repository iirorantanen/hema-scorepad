# The scoreboard runs a single pool on one device

The Stage 1 spec (#1), `README.md` and `GLOSSARY.md` said "It is not a tournament system", and ADR 0009 gave as a reason for names and kept results that the scoreboard stays not a tournament system. The maintainer reversed that line on 2026-12-04 (#48): the referee can run one pool of three to eight named fencers on one phone. Each fencer fences each of the others once, in a bout order the scoreboard fixes when the pool starts; each bout opens on the scoreboard as a new bout with the two names (#47), and replacing a bout keeps its result as New bout does (#103); the referee records each bout's score into the pool; and the pool table totals the recorded scores. The distinctive feature, in the maintainer's words, is that it is fully mobile and needs no internet connection: the Android app has no internet permission, and the browser version opens with no network connection once it has been opened.

`README.md`, `GLOSSARY.md` and the store listing's full description now say: "It can also run a small tournament on one phone, with no internet connection: one pool of three to eight fencers."

The pool reuses the bout unchanged. Every bout of a pool is fenced under the settings of the pool's start: the pool keeps a copy of its ruleset, as a bout does (ADR 0012), with the bout length, the point cap and the doubles switch, and those settings cannot be changed until the pool ends. The scoreboard still never decides when a bout is over: the referee records the score, and recording again replaces it. Only the pool table counts wins, by the higher recorded score; the halves still declare no winner. A bout recorded after it ended at a custom ruleset's double limit counts as lost by both fencers, as the glossary's **Double limit** says such a bout ends.

## Considered Options

- **Keep "It is not a tournament system"**: keeps #1 as written, but leaves the referee running a club pool on paper beside the scoreboard.
- **A short elimination of 4 or 8 fencers, or a pool followed by an elimination**: needs seeding and byes, which a single pool does not.

## Consequences

- What stays out, so the scoreboard stays apart from HEMA Scorecard and Hemagon: elimination, seeding, more than one pool, registration, clubs, rankings across pools, export, and publishing results online. A pool runs on one device; #46 is a separate matter.
  - ADR 0016 supersedes this line in elimination, seeding, more than one pool and rankings across pools.
  - #323 and #369 supersede "export" above, for a report the referee saves as a text file. Publishing results online stays out.
- The pool lasts while the app runs. #107 keeps it on the device between launches and across the browser version's reload, with the privacy text and the store listing. Until then, the browser version does not reload onto a new release while a pool is open.
- The pool is free, not Deluxe (`GLOSSARY.md`).
