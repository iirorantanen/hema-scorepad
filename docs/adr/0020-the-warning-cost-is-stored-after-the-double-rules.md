# The warning cost is stored after the double rules

A custom ruleset can cost one point for each of a fencer's warnings from a set warning onwards (#180). The owner chose on 2026-12-08 how it is stored and shared ([answer](https://github.com/iirorantanen/hema-scorepad/issues/180#issuecomment-7521200949), option A of the [triage notes](https://github.com/iirorantanen/hema-scorepad/issues/180#issuecomment-7513190670)). The stored ruleset binds every later release, as ADR 0012 and ADR 0015 do.

**The ruleset.** Every custom ruleset is written with two more words, the warning from which a warning costs a point and its switch, after the double rules and after the exchange limit (ADR 0018) and the last-exchange time (ADR 0019) that followed them: in the list of custom rulesets and in the stored settings, which hold a bout's copy. In both they follow the last-exchange time, the last word the releases before them read. Text without them reads as the cost off at the 2nd. Releases before the warning cost leave the words unread, so they read the ruleset, the settings and the bout, and keep the ruleset with free warnings; a ruleset they write back loses the cost.

**The point log.** A warning that costs a point is today's `warning` entry, with the score after the cost. Whether it took a point is read again from the score of the entry before it, so the bout needs no new kind of entry, and a release before the cost reads the bout with the score it had.

**The shared ruleset.** A ruleset whose warning cost is switched on, or kept at another warning than the 2nd while off, is shared with the version mark `HSR4`, holding every word as the ruleset is stored: the double rules, the exchange limit, the last-exchange time and the two words. Every earlier release refuses it as needing a newer release. Every other ruleset keeps the mark it had before, `HSR1`, `HSR2` or `HSR3`, so the releases before the warning cost still add it. This release reads `HSR1` to `HSR4`.

## Considered Options

- **Share a ruleset with a cost under the mark it would have without it**, as ADR 0019 does for the last-exchange time, so earlier releases add it with free warnings. Refused: a dropped cost changes the score the referee expects from the ruleset, with nothing on the display to say so, which is the reason ADR 0015 refused to let earlier releases drop hit points. A dropped last-exchange time only moves when a signal comes.
- **A new kind of point log entry for a warning that costs a point.** A release before the cost would read no bout holding one, and lose the bout in progress.
- **The words directly after the double rules in the stored settings.** The releases before them read the simple mode switch there, would fail on a number, and lose the settings.

## Consequences

- A device that goes back to a release before the warning cost keeps its rulesets and bouts, with free warnings; a ruleset it saves again has no cost.
- A later rule that the releases before it can drop as safely can add its words after these, in the same way; one they cannot takes the next version mark.
- Each warning's own cost follows the two words, with the first of them written from the costs, and is shared as `HSR5` where the two words do not say it, as ADR 0021 records.
- The warning limit follows the costs, and is shared as `HSR6` where it is not off at 3 and losing the bout, as ADR 0022 records.
