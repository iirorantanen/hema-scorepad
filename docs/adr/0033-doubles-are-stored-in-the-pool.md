# Doubles are stored in the pool

A table order can order a pool's table by "Fewest doubles", one of its "Then by" keys, and the pool table then shows each fencer's doubles in a column D (#244). A fencer's doubles are the sum of the doubles of their recorded bouts that count, a bout's one count of doubles added to both its fencers. The owner chose how a recorded bout's doubles are stored ([answer](https://github.com/iirorantanen/hema-scorepad/issues/244#issuecomment-7531329179), "As recommended" to the [triage notes](https://github.com/iirorantanen/hema-scorepad/issues/244#issuecomment-7531255671)). The ticket named this record ADR 0028, a number another record took first. The stored pool binds every later release, as ADR 0022 and ADR 0023 do.

**The pool.** Where the pool's table order has "Fewest doubles" among its "Then by" keys and its doubles switch was on, with simple mode off, at Start pool, a recorded bout's `score` line ends with the word `doubles:<n>`, the count Double showed when it was recorded, after any other word on that line, as in `score 1 1 0 lost warnings:0,0 doubles:3`. Recording a bout again replaces its word, with its score, and deleting the score drops it. Every other pool is stored exactly as before. A fencer's doubles are worked out from these words each time, over the bouts that count in the pool table. A release before this change reads a pool with such a word as no pool. Pools are not in a release yet, so no released pool is affected.

## Considered Options

- **B: every recorded bout of a pool with the doubles switch on stores its doubles**, under any table order. Refused: it stores what no table uses, and makes more pools unreadable by an earlier release. A later ticket that shows doubles under any table order can widen when the word is written.
- **C: a line of its own, `doubles <place> <n>`, per recorded bout.** Refused: it differs from the word in form only, and the warnings of ADR 0023 set the form of a word at the end of the `score` line.

## Consequences

- A device that goes back to a release before this change keeps its bout, settings, rulesets and results; a pool holding a bout with doubles stored is no pool there.
- A pool whose doubles switch was off, or that was in simple mode, at Start pool stores no doubles, and "Fewest doubles" orders no row above another there.
- An elimination bout's `score` line carries no doubles: a stored tournament whose elimination has one is no tournament.
- A tournament's ranking orders by "Fewest doubles" per bout fenced, from its pools' stored doubles, as ADR 0032 orders every key.
- A later rule can add its words after this one.
