# The scores of a joined scoreboard come back by themselves

A scoreboard that joined a tournament was given its pool over Bluetooth LE (ADR 0050), and its scores went back as text. The maintainer asked for them to come back by themselves (#368, [answer](https://github.com/iirorantanen/hema-scorepad/issues/368#issuecomment-7988212468)). When the elimination may start and what the privacy texts say are the maintainer's [answer](https://github.com/iirorantanen/hema-scorepad/issues/378#issuecomment-8167070125), "As recommended", to the [first triage notes](https://github.com/iirorantanen/hema-scorepad/issues/378#issuecomment-7989752125) of #378. The rest was settled in triage, there and in the [second notes](https://github.com/iirorantanen/hema-scorepad/issues/378#issuecomment-8167249196).

**What it supersedes.** ADR 0025 has the elimination wait while a pool is handed over, and no name or withdrawal of that pool change meanwhile. Both still hold for a pool handed over as text. ADR 0050 has the scores come back as text and nothing connect again by itself: the text stays beside the link, and a joined scoreboard, unlike a judge's or a spectator's device, now connects again.

**The whole pool, at each change.** The joined scoreboard sends what Hand back shares, the shared pool of ADR 0025, whole each time: `5 scores <sending> <part> <count>` and a part of at most 480 characters under it, a write each to `LINK_TOURNAMENT`. A sending is one state of the pool, and a change while it goes waits for the next sending. The host puts a pool together per device, from the parts of one sending in their order, and takes it only when it is whole, so a pool cut off or changed on its way never shows in part or as a mix. The scoreboard cannot know what the host kept, so after each connection it sends the pool again. "Scores sent" compares the pool as it is with the last one whose every part the host answered.

**Whose pool.** The host takes a pool only from the scoreboard that holds it: the one it was given to, or the first one accepted that brought it along. Any other scoreboard with that pool is told `5 no more`, and so is one whose pool was taken back or came back as text. A holder whose link is down gives way to a newly accepted scoreboard with the same pool, as an app that was closed asks under a new identifier.

**The hand-over lasts until Start elimination.** A pool that came back over the link stays handed over, so one scoreboard alone changes it, but it no longer holds the elimination up: with its bouts recorded there is nothing left to wait for. Start elimination ends its hand-over, and a correction that had not arrived by then does not count. That it came back is known in memory only, so after a launch a pool still handed over holds the elimination up until its scoreboard joins again.

**Connecting again.** A scoreboard the host accepted looks for it again without an end, in the foreground, while it judges, follows and films no other bout. It then writes `5 again` in place of `5 join`. Where the host holds no place for it, it answers `5 gone` and shows no request, so a scoreboard that was removed does not ask again by itself. `5 over` says that the tournament ended or its elimination started.

**With a pool open.** Join a tournament also shows on an added shared pool, which is how the scores come back after a launch, and for a pool given as text. The joining scoreboard first writes `5 which`, reads the tournament's mark, and sends its name, role and pool only where the mark is its pool's.

**Nothing new is stored.** The pool is stored on both sides as before, and who holds it is in memory only.

**`JUDGE_LINK_VERSION` stays 5.** Judges, spectators and filming devices are sent what they were. The texts of ADR 0050 this changes are in no release.

## Considered Options

- **Only what changed**, as one score. Smaller, but both sides would have to agree on what the host has, across drops, launches and two referees. The whole pool of eight fencers with long names is at most a few thousand characters.
- **The host reads the parts**, as the joined scoreboard does with the pool it is given. The host is the GATT server, which cannot read from a client.
- **The hand-over ends once every bout is back.** A correction on the joined scoreboard would then have nowhere to go, and both scoreboards could change the pool.
- **The link remembered over a launch.** Refused in triage: the pool and its scores come back after a launch as before, and joining again takes one acceptance.

## Consequences

- A joined scoreboard sends its pool, with the fencers' names, without a tap for each change. The privacy text, the store listing and the behaviour reference say so.
- While a joined scoreboard looks for its tournament, its phone scans over Bluetooth LE, in the foreground only.
- A scoreboard whose app was closed holds its old place as gone until Remove, beside its new one.
