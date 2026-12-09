# Hit points are stored as a new way

A custom ruleset with hits can count hit points down, "Each hit takes hit points" (#112). The owner chose on 2026-12-07 what a release with hit points stores ([first answer](https://github.com/iirorantanen/hema-scorepad/issues/112#issuecomment-7495564154), [second answer](https://github.com/iirorantanen/hema-scorepad/issues/112#issuecomment-7497586796)). The stored ruleset and the stored result bind every later release, as ADR 0009 and ADR 0012 do.

**The ruleset.** A custom ruleset, in the list and in a bout's copy, is written in the words ADR 0012 gives it. The second word, the way of scoring hits, is `true` or `false` for "Each fencer's hit counts", and for a ruleset with hit points `hitpoints`. Release 1.8 and earlier read that word as `true` or `false` only, so they cannot read a ruleset with hit points, nor settings or a bout under one, and fall back as for any stored text they cannot read: the ruleset is left out, and a bout under it starts as a new bout with the default settings and no custom rulesets. The starting hit points are the point cap's stored value. Every ruleset without hit points is written in the words of release 1.8.

**The result.** The result of a bout with hit points keeps each fencer's hit points left where it keeps a score, and one more word, `hitpoints`, at the end of its line, after the fencers' names. Release 1.8 leaves the words at the end of a result's line unread, so it shows the numbers as scores; this release shows them followed by "hit points left". The result of any other bout is stored as on release 1.8.

**The shared ruleset.** A ruleset with hit points is shared with the version mark `HSR2`, which release 1.8 refuses as needing a newer release. Every ruleset without hit points or double rules keeps `HSR1`, so release 1.8 still adds it. `HSR2` is the mark the double rules (#111) took for rulesets release 1.8 cannot read either; no release has read `HSR2` without hit points, so one mark serves both.

## Considered Options

- **Release 1.8 reads a ruleset with hit points as "Each fencer's hit counts"**, with the hit points as its point cap. A referee who went back to an earlier release would then have a bout scored counting up, with nothing on the display to say so.
- **The result keeps the hit points left as the scores and nothing else.** Results would show them as scores, and a later release could not tell them from points once the ruleset is renamed or deleted.
- **The result keeps the hit points each fencer took from the other**, as a score that counts up. Results would then disagree with the display the referee saw at the end of the bout.
- **`HSR2` for every shared ruleset.** Release 1.8 would refuse rulesets it reads today.
- **`HSR1` with the new way word.** Release 1.8 would say "This is not a shared ruleset" in place of asking for a newer release.

## Consequences

- A device that goes back to release 1.8 loses its rulesets with hit points, as ADR 0012's fallback gives. Where the bout in progress is under one, release 1.8 cannot read its settings either, and starts with the default settings and no custom rulesets at all.
- A later release that adds another way of scoring hits can write its own word in the same place, with the same effect on releases before it.
- "Lower hit loses the difference" does so with `lowerloses`, shared as `HSR10` (ADR 0028).
