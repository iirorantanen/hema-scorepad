# Head to head in the ranking

A table order's "Then by" can be "Head to head" (#298): in a pool table, among the fencers still level when the order reaches it, each counts their head-to-head wins, their recorded bouts that count against another fencer of that level group and won, and the most go first. Fencers of different pools never fenced each other, so ADR 0032's rule, every key per bout fenced, does not say what the key does in a tournament's ranking. The owner chose on 2026-12-13 ([answer](https://github.com/iirorantanen/hema-scorepad/issues/298#issuecomment-7673013858), "As recommended", option B of the [triage notes](https://github.com/iirorantanen/hema-scorepad/issues/298#issuecomment-7621672675)). The triage named this record 0034, a number another record took first.

In the ranking the key counts per bout fenced among the level group: among the fencers level on everything before the key, each per bout fenced, a fencer's value is their head-to-head wins against the others of that group divided by their bouts fenced against them. Those bouts are the recorded bouts that count, ties and bouts lost by both included, as the bouts fenced count them. A fencer who fenced none of the others counts 0. Once their bouts against each other are recorded, fencers of one pool therefore keep their pool table's order between them, and the elimination is seeded as the pool tables the referee sees, the reason ADR 0032 gave for the ranking following the table order.

The key stores nothing new: a table order's line names it as any key (ADR 0030), and it is worked out from the pool's recorded scores, the bouts lost by both and the bouts lost at the warning limit.

## Considered Options

- **The key skipped in the ranking, as "Nothing" is.** Two fencers of one pool level on every other key would then rank in the order the names were entered, which can be the reverse of their pool table.
- **Start tournament unavailable under a table order with the key.** It takes the key away from tournaments.

## Consequences

- A fencer who beat a level rival of their own pool ranks above a level fencer of another pool, who had no such bout.
- While a pool is fenced, its level fencers can have fenced different counts of bouts against each other, and the ranking, counting per bout, can then order two of them apart from their pool table, which counts the wins alone.
- A table order without the key, "Wins" among them, ranks exactly as before.
