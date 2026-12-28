# A role is stored with the pool

At many events the referee and the judges have no device: they announce each exchange, and a person at the table enters it. The maintainer decided that the person at the scoreboard has a named role in a pool or tournament, and that Referee and Table are two roles even where they do the same things (#368, [comment](https://github.com/iirorantanen/hema-scorepad/issues/368#issuecomment-7987924295)). The third role, where a role is chosen, and that it is stored and sent nowhere are the maintainer's [answer](https://github.com/iirorantanen/hema-scorepad/issues/368#issuecomment-7988212468), "As recommended", to the [triage notes](https://github.com/iirorantanen/hema-scorepad/issues/368#issuecomment-7988033145). The stored form binds every later release, as ADR 0022 and ADR 0023 do.

**The roles.** Referee, Table and Tournament manager, the last for a tournament only. The person at the scoreboard chooses one before Start pool, Start tournament or Add of a shared pool, which wait for it, and can change it until the pool or tournament ends. A role changes no control.

**The stored form.** A pool with a role ends with a line of its own, after every other line: `role referee` or `role table`. A tournament ends with one such line, `role referee`, `role table` or `role tournament_manager`, after its last pool or its elimination, and none of its pools has one. A pool or tournament with no such line, as v1.9 stored them, has no role: it reads "Your role: not chosen" and can be given one. A role a release does not know makes the pool or tournament none there, as any line it does not know does.

**Sent nowhere.** A shared pool, handed over or handed back, is written without the line, so v1.9 still reads it and its version mark stays `HSP1`. Judges and spectators are sent nothing of the role, and `JUDGE_LINK_VERSION` is unchanged. The Pool report, the Tournament report, the kept results and the shared point log do not name it. A judge's device words its line "Judging scoreboard 1234, run by Anna", which is true of every role. ADR 0050 supersedes "Sent nowhere" in one case: a scoreboard that joins a tournament sends its role to the scoreboard that hosts it.

## Considered Options

- **No role: the documents say that a table person operates the scoreboard as the referee does.** Recommended first, and replaced by the maintainer's comment.
- **Devices join the tournament over Bluetooth and pick a role there.** Not refused, but several pull requests: #375 holds it.
- **No Tournament manager: whoever starts the tournament is its referee or its table.** Refused: someone who hands every pool over and only collects the scores does neither.
- **A pool manager.** Refused in triage: one person runs a pool on one scoreboard, and Referee or Table already names them.
- **Fewer controls for some roles.** Refused in triage: nothing names a control that one of them should lose.
- **The role sent to judges and in the shared pool.** Refused: devices on v1.9 could then not judge that scoreboard or add its pools.
- **The role not stored, and asked again after each launch.** Refused: a tournament comes back after a launch with everything else it had.
- **Referee taken for a pool v1.9 stored, or the role asked before it can be used.** Refused in triage: a guess could be wrong, and an update should not stop a running event.
- **The roles always in view as a row in an open pool.** Refused in triage: the top of a tournament already has a row of choices, and the role seldom changes.
- **The role changed only before the elimination.** Refused in triage: the person at the scoreboard can change at any point.
- **The choice emptied after each pool.** Refused in triage: a second pool in the same session usually has the same person at the scoreboard.
- **A role asked for a pool handed back, for a plain bout, or of judges and spectators.** Refused in triage: the tournament has its role already, the choice belongs to a pool or tournament, and Judge a bout and Follow a bout already say what their devices are.
- **The role named in the reports, the kept results and the shared texts.** Refused in triage: it is sent nowhere.
- **"Refereed by", or the role itself, in the judge's line.** Refused in triage: the first is wrong at a table, and the second needs a new judge link version.

## Consequences

- A release before this one reads a pool or tournament with a role as none, and keeps the bout, settings, rulesets and results. The maintainer accepted that cost. Of the releases, this concerns v1.9 in the browser version: the Android app and the desktop app share no stored text with v1.9 (ADR 0046).
- A later release that adds a role to the list makes a pool or tournament with it unreadable to this one.
- A later line of a stored tournament goes after the role line, so reading the role can then no longer look at the last line alone.
