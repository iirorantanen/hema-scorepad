# A spectator is sent the bout on deck

The referee's scoreboard names the bout on deck below the bout timer (#272), and a spectator's display (ADR 0036, ADR 0040) did not. A spectator is often a fencer waiting for a bout, so #372 shows the line there too, in the same words. The maintainer decided what the privacy text says of it ([comment](https://github.com/iirorantanen/hema-scorepad/issues/372#issuecomment-7987781676)); the rest is settled in the [triage notes](https://github.com/iirorantanen/hema-scorepad/issues/372#issuecomment-7987816287), but for the form on the link, which they left to the work.

**A characteristic of its own.** The link's service gains `LINK_ON_DECK`, readable, which answers a spectator's device with the line as `onDeckText` writes it, empty with nothing on deck, and any other device, a judge's included, with nothing. A device shows the text it reads and works nothing out from a pool.

**Told by `5 read`.** A spectator's device reads the line after each read of the bout that brought one: once it has subscribed, and on each `5 read` (ADR 0043). `BoutReads` runs that read as one more of the device's requests, one at a time. When the line changes, whether or not the bout does, the scoreboard sends `5 read`: to each spectator where it can notify one device alone, after any notification of the bout on its way, and with a spectator connected to every device subscribed where it cannot (ADR 0044). A judge's device told so reads its own bout again, and nothing of the line.

An empty line says that nothing is on deck, but a device that is no spectator reads the same. Such a device also reads an empty bout, and then does not read the line, so a device that a Linux scoreboard is letting go keeps its last line. One let go between the two reads is answered with the line it was last told to read, until its link drops. A spectator who joins is told to read once the bout is sent, line or no line, as a read made before the scoreboard has placed the device answers nothing, and a device that joins again can still show an old line.

**What this changes in earlier records.** ADR 0043 says that the Android scoreboard sends no `5 read`, and ADR 0044 that it behaves exactly as before: it now sends `5 read` to spectators, for the line alone, and goes on notifying each device its own bout. The service of ADR 0044 has six characteristics, not five.

**Apart from the bout's text.** `judgedBout` reads a text of exactly five lines, in v1.9 too, so a sixth would leave a v1.9 device with no bout. The longest line, about 180 bytes, does not always fit beside the longest bout in the 514 bytes of one notification either. A read is not bound to one notification.

**`JUDGE_LINK_VERSION` stays 5.** A v1.9 device does not look for the characteristic, and passes over `5 read`: the Android app leaves the last bout showing, and the browser version reads the bout again. It follows an Android scoreboard with no line, and does not follow a Linux one, as before (ADR 0044). A v1.9 scoreboard has no such characteristic, and a newer spectator's device then shows no line.

## Considered Options

- **A sixth line in the bout's text.** Refused in triage: v1.9 would show no bout, and the text would not always fit.
- **A higher `JUDGE_LINK_VERSION`.** Refused in triage: every v1.9 device, judges' included, would show "Different release" for a line it can do without.
- **The line as a second text notified on the bout characteristic.** A scoreboard that cannot notify one device alone answers each read of that characteristic with one value, the bout, so the line would need a way of its own there anyway, and judges would be notified it.
- **A text of its own that says to read the line, in place of `5 read`.** It would save a read of the bout at each change of the line, which is seldom, for a second text on the link.
- **A switch for the referee.** Refused in triage, as ADR 0035 refused one for the fencers' names.
- **The line for judges too.** Refused in triage: a judge watches the exchange in progress.

## Consequences

- The names of two fencers who are not in the bout go to the spectators' devices. The privacy text, the store listing and the behaviour reference say so.
- The filming device follows as a spectator does, so it is sent the line too. Its screen and the strip do not show it.
- A line that stays on the display after the link drops can be out of date, as the bout above it can. "Disconnected" covers both.
