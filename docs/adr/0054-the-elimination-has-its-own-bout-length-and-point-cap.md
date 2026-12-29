# The elimination has its own bout length and point cap

A referee can want the elimination bouts longer than the pool bouts, or fought to a higher point cap. ADR 0016 fixed one bout length and one point cap for the whole tournament at its start, so the only way to change them was to end the tournament. The maintainer decided on 2026-12-28 that the elimination gets its own, and how they are stored (#388, [answer](https://github.com/iirorantanen/hema-scorepad/issues/388#issuecomment-8167105594), "As recommended", to the [triage notes](https://github.com/iirorantanen/hema-scorepad/issues/388#issuecomment-8113092471)). This supersedes that sentence of ADR 0016 for the bout length and the point cap of the elimination only.

**One bout length and one point cap for the whole elimination.** Before Start elimination, Elimination shows both, each with its switch and steps as in the settings, starting at the tournament's values. Start elimination fixes them for every elimination bout until End tournament. The ruleset, the doubles switch and simple mode stay those of Start tournament.

**The stored form.** The stored elimination has one line with the bout length, its switch, the point cap and its switch, in the words the stored settings begin with:

```
settings 180000000000 true 10 true
```

It comes after `format double` (ADR 0031), or in its place in a single elimination, and before the seeds. It is written only when one of the four differs from the tournament's, so an elimination under the tournament's values is stored exactly as before, and one stored without the line is under the tournament's values. A line that does not read, or that holds a value the settings do not allow, makes the text no tournament. The place departs from `CODING_STANDARDS.md`, which puts what a change adds at the end of the text: the maintainer chose it with the form.

**Not sent to spectators.** The tournament goes to spectators' devices as it is stored (ADR 0051), but without this line: the tournament view does not name the values, and a device of an earlier release would read no tournament from it.

**Values not yet started are not stored.** They last while the app runs, for the tournament they were chosen in, which the scoreboard tells by the tournament's mark (ADR 0025).

## Considered Options

- **One bout length and one point cap for the whole tournament, as before.** Refused: a referee who changes nothing gets the same bouts as before, and one who wants longer elimination bouts has a way to get them.
- **The line written for every elimination.** Refused: every stored elimination would change for nothing, and an older release would read none of them.
- **Values of their own for the final and the bronze match, or for each round.** Refused in triage: one pair covers the case with two rows, and a pair for the final can follow in a ticket of its own.
- **The values chosen kept for the next tournament, as "Format" is, or stored before Start elimination.** Refused in triage: they start at the tournament's own values, and nothing else chosen before Start elimination is stored.
- **A bout on the scoreboard that has not begun keeps the tournament's values at Start elimination, a plain bout during the elimination has them, or End tournament brings them back.** Refused in triage: a bout follows the settings, as with every change to them today, and the settings show the elimination's.
- **The question of Start elimination names the values only when they differ from the tournament's, or never.** Refused in triage: they cannot be changed after Start without ending the tournament.
- **The values named in the Tournament report or the tournament view.** Refused in triage: neither names the tournament's.
- **The rows above "Fencers going on", or named with "elimination" in them.** Refused in triage: who goes on and how comes first, and the settings and Elimination are never open together, so the settings' names are enough.
- **The note "Fixed for the elimination until the tournament ends." in the settings.** Refused in triage: "Fixed for the tournament until it ends." is still true.
- **A note in ADR 0016 in place of this record.** Refused in triage: every later release has to read the stored form.
- **A row for "Count up".** Refused in triage: a tournament does not fix it.

## Consequences

- A stored tournament can carry the `settings` line, which every later release must read.
- A release before this one reads a tournament with the line as none, and keeps the bout, the settings and the results. The maintainer accepted that: losing the tournament on an older release is better than fencing its elimination under the wrong values with nothing to say so. For v1.9 it is already so for every tournament with a role (ADR 0048).
