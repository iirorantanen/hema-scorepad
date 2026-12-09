# The losing score is stored after scores below 0

A custom ruleset whose scores go below 0 (ADR 0024) can set a losing score: with its switch "A fencer loses at" on, the bout ends once an entry takes a fencer's score to that score, from −1 to −9, or below it (#230). The owner chose on 2026-12-08 to build it, its range from −1 to −9, and how it is stored and shared ([answer](https://github.com/iirorantanen/hema-scorepad/issues/227#issuecomment-7526715068), "As recommended" to the [triage notes](https://github.com/iirorantanen/hema-scorepad/issues/227#issuecomment-7526592017)). The stored ruleset binds every later release, as ADR 0012, ADR 0015 and ADR 0024 do.

**The ruleset.** Two words follow the word of ADR 0024: the losing score, as `-3`, then its switch, `true` or `false`. They are written in the list of custom rulesets and in a bout, whose settings line holds them after whether scores go below 0. Text without them reads as the losing score off at −3. A release before them reads past the words and keeps the ruleset with no losing score. A ruleset whose scores stop at 0 never has the switch on, though it keeps the value.

**The shared ruleset.** A ruleset with the losing score switched on, or kept off at a value other than −3, is shared with the version mark `HSR9`, holding every word as the ruleset is stored, the losing score last. Every earlier release refuses it with "This ruleset needs a newer release of HEMA Scorepad". Every other ruleset is shared exactly as before, under `HSR1` to `HSR8`, without the words. This release reads `HSR1` to `HSR9`.

## Considered Options

- **B: a ruleset with the losing score on shared under the mark it would have without it**, so earlier releases add it with no losing score. Refused for the reason ADR 0015 gives: a dropped losing score changes how the bout ends, with nothing on the display to say so.

## Consequences

- A device that goes back to a release before this change keeps its rulesets, with no losing score; a ruleset it saves again has it off at −3.
- A later rule can add its words after these, as they follow ADR 0024's.
