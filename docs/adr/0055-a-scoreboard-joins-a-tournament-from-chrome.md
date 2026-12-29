# A scoreboard joins a tournament from Chrome

Scoreboards join a tournament over Bluetooth and send their pool's scores back by themselves, but only the Android app could join (ADR 0050, ADR 0052). The browser version already judges (ADR 0039) and follows (ADR 0040) from Chrome. With #379 it joins a tournament too, hosted by the Android app or by the desktop app on Linux. What the referee sees was settled in triage of #379, in the [first notes](https://github.com/iirorantanen/hema-scorepad/issues/379#issuecomment-7989833859) and the [second notes](https://github.com/iirorantanen/hema-scorepad/issues/379#issuecomment-8167320286).

**The same link.** The page writes and reads what the Android app does, through Web Bluetooth, with no new library, and the host cannot tell the two apart. The bout module holds the rules of the joining side, so both follow one copy: the pool's way here and back (`PoolReads`), and what the host tells a joined scoreboard (`JoinedTournament`). `JUDGE_LINK_VERSION` stays 5. In Chrome a read also fires the event of a notification, so the page tells the two apart as it does for a bout.

**Join is a step of its own.** Chrome's chooser cannot be relied on to show a scoreboard's number, so the page connects to the device picked, reads its number, and shows "Scoreboard 4821" with Join and Choose again. Nothing is written to a scoreboard before Join: no name, no role and no pool reaches one the referee did not mean. Closing Join a tournament or hiding the page before Join drops the link and keeps the number beside Join, which connects again.

**Connecting again by itself.** Chrome lets a page connect again, without the chooser and without a tap, to a device its user picked. So once accepted, the page tries for as long as it shows and neither judges, follows nor films: each attempt has ten seconds, and the next follows a second later. A hidden page drops the link, as a judge's does, and tries again once it shows.

**Choose again beside Join again.** An Android scoreboard's Bluetooth address changes, and whether Chrome then still finds the device picked is untried (ADR 0040). Where it does not, Join again does not either, and only a new pick reaches the scoreboard. The page cannot tell that from a scoreboard that is away, so Choose again shows from the first moment: the same scoreboard, by its number, gets the same identifier and so its place, with no new acceptance, and another one gets a new identifier and a new code. Closing the chooser changes nothing, and the page goes on trying.

**Nothing is stored.** The device, the identifier, the number and the role sent are in memory only. The pool is stored as any added shared pool. After a reload the pool is there without a link, and Join a tournament joins with it under a new acceptance. So the page does not reload onto a new release from Join until Leave, also while disconnected.

## Considered Options

- **Joining at once after the pick**, as Judge a bout does. Refused in triage: the name, the role and, with a pool, its fencers' names would go to a scoreboard whose number nobody has read.
- **A new acceptance after every pick.** Refused in triage: Chrome may need the pick only because the scoreboard's address changed, and it is still the same table.
- **Keeping the link while the page is hidden.** Refused in triage: the Android app drops it too, and no bout is scored on a hidden page.
- **Storing the link over a reload.** Refused in triage: no link is stored (ADR 0039, ADR 0040), and the Android app does the same after it is closed.

## Consequences

- The names of a pool's fencers go from the page over Bluetooth to the scoreboard that hosts the tournament and nowhere else. The privacy text and the store listing already say so of a scoreboard that joins.
- The browser version still hosts nothing, and the desktop app joins nothing.
- Safari, Firefox and iPhones have no Web Bluetooth and show no Join a tournament. A pool goes to them, and back, as text.
- Checked with Web Bluetooth stood in by a script only, and not on real devices. Still to try: Chrome on a computer with an Android host and with a Linux host, and whether Chrome finds an Android host again after that host was in the background, when its address may have changed.
