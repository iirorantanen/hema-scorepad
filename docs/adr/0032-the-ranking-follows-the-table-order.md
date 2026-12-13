# The ranking follows the table order

A pool's table follows a table order the referee chooses (ADR 0030, #241); a tournament's pools stayed under "Wins", and its ranking ordered every fencer by bouts won, then points scored minus received, then points scored, each per bout fenced (ADR 0016). The owner chose on 2026-12-08 that a tournament follows the chosen table order too, and what it stores ([answer](https://github.com/iirorantanen/hema-scorepad/issues/243#issuecomment-7531316463) to the [triage notes](https://github.com/iirorantanen/hema-scorepad/issues/243#issuecomment-7531185788)). The triage named this record 0027, the next free number then; later records took 0027 to 0031 first.

Start tournament fixes the chosen table order for every pool of the tournament, as it fixes the settings: each pool keeps its own copy, the same in every pool. Each pool table orders by it, as a single pool's does. The ranking orders by table points per bout fenced, then each "Then by" key in turn per bout fenced, "Nothing" skipped, then the order the names were entered; "Fewest received" and "Fewest losses" are points received and bouts lost per bout fenced, the fewest first. A fencer with no bout fenced counts 0 on each key, and the rows whose bouts do not count go last. Under "Wins", whose table points are the bouts won and whose keys are the difference and points scored, that is exactly ADR 0016's order, so a tournament under "Wins" ranks as before. Under a custom table order the ranking shows TP, the fencer's total table points, after B and before W. The elimination's seeds and the placings after the podium follow the ranking.

Each pool's text inside the tournament's carries its copy of the table order, as ADR 0030 stores it for a single pool: a line `order` with the table order's words. A tournament under "Wins" writes no such line, so its text is exactly as before. A stored tournament whose pools differ in table order is no tournament, as one whose pools differ in settings is, and one whose table order a release cannot read is no tournament, as any stored tournament a later release saved. A pool handed to another scoreboard (ADR 0025) carries its table order in its pool text.

No release holds tournaments yet, so no released text changes.

## Considered Options

- **The keys after table points as totals.** Pools can differ in size by one, so a fencer of the larger pool would have more points scored, more received and more losses for nothing they did; per bout keeps the fairness ADR 0016 chose it for.
- **A table order per pool.** The ranking compares fencers across pools by one order, so every pool takes the same one.
- **One copy in the tournament's own text, the pools inside it stored without one.** It adds a line a pool text does not have, and a pool handed to another scoreboard would then have to take the order from the tournament.
- **ADR 0016's order for the ranking, the table order for the pool tables only.** The elimination would be seeded against the pool tables the referee sees.
- **A stored tournament whose table order does not read taken under Wins.** It would rank and seed another way with nothing to say so.

## Consequences

- This supersedes ADR 0016's order of the ranking.
- Editing or deleting a custom table order changes no open tournament, and a browser tab that does not hold the tournament's custom table order still orders its pool tables and ranking by the pools' copy and lists it as chosen, without saving it.
- A table order key added later, such as doubles (#244), orders the ranking per bout fenced too. "Head to head", which compares fencers by their bouts against each other, counts per bout fenced among the fencers still level (ADR 0037).
