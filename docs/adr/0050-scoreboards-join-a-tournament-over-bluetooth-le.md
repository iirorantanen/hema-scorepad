# Scoreboards join a tournament over Bluetooth LE

A pool of a tournament reached another scoreboard only as text that somebody sent and somebody pasted. The maintainer asked for scoreboards that join a tournament and pick a role (#368, [answer](https://github.com/iirorantanen/hema-scorepad/issues/368#issuecomment-7988212468)). What the two referees see and do, and what the privacy texts say, are the maintainer's [answer](https://github.com/iirorantanen/hema-scorepad/issues/375#issuecomment-7994034787), "As recommended", to the [first triage notes](https://github.com/iirorantanen/hema-scorepad/issues/375#issuecomment-7988780552) of #375. The rest was settled in triage, there and in the [second notes](https://github.com/iirorantanen/hema-scorepad/issues/375#issuecomment-7995342747).

**What it supersedes.** ADR 0025 refused a live link between scoreboards, as it was in the Android app only, would send the fencers' names over Bluetooth and needs the location permission on Android 8 to 11. Since then judges and spectators are sent the names over the same link (ADR 0035, ADR 0036), the desktop app hosts it on Linux (ADR 0044), and Judge a bout asks for that permission. The text of ADR 0025 stays, for the browser version, for a scoreboard that is not nearby, and for the scores on their way back. ADR 0048 said that a role is sent nowhere: a scoreboard that joins a tournament now sends its role, and the name under My name, to the scoreboard that hosts it, which keeps both in memory only.

**Who hosts, who joins.** The Android app and the desktop app on Linux host, with a switch of its own beside Judges and Spectators, under the same number. The Android app joins. The places, the waiting codes, gone and Join again follow the judges' rules in a list of their own, so four judges and four scoreboards fit beside each other. A scoreboard that joins goes on hosting its own judges and spectators.

**The link.** The advertised roles get a third bit, 4, for "Scoreboards can join". v1.9 passes over it, and lists a scoreboard with only that bit under neither Judge a bout nor Follow a bout. One characteristic is new, `LINK_TOURNAMENT`, which the joining scoreboard writes and reads:

- It writes `5 join`, its identifier, its role, the pool it has, if any, by letter and tournament's mark, and its name, a line each. Then it subscribes to the bout characteristic.
- There the host tells it `5 wait <code>`, `5 joined`, `5 full`, or `5 pool <transfer> <parts>`, and never a bout. As ever, a host that cannot notify one device alone notifies `5 read`, and each device reads its own value (ADR 0043, ADR 0044).
- It writes `5 has` with the pool it now has, or with none after End pool, and `5 leave` on Leave.

**How a pool travels.** The pool is the shared pool of ADR 0025, `HSP1` line included, so what arrives is added by the code that adds a pasted one. The joined scoreboard fetches it: told that a pool waits, it writes `5 part <transfer> <n>`, reads `LINK_TOURNAMENT`, which answers with that part, at most 480 characters under a line that names the transfer and the part, and goes on to the next. Once it has every part it adds the pool and writes `5 has`, and only then has the pool arrived for the host. The host answers a write only after it has acted on it, so the read that follows finds the part. A request that fails drops the link and adds nothing, and the next join tells the host again which pool the scoreboard has, so a pool that did not arrive is waiting for it.

A part is answered to the device that asked, from the pool given to its own place. No notification holds any of a pool, so a host that cannot notify one device alone, as over BlueZ, sends it to no other device either.

**`JUDGE_LINK_VERSION` stays 5.** Judges and spectators, on v1.9 too, are sent what they were. A v1.9 scoreboard does not advertise the new bit, so nobody tries to join it.

**Nothing is stored.** The pool is stored on the joined scoreboard as any added shared pool, and on the host as any pool handed over. Which scoreboard has it is in memory only: after a launch it reads "With another scoreboard".

## Considered Options

- **The pool pushed by the host in notifications.** BlueZ notifies every device that subscribed, so the fencers' names would reach the judges, the spectators and the other scoreboards too. With a fetch the host also need not track which parts arrived.
- **The pool as one long value.** A Bluetooth LE value holds 512 bytes. A pool of eight fencers with long names and every bout recorded does not fit.
- **A service of its own for scoreboards.** A second service to discover and to advertise, for the same number, places and codes.
- **A higher `JUDGE_LINK_VERSION`.** Refused in triage: every v1.9 device, judges' included, would show "Different release".
- **Full shown in the list, before the tap.** The advertised count is the judges', and the local name of ADR 0042 has no room for a second one. "Full: four scoreboards" shows after the tap.

## Consequences

- The fencers' names of a pool go over Bluetooth to a scoreboard the referee accepted and gave that pool. The privacy text, the store listing and the behaviour reference say so.
- The scores come back as text until #378, and the browser version joins with #379: how it does is ADR 0055.
- A scoreboard's place is held by the identifier it sent, as a judge's is, until it leaves, is removed or "Scoreboards can join" switches off. An app closed on the joining side holds its place as gone until Remove.
