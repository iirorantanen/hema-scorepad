# Words both versions share come from the bout module

The screen is written twice (ADR 0002), and each feature landed with its words written twice too: in the Android `Screen`, and in the browser version's `Screen` or its page, `index.html`. Ten tickets from 2026-12-05 to 2026-12-09 each moved one group of such words into the bout module (#132, #135, #161, #176, #207, #221, #224, and #228, #259 and #270 open), and each triage drew the line between the bout module's words and a UI's own words again, not always in the same place: #224 moved a question's screen reader names, #228 kept in each UI the words it speaks around a text of the bout module. On 2026-12-09, 125 texts were still written by more than one of the Android UI, the browser UI and the bout module. The owner set the line that day.

**The rule.** A text of two or more words that both the Android app and the browser version show, or speak through a screen reader, comes from the bout module, and neither UI writes it. This holds for a fixed label such as "Hand over" as for a text built from the bout, and for the words a UI speaks around a value, such as "Record the score of ‹pair›", which the bout module gives with the pair passed in. Such a text lives in the bout module beside what it names.

**What stays in a UI.** A label of one word, such as "Undo" or "Swap", also with a value beside it, as in "Pool A" or "Double 2": a value the text is built around is no word. A text only one version has, such as the Android app's texts for the volume buttons.

**The page.** `index.html` keeps the element of such a text with no words in it, and the browser version's `Screen` fills it when the script starts. Until then the element is blank.

**Tests.** A text built from an argument or a condition has a bout-module test, which the measure of the bout tests already demands. A fixed label has none: its test would be the same words written a second time.

**The check.** `scripts/ui-words.py`, run by `./gradlew check`, fails when more than one of the Android UI, the browser UI and the bout module writes the same text of two or more words. `scripts/ui-words-baseline.txt` lists the 125 texts of 2026-12-09, and only shrinks. The check decides the rule for a text written as one string literal. `CODING_STANDARDS.md`, which holds judgement calls, states the part the check cannot see: a text a UI joins from pieces.

## Considered Options

- **Only words that depend on the bout move, and fixed labels stay written twice.** Refused: no script can decide what depends on the bout, so each triage would keep drawing the line, which is what produced a ticket per group of words.
- **Nothing more moves.** No text had drifted between the versions by 2026-12-09, so the move guards against a risk and repairs no fault. Refused: every feature adds words to both UIs, and nothing but a reader comparing two files would notice the first drift.
- **A shared module of its own for the words.** Refused: the bout module is the only code both versions share, and a second one costs build configuration for no gain.
- **Building `index.html` from the bout module's words at build time**, so the page is never blank. Refused: the scoreboard does nothing before its script runs, and the browser version's `Screen` already fills the texts that depend on the bout.

## Consequences

- The bout module holds labels that are no bout rule, such as "Close the results".
- A label of one word can still differ between the versions, and no check compares those.
- The check compares whole string literals. A text one UI joins from pieces, as in `"Open the bout " + pair`, passes it, and is left to review.
