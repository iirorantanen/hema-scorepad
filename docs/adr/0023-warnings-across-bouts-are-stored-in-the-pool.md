# Warnings across bouts are stored in the pool

A custom ruleset can set a warning limit across bouts: a count of a fencer's warnings over the recorded bouts of their pool that count and the pool bout on the scoreboard, 1 to 9, at which the bout ends, lost by that fencer, who is disqualified, and the scoreboard asks whether to withdraw them (#217). The owner asked for it on 2026-12-08 ([comment on #211](https://github.com/iirorantanen/hema-scorepad/issues/211#issuecomment-7521761862)) and chose how the limit and each pool bout's warnings are stored and shared ([answer](https://github.com/iirorantanen/hema-scorepad/issues/217#issuecomment-7523109828), "As recommended" to the [triage notes](https://github.com/iirorantanen/hema-scorepad/issues/217#issuecomment-7522432964)). The stored ruleset and pool bind every later release, as ADR 0012, ADR 0015 and ADR 0022 do.

**The ruleset.** Two words follow the three of ADR 0022: the count and the switch, as `3 true`. They are written in the list of custom rulesets and in a bout, whose settings line holds them after the warning limit's. Text without them reads as off at 3. A release before them reads past the two words and keeps the ruleset without the limit across bouts.

**The shared ruleset.** A ruleset whose limit across bouts is switched on, or kept while off at a count other than 3, is shared with the version mark `HSR7`, holding every word as the ruleset is stored, the two words last. Every earlier release refuses it as needing a newer release. Every other ruleset is shared as before, under `HSR1` to `HSR6`, without the two words. This release reads `HSR1` to `HSR7`.

**The pool.** Where the pool's ruleset has the limit across bouts on and the bout was fenced with warnings on, a recorded bout's `score` line ends with the word `warnings:<red>,<blue>`, in ADR 0017's form, as in `score 5 4 2 red warnings:1,0`. Recording a bout again replaces its word, with its score. Every other pool is stored exactly as before. A fencer's count across bouts is worked out from these words each time, over the bouts that count in the pool table. A release before this change reads a pool with such a word as no pool. Neither pools nor warnings are in a release yet, so no released pool is affected.

## Considered Options

- **B: a running count per fencer**, on a line `warnings <name> <count>` that every warning given adds to. Refused: counting each recorded bout's warnings, as the pool table counts the scores, lets recording a bout again, deleting a score, withdrawing a fencer and returning them change the count with no rule of their own.
- **C: a ruleset with the limit across bouts shared under the mark it would have without it**, so earlier releases add it without the limit. Refused for the reason ADR 0015 gives: a dropped limit changes how a bout ends and who is disqualified, with nothing on the display to say so.

## Consequences

- A device that goes back to a release before the limit across bouts keeps its rulesets and bouts, without the limit; a ruleset it saves again has none. A pool holding a bout with warnings stored is no pool there.
- The pool does not store whether a bout lost by one fencer was lost at the warning limit or at the limit across bouts. Where the warning limit within the bout ended it, the bout order reads "disqualified" once the fencer's count across bouts reaches the limit across bouts.
- An elimination bout's warnings and its loss at a warning limit are stored in the same words on its `score` line in the stored tournament, as in `score 0 4 2 red warnings:1,0`, and the elimination's count is worked out from the pools' and the elimination's recorded bouts as the pool's is (#219). A tournament stored without them reads back as before.
- A later rule can add its words after the two, as these follow ADR 0022's.
