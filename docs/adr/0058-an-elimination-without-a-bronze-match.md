# An elimination without a bronze match

Every single elimination had a bronze match, and its placings showed only once both the final and the bronze match were recorded. An elimination bout is recorded only with a winner, so an event that does not fence the bronze match got its placings only by recording a made-up score. The maintainer decided on 2027-01-01 that the referee can switch the bronze match off, and how that is stored (#408, [answer](https://github.com/iirorantanen/hema-scorepad/issues/408#issuecomment-8291257156), "As recommended", to the [triage notes](https://github.com/iirorantanen/hema-scorepad/issues/408#issuecomment-8246208386)). This supersedes "a final and a bronze match" of ADR 0016 only where the referee switches it off.

**The choice.** Before Start elimination, Elimination shows a switch "Bronze match" under "Format", on at first. Start elimination fixes it until End tournament. Without a bronze match the semifinals lead straight to the final, the placings show once the final is recorded, and both losers of the semifinals are third, in seed order, with the next fencer fifth. A double elimination has no bronze match (ADR 0031), so with "Double" the switch does not show and changes nothing.

**The stored form.** The stored elimination has one line more:

```
format single no-bronze
```

It stands where a double elimination has `format double` (ADR 0031): after the line of the bout on the scoreboard, and before the `settings` line of ADR 0054 where there is one. It is written only for a single elimination without a bronze match, so one with a bronze match, and a double elimination, are stored exactly as before, and one stored without a `format` line has a bronze match. The bouts' places have no gap: the final's place is the one after the last semifinal's, and its score is stored under it.

The place departs from `CODING_STANDARDS.md`, which puts what a change adds at the end of a line or of the text. The maintainer chose it with the form: the line says what the elimination's format is, as `format double` does, and a reader needs it before the scores, whose places depend on it.

**Sent to spectators.** The tournament goes to spectators' devices with this line, unlike the `settings` line, as the tournament view has to leave the match out. The version of the judge link does not change.

## Considered Options

- **A bronze match in every single elimination, as before.** Refused by the maintainer: an event without one gets no placings but by a made-up score, and a referee who changes nothing sees one more switch and the same elimination.
- **A line in every elimination, with a bronze match or without.** Refused by the maintainer: every stored elimination would change for nothing, and an older release would read none of them.
- **Third and fourth place in seed order.** Refused in triage: no bout has decided between the two.
- **A third choice under "Format".** Refused in triage: "Format" says when a fencer goes out, and that does not change.
- **The switch last, above Start elimination, or with "Double" dimmed or without effect.** Refused in triage: it belongs to the format, and a double elimination has no bronze match to switch off.
- **The switch on again at each tournament.** Refused in triage: "Fencers going on" and "Format" last while the app runs, and this has no value of the tournament's own to go back to.
- **The question of Start elimination always names the choice, or never does.** Refused in triage: it cannot be changed after Start, and the question names "Double" and not "Single" in the same way.
- **A line in the tournament view that says there is no bronze match.** Refused in triage: the placings show it.
- **A way to drop the bronze match after Start elimination.** Refused in triage: the choice is fixed at Start elimination.

## Consequences

- A stored tournament can carry `format single no-bronze`, which every later release must read.
- A release before this one, v1.10 included, reads such a tournament as none, and keeps the bout, the settings and the results. A spectator's device on such a release shows the bout alone. The maintainer accepted that.
- Two fencers can share a place in the placings, so a row's place is no longer its position in the list.
