# Spectators are sent the tournament

The spectator window shows the tournament view between a tournament's bouts (#374), and a spectator's own device (ADR 0036, ADR 0040) showed the bout alone. The maintainer decided that spectators' devices get the open tournament over Bluetooth whenever Spectators is on, with no switch of its own ([comment](https://github.com/iirorantanen/hema-scorepad/issues/374#issuecomment-7988021616)), and what the privacy text says of it ([comment](https://github.com/iirorantanen/hema-scorepad/issues/376#issuecomment-8167057200)). The rest is settled in the [first](https://github.com/iirorantanen/hema-scorepad/issues/376#issuecomment-7988854833) and [second](https://github.com/iirorantanen/hema-scorepad/issues/376#issuecomment-8167160492) triage notes of #376, but for the form on the link, which they left to the work.

**A head and parts, each a characteristic of its own.** An attribute of a GATT service holds 512 bytes, and the largest tournament takes several thousand. The link's service gains `LINK_TOURNAMENT_HEAD`, the head, and the 32 `LINK_TOURNAMENT_PARTS`, all readable by a spectator's device and empty for any other, a judge's and a joined scoreboard's included. `LINK_TOURNAMENT` of ADR 0050, which hands a joined scoreboard its pool, is a characteristic apart from them. The parts hold one text in pieces of 512 bytes: the "On deck" line, then the tournament as it is stored. The head reads `1` once the bout has begun and `0` before, then, with a tournament open, a fingerprint of the text. So one read brings one part, the scoreboard keeps no device's place in the text, and the line and the tables in a view are always of one state.

**Whole or not at all.** A device reads the parts only when the head names another tournament than the one it holds, joins them, and takes them only when their own fingerprint is the head's. A text cut short, or mixed of two states because the tournament changed between two reads, does not match. A device whose read failed or whose text does not match starts again at the head once by itself, and after that when the scoreboard next tells it to read, so a weak link costs no endless reads. Until the new tournament is whole the last one shows, or with none held the bout. A text this release cannot read leaves the bout showing. The fingerprint is FNV-1a, which tells states apart and guards against nothing: it is no signature.

**Told by `5 read`, after the bout.** The scoreboard sends `5 read` (ADR 0043, ADR 0044, ADR 0049) when the head changes, as when the "On deck" line does. `BoutReads` runs the reads one at a time and last: a notified bout, a call and the line go before the next part, so the bout waits for one part at most.

**Whether the bout has begun is sent, not worked out.** The spectator window shows the view until the bout has begun. `judgedBout` cannot always tell: a bout after an exchange that gave no points reads as one not begun. The head says so, in the same read that names the tournament.

**What is left out.** The role chosen for the tournament (ADR 0048), and the mark that a pool handed back is matched by, which the view does not need. ADR 0054 leaves out the elimination's own bout length and point cap too. Judges and filming devices: a judge watches the exchange in progress, and the strip shows no tournament, so a filming device does not ask.

**`JUDGE_LINK_VERSION` stays 5.** A v1.9 device does not look for the characteristics and passes over `5 read`, as ADR 0049 describes. A v1.9 scoreboard has none of them, and a newer spectator's device then follows the bout alone. The bout's text keeps its five lines, which `judgedBout` of v1.9 needs.

## Considered Options

- **In the bout's text.** Refused in triage: v1.9 would show no bout, and the text would not fit.
- **A higher `JUDGE_LINK_VERSION`.** Refused in triage: every v1.9 device would show "Different release" for a view it can do without.
- **Parts sent as notifications.** BlueZ cannot notify one device alone, so judges' devices would be sent them, and it gives no word of when one was delivered.
- **One characteristic, and a write that says which part comes next.** Two round trips for each part, and a place to keep for each device.
- **A counter in place of the fingerprint.** It starts anew with the scoreboard, so a device that joins again could take the old tournament for the new, and it does not show a mix of two states.
- **Only what changed.** A device would have to apply the changes in order and notice a lost one, to save at most a second or two in a view that is allowed five.
- **A switch for the referee.** Refused by the maintainer.

## Consequences

- The names of every fencer of the tournament, their recorded scores, warnings, disqualifications and withdrawals go to the spectators' devices. The privacy text, the store listing and the behaviour reference say so. The text also carries the pools' settings, and a custom table order with its name, which the pool tables are ranked by.
- The parts hold 16 KB, more than the largest tournament the scoreboard takes. A tournament that grows past that shows on no spectator's device until there are more parts, which a device of this release would not read.
- The service has 40 characteristics, not the seven it has with ADR 0050.
- The stored form of a tournament is now also on the link. A release that changes it leaves the spectators of an earlier one with the bout.
