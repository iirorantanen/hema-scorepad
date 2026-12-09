# Custom rulesets are copied into the bout

The referee can create, edit and delete custom rulesets (#62). The owner chose on 2026-12-06 what the scoreboard stores for them. Once a release has stored a custom ruleset, every later release must read it back, so the choice binds every later release, as ADR 0009 does for the fencers' names.

The custom rulesets are stored with the settings, in the text the device keeps for the bout, and are remembered between launches. A bout's settings, those of the bout in progress and those waiting for the next new bout, carry a copy of their ruleset: its name, its hit values, how hits become points, and its default bout length and point cap. Editing or deleting a ruleset therefore changes no bout in progress, and the change applies from the next new bout. A bout under a deleted or renamed ruleset keeps the name it started with, and its point log reads back whole, since an exchange is worked out again from its hits and the bout's copy. Deleting the chosen ruleset chooses Points only, with its defaults, by the usual rule for a ruleset choice: at once before the bout has begun, from the next new bout otherwise.

The built-in rulesets are still named by the word earlier releases wrote, so settings and bouts written by earlier releases read back as before. A custom ruleset is named `CUSTOM` in that place, and its words follow the last word an earlier release wrote, its name escaped into one word, so a later release can still add words to the end of the line.

## Considered Options

- **A bout names its ruleset only**, and reads the rules from the list of custom rulesets. Editing a ruleset would then change the bout in progress, which the settings of a bout must not do, and deleting it would leave that bout and its point log unreadable.

## Consequences

- A release before this one reads no bout stored on a device that holds any custom ruleset, also a bout under a built-in ruleset: the line of each custom ruleset is not an entry it knows. It starts a new bout, keeping the stored settings where they name a built-in ruleset, and the default settings otherwise.
- Two copies of the chosen custom ruleset are stored, in the list and in the settings. They differ only once the referee edits or deletes the ruleset during a bout.
- #45, sharing a custom ruleset with another device, can rely on every device having the built-in rulesets unchanged, and on a ruleset's name being unique on a device.
- Whether a custom ruleset's scores go below 0 is one more word at the end of its words, which earlier releases read past (ADR 0024).
- A custom ruleset's losing score is two more words after that one, which earlier releases read past (ADR 0027).
