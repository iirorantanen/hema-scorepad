# The last-exchange time is stored after the double rules

A custom ruleset sets when the last exchange is called: 10, 15 or 20 seconds before the end of the bout (#177). The owner chose on 2026-12-08 how it is stored and shared ([answer](https://github.com/iirorantanen/hema-scorepad/issues/177#issuecomment-7501988236)). The stored ruleset binds every later release, as ADR 0012, ADR 0015 and ADR 0018 do.

**The ruleset.** Every custom ruleset is written with one more word, the time in whole seconds, after its double rules and the exchange limit's two words (ADR 0018): in the list of custom rulesets and in the stored settings, which hold a bout's copy and a pool's. Text without the word reads as ten seconds. Releases before the time leave the word unread, so they read the ruleset, the settings, the bout and the pool, and keep the ruleset with the last exchange at ten seconds; a ruleset they write back loses the time.

**The shared ruleset.** A ruleset at ten seconds is shared exactly as before. A ruleset with another time keeps the mark it would have without the time, and the time is the last word:

- `HSR1`, for a ruleset without hit points whose double gives no points and that has no double limit: its 7 words, then the double rules at "0 3 false", then the time.
- `HSR2`: its words, then the time.
- `HSR3`: its words, the exchange limit's last, then the time.

Every released version that reads the mark adds the ruleset, at ten seconds. Release 1.8, the only one released before the time, reads the first 7 words of `HSR1` and leaves the rest unread, so `HSR1` still reaches it, as ADR 0015 asks. The test builds of `development` made between ADR 0015 and this change read the name up to a fixed number of last words, and refuse a timed `HSR2` or `HSR3` or name a timed `HSR1` wrongly; no release holds that reader. In `HSR2` and `HSR3` the time is a number after the true or false that ends the line without it. In `HSR1` it is a number after the double rules at "0 3 false", the only ones `HSR1` holds, so a name ending in a number, written with non-breaking spaces, is not taken for it unless it ends in those three words and a number.

**Why a dropped time is accepted here, when ADR 0015 refused it for hit points.** A release that drops the time only moves when the signal comes, to ten seconds: the referee still calls the last exchange, and every score stays right. A release that read hit points as another way would have scored the bout wrongly, with nothing on the display to say so.

## Considered Options

- **A new mark, `HSR4`, for a ruleset with another time.** Every earlier release would refuse a ruleset it can read with nothing worse than the signal at ten seconds.
- **`HSR1` with the time directly after the 7 words.** v1.8 reads it the same, but the time would sit at another place than in every other form.

## Consequences

- A device that goes back to a release before the time keeps its rulesets, bouts and pools, with the last exchange at ten seconds; a ruleset it saves again has ten seconds.
- A later rule that adds words to a shared ruleset without a new mark has to be told apart from the name, as the time is.
