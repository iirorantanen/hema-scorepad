# Each warning has its own cost

A custom ruleset sets its own cost for a fencer's 1st, 2nd and 3rd warning and for each warning after, from 0 to 9 points, or hit points under hit points (#210). Before it, a ruleset cost one point for each warning from a set warning onwards, stored as ADR 0020 records. The owner chose on 2026-12-08 how the costs are stored and shared ([answer](https://github.com/iirorantanen/hema-scorepad/issues/210#issuecomment-7521785100), option A of the [triage notes](https://github.com/iirorantanen/hema-scorepad/issues/210#issuecomment-7521556268)). The stored ruleset binds every later release, as ADR 0012 and ADR 0015 do.

**The ruleset.** ADR 0020's two words stay, and four more words follow them: the costs of the 1st, 2nd and 3rd warning and of each warning after, in the list of custom rulesets and in the stored settings, which hold a bout's copy. The switch keeps its word. The number word is written from the costs: the first warning that costs anything, or the 2nd where none does. A release with only ADR 0020's words reads the number from the 1st to the 3rd, so a ruleset whose first cost is the 4th is written with the 3rd, the nearest it reads. Such a release reads past the four words and scores the ruleset as one point from that warning onwards. Text without the four words reads as ADR 0020's costs: free before its warning and one point from it on. Words a later release adds after the four are read past.

**The point log.** A warning that costs points is ADR 0020's `warning` entry, with the score after the cost. What it took is read again as the fall in the score from the entry before it, so the bout needs no new kind of entry, and a release with only ADR 0020's cost reads the bout with the score it had.

**The shared ruleset.** A ruleset whose costs differ from what ADR 0020's two words alone say, switched on or kept while off, is shared with the version mark `HSR5`, holding every word as the ruleset is stored, the four costs last. Every earlier release refuses it as needing a newer release. Every other ruleset is shared as before, under `HSR1` to `HSR4`, without the four words. This release reads `HSR1` to `HSR5`.

## Considered Options

- **B: the four costs replace ADR 0020's two words.** Warnings are in no release yet, so only test builds wrote the two words. Refused: a release with only ADR 0020's cost would fail to read a ruleset with costs and drop it, where option A leaves it a ruleset it scores as near as it can.
- **C: as A, but a ruleset with costs shared under `HSR4`**, so a release with only ADR 0020's cost adds it as one point from the first warning that costs. Refused for the reason ADR 0015 and ADR 0020 give: a dropped cost changes the score the referee expects from the ruleset, with nothing on the display to say so.

## Consequences

- A device that goes back to a release with only ADR 0020's cost keeps its rulesets and bouts; a ruleset with costs scores there as its two words say, one point from the warning written, and one it saves again loses the costs. Where that word is not a warning that costs here, the scores differ: a ruleset switched on with every cost Free costs one point from the 2nd warning there, and one whose first cost is the 4th warning one point from the 3rd.
- A later rule can add its words after the four, as these follow ADR 0020's.
