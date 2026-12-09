# The warning limit is stored after the warning cost

A custom ruleset can set a warning limit: a count of a fencer's warnings in a bout, 1 to 9, at which the bout ends, lost by that fencer, who either only loses the bout or is disqualified, and in a pool the scoreboard then asks whether to withdraw them (#211). The owner chose on 2026-12-08 how the limit and a pool bout it ended are stored and shared ([answer](https://github.com/iirorantanen/hema-scorepad/issues/211#issuecomment-7521761862), "2: A" to the [triage notes](https://github.com/iirorantanen/hema-scorepad/issues/211#issuecomment-7521667566)). The stored ruleset binds every later release, as ADR 0012 and ADR 0015 do.

**The ruleset.** Three words follow the four costs of ADR 0021: the count, the switch, and whether the limit disqualifies, as `3 true false`. They are written in the list of custom rulesets and in a bout, whose settings line holds them after the clicker switch, the last word the builds before them read. Text without them reads as no limit, at 3, losing the bout. A release before them reads past the three words and keeps the ruleset with no limit.

**The shared ruleset.** A ruleset whose limit is switched on, or kept while off at a count other than 3 or disqualifying, is shared with the version mark `HSR6`, holding every word as the ruleset is stored, the three words last. Every earlier release refuses it as needing a newer release. Every other ruleset is shared as before, under `HSR1` to `HSR5`, without the three words. This release reads `HSR1` to `HSR6`.

**The pool.** A pool bout recorded after one fencer reached the warning limit is stored as its `score` line with ` red` or ` blue` added for the fencer who lost it, as ` lost` is added for a bout lost by both. The pool's copy of its ruleset says whether that fencer was disqualified, so nothing more is stored. A release before this change reads a pool with such a line as no pool. Neither pools nor warnings are in a release yet, so no released pool is affected.

## Considered Options

- **B: a ruleset with a limit shared under the mark it would have without it**, so earlier releases add it with no limit. Refused for the reason ADR 0015 gives: a dropped limit changes how a bout ends and how the pool counts it, with nothing on the display to say so.
- **C: the choice stored in the switch word, with three values.** Refused: the choice would not keep while the switch is off, as the ruleset editor shows it.

## Consequences

- A device that goes back to a release before the warning limit keeps its rulesets and bouts, with no limit; a ruleset it saves again has none. A pool holding a bout lost by one fencer at the limit is no pool there.
- A later rule can add its words after the three, as these follow ADR 0021's. The warning limit across bouts does, and stores each pool bout's warnings (ADR 0023).
