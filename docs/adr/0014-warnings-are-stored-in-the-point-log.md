# Warnings are stored in the point log

The referee can record a warning for a fencer (#80). The owner chose on 2026-12-07 that warnings are saved with the bout. Once a release has stored a warning, every later release must read it back, so the choice binds every later release, as ADR 0009 and ADR 0012 do.

The saved bout holds each warning as an entry of its point log, in the text the device keeps for the bout: the fencer, the bout timer reading and the score, as an awarded point is written, followed by the word `warning`, where a deduction has `deduction`. A fencer's count of warnings is worked out from the point log, so undo, New bout and a bout brought back after an interruption need no rule of their own. The settings hold the warnings switch as the word after the theme, the last word v1.8 wrote, so v1.8 leaves it unread.

Settings saved by v1.8 or earlier read back with warnings off, and a bout saved by v1.8 or earlier reads back with no warnings.

## Considered Options

- **Warnings not saved**, lost when the app is closed. A bout brings back everything else on its display after an interruption, so a referee would lose the warnings in the middle of a bout without being told.

## Consequences

- v1.8 and earlier read no bout holding a warning: its entry is not one they know. They start with an empty point log and keep the stored settings, by the existing rule for a bout they cannot read.
- A result from a bout with warnings on keeps each fencer's count of warnings, stored as ADR 0017 records.
- The warnings switch is not part of a custom ruleset or a shared ruleset.
- A custom ruleset's warning cost is part of the ruleset, stored after its other words and shared under its own version mark, as ADR 0020 records; a warning that costs a point stays a `warning` entry, with the score after the cost.
