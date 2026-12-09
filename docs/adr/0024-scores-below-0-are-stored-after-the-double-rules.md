# Scores below 0 are stored after the double rules

A custom ruleset can let scores go below 0: with its switch "Scores go below 0" on, a deduction at 0 takes the score to −1, and a warning that costs points takes it as far below 0 as its cost (#227). EHMS Open scores this way. The owner chose on 2026-12-08 to build it as a switch in a custom ruleset, and how it is stored and shared ([answer](https://github.com/iirorantanen/hema-scorepad/issues/227#issuecomment-7526715068), "As recommended" to the [triage notes](https://github.com/iirorantanen/hema-scorepad/issues/227#issuecomment-7526592017)). The stored ruleset binds every later release, as ADR 0012, ADR 0015 and ADR 0023 do.

**The ruleset.** One word follows the words of the double rules and of every rule stored after them, the two of ADR 0023 last before it: `true` or `false`. It is written in the list of custom rulesets and in a bout, whose settings line holds it after the warning limit across bouts. Text without it reads as `false`, a ruleset that stops at 0. A release before it reads past the word and keeps the ruleset as one that stops at 0. A ruleset with hit points never has the switch on: hit points stop at 0, which ends the bout.

**The shared ruleset.** A ruleset with the switch on is shared with the version mark `HSR8`, holding every word as the ruleset is stored, the switch last. Every earlier release refuses it with "This ruleset needs a newer release of HEMA Scorepad". Every ruleset with the switch off is shared exactly as before, under `HSR1` to `HSR7`, without the word. This release reads `HSR1` to `HSR8`.

**Scores.** A bout, a kept result and a pool or tournament store a score below 0 as its number, `-2`, where they stored a score before. Every release reads it with the same conversion, so an earlier release shows it as it is.

## Considered Options

- **B: a ruleset with the switch on shared under the mark it would have without it**, so earlier releases add it as one that stops at 0. Refused for the reason ADR 0015 gives: a dropped rule changes the score the referee expects, with nothing on the display to say so.
- **C: a setting of its own beside the point cap**, outside the ruleset. Refused: a ruleset is the rules a bout is scored by, and as part of it the switch is copied into the bout (ADR 0012), fixed for a pool and shared with the ruleset.

## Consequences

- A device that goes back to a release before this change keeps its rulesets, as rulesets that stop at 0; a ruleset it saves again has the switch off.
- A later rule can add its words after this one, as it follows ADR 0023's.
