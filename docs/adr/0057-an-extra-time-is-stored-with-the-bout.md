# An extra time is stored with the bout

An elimination bout needs a winner (#166). One that ran out of time on equal scores could only be cleared and fenced again, or given time with "+5" twelve times over. The maintainer decided on 2026-12-29 that the referee can start an extra time instead, and how it is stored (#404, [answer](https://github.com/iirorantanen/hema-scorepad/issues/404#issuecomment-8175054649), "As recommended", to the [triage notes](https://github.com/iirorantanen/hema-scorepad/issues/404#issuecomment-8174571352)).

**The rule.** Once the bout timer of an elimination bout has run out on equal scores, and no limit has ended the bout, the referee can start an extra time of 1:00. The score and the point log go on. The first point, exchange, deduction or warning that costs points made in it that leaves the scores unequal ends the bout. One that runs out on equal scores can be followed by another. Undo does not take the extra time back, as it never changes the bout timer: an entry made after an undo past its start counts as made in it.

**The stored form.** The third line of the stored bout, which holds the bout timer's time remaining, "Last exchange" and the side arrangement, gains a fourth word, only in a bout with an extra time. It holds the number of entries in the point log when each extra time started, separated by commas:

```
40000000000 false false 12
40000000000 false false 12,18
```

After an undo past the start of an extra time, the number is that of the entries left. A bout without an extra time is stored exactly as before.

**Not sent to followers.** The judge link keeps its form and its version. Judges', spectators' and filming devices show the scoreboard's reading without the line "Extra time". With "Count up" such a device takes the time remaining from the bout length, so the scoreboard sends the time remaining that gives its own reading there.

## Considered Options

- **A line of its own among the point log's entries, where the extra time started.** Refused by the maintainer: v1.7 to v1.9 read no bout at all from a text with such a line, and the score is lost.
- **Not building it.** Refused by the maintainer: every elimination bout needs a winner, and a referee who does not use an extra time sees one more control and no other change.
- **A length the referee chooses, or an extra time fenced to its end whatever the score.** Refused in triage: a fixed length needs no setting and nothing more stored, and a choice can follow in a ticket of its own.
- **An extra time after a limit has ended the bout, or with the bout timer off.** Refused in triage: going on past a limit would need a rule for each of them, and a bout with no time has none to run out.
- **An extra time for a pool bout or a plain bout.** Refused in triage: those can end in a tie, and nothing waits for their winner.

## Consequences

- A stored bout can carry the fourth word, which every later release must read.
- v1.7 to v1.9 leave the word unread. A device that goes back to one of them keeps the bout, its score and its point log, but not that it is in an extra time.
