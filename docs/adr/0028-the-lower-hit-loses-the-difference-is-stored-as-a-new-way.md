# The lower hit loses the difference is stored as a new way

A custom ruleset with hits can score an exchange in a fourth way, "Lower hit loses the difference": when both fencers hit, the fencer with the lower hit loses the higher hit minus the lower, and the other gains nothing (#231). The owner chose on 2026-12-08 to build it ([comment on #227](https://github.com/iirorantanen/hema-scorepad/issues/227#issuecomment-7526715068)) and how it is stored and shared ("As recommended", [answer](https://github.com/iirorantanen/hema-scorepad/issues/231#issuecomment-7527455479) to the [triage notes](https://github.com/iirorantanen/hema-scorepad/issues/231#issuecomment-7527179837)). The stored ruleset binds every later release, as ADR 0012 and ADR 0015 do.

**The ruleset.** The second word of a stored custom ruleset, the way of scoring hits, is `lowerloses` for a ruleset of this way, as ADR 0015's consequences foresee. It is written in the list of custom rulesets and in a bout's settings line. A release before it reads that word as `true`, `false` or `hitpoints` only, so it cannot read the ruleset, nor settings or a bout under it, and falls back as for any stored text it cannot read: the ruleset is left out, and a bout or settings under it start new with the default settings and no custom rulesets, as release 1.8 does with hit points. Every ruleset of another way is written exactly as before. A stored bout under this way works out each exchange's entry again from the ruleset, the hits and the score before it, so the point log is stored as before.

**The shared ruleset.** A ruleset of this way is shared with the version mark `HSR10`, holding every word as the ruleset is stored, as `HSR9` does. Every earlier release refuses it with "This ruleset needs a newer release of HEMA Scorepad". Every other ruleset is shared exactly as before, under `HSR1` to `HSR9`. This release reads `HSR1` to `HSR10`.

## Considered Options

- **`false` in the way's place, with a word after the double rules for the new way.** A release before it would keep the ruleset, but score it as "Higher hit minus lower", with nothing on the display to say so. Refused for the reason ADR 0015 gives.
- **The ruleset shared under the mark it would have without this way.** An earlier release would add it as "Higher hit minus lower", or answer "This is not a shared ruleset" on the word it cannot read. Refused for the same reason.

## Consequences

- A device that goes back to a release before this change loses its rulesets of this way. Where the bout in progress is under one, that release cannot read its settings either, and starts with the default settings and no custom rulesets at all.
- A later release that adds another way of scoring hits can write its own word in the same place, and take the next version mark, with the same effect on releases before it.
