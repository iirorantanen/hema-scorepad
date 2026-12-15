# Coding standards

Read at review. Every rule here is a judgement call; a rule a script can decide belongs in an automated check instead. The rules come from the PRD in issue #1 (Modules, Testing Decisions).

## The bout module owns the rules

Rules for scoring, timing, saving the bout and giving signals live in the `bout` module, behind its Scoreboard. Reading stored text, the defaults and the lowest values are rules too. Code outside the module decides nothing about the bout: the Screen draws the bout the Scoreboard holds and turns taps into referee actions, the activity, and the desktop app's window, forward them with elapsed time and leaving the foreground and turn a press and a hold of a volume button or a Clicker key into referee actions, and an adapter only moves text to storage or a signal to vibration.

A text of two or more words that the browser version and the Screen of the Android app and the desktop app both show or speak comes from the bout module (ADR 0026). The check `scripts/ui-words.py` decides that for a text written as one string literal. It does not see a text a UI joins from pieces, as in `"Open the bout " + pair`: review holds such a text to the same rule.

## Tests state referee-visible behaviour

A test gives referee actions and elapsed time, plus leaving the foreground or a next launch where the rule is about one, then asserts on what a referee could observe: the score, the point log, the bout timer reading, whether the bout timer is running, and the signals given. Assertions go through the public bout state. Each rule that reads the score, the point log or the bout timer has a test where undo follows the action that triggers it.

## Stored text is read only when a release wrote it

Code that reads text an earlier build stored names the release tag that wrote that text, in a comment or in the commit message. `git tag --contains <commit>`, run on the commit that introduced the earlier form, decides whether a release wrote it. Text only an unreleased build wrote is not read.

A change to the stored text keeps reading every format a release wrote, and only adds to the end of a line or of the text, never changing or reordering what an earlier release wrote. Each released format has a test that reads its text, kept as a literal and named after the first release tag that wrote it.

## Domain concepts carry their glossary name

Code, tests, docs and commit messages name a domain concept with its term from `GLOSSARY.md`. A concept the glossary lacks gets its entry in the same change. Parts of the display and brand names count as concepts. A glossary entry and the code it names agree when the entry lands: the entry takes the name the code uses, or the code is renamed in the same change.

## The behaviour reference describes what the scoreboard does now

A change that adds a feature or alters behaviour a referee can see updates `docs/behaviour.md`, the behaviour reference, in the same change: it covers every shipped feature. The change updates `README.md` where it alters what the short list under "What it does", the walkthrough under "Refereeing a bout", Install, Browser version or Development says, and the Install and Development sections match the current steps. In the same way, it updates the manual, `manual.txt`, where it alters what the manual says.
