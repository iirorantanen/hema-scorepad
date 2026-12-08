# The exchange limit is stored after the double rules

A custom ruleset with hits can end the bout after a number of exchanges, the exchange limit (#175). The owner chose on 2026-12-08 how it is stored and shared ([answer](https://github.com/iirorantanen/hema-scorepad/issues/175#issuecomment-7502011028)). The stored ruleset binds every later release, as ADR 0012 and ADR 0015 do.

**The ruleset.** Every custom ruleset is written with two more words, the exchange limit and its switch, after the words ADR 0012 and the double rules (#111) give it: in the list of custom rulesets and in the stored settings, which hold a bout's copy. In the list they follow the double rules directly. In the stored settings they follow the count-up switch, the last word the releases before them read, as each word added to the settings has followed the last one read before it. Text without them reads as the limit off at 10. Releases before the exchange limit leave the words unread, so they read the ruleset, the settings and the bout, and keep the ruleset with no exchange limit; a ruleset they write back loses it.

**The shared ruleset.** A ruleset whose exchange limit is switched on, or kept at a value other than 10 while off, is shared with the version mark `HSR3`, its double rules and then the two words. Every earlier release refuses it as needing a newer release. Every other ruleset keeps the mark it had before, `HSR1` or `HSR2`, so the releases before the exchange limit still add it. This release reads `HSR1`, `HSR2` and `HSR3`.

**Why a dropped limit is accepted here, when ADR 0015 refused it for hit points.** A release that drops the exchange limit only leaves the bout to be stopped by hand: the referee sees the bout run on and stops it, and every score stays right. A release that read hit points as another way would have scored the bout wrongly, with nothing on the display to say so.

## Considered Options

- **A form earlier releases cannot read**, as ADR 0015 writes `hitpoints`. A device that goes back a release would lose every ruleset with an exchange limit, and where the bout in progress is under one, all its custom rulesets and settings.
- **The words directly after the double rules in the stored settings too.** The releases before them read the simple mode switch there, would fail on a number, and lose the settings.
- **`HSR3` for every shared ruleset.** Earlier releases would refuse rulesets they read today.

## Consequences

- A device that goes back to a release before the exchange limit keeps its rulesets and bouts, without the exchange limit; a ruleset it saves again has none.
- A later rule that the releases before it can drop as safely can add its words after these, in the same way.
