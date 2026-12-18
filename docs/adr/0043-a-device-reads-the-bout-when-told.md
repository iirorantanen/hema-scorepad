# A device reads the bout when told

The link of ADR 0011 and ADR 0036 sends each device its own value on the one bout characteristic, `LINK_BOUT`: the bout with the referee's My name to a judge holding a place, the bout without it to a spectator, `5 wait <code>` to a waiting judge, and `5 full` or nothing to let a device go. A scoreboard on Linux cannot do that: BlueZ notifies every subscriber the same value and does not say which device subscribed, though a read and a write each name the device (the maintainer's try with BlueZ 5.72 on 2026-12-17, [on #319](https://github.com/iirorantanen/hema-scorepad/issues/319#issuecomment-7817888353)). On 2026-12-17 the maintainer chose to have such a scoreboard tell every device to read, and answer each read with that device's own value (#344, [on #318](https://github.com/iirorantanen/hema-scorepad/issues/318#issuecomment-7818347952) for where the value is worked out).

**The text.** The link gains `5 read`, `READ_TEXT` in the `bout` module beside `waitingText` and `JUDGES_FULL_TEXT` (ADR 0026), written from `JUDGE_LINK_VERSION`. A device notified it reads `LINK_BOUT`.

**The device's side.** A judge's or spectator's device, in the Android app (Judge a bout, Follow a bout, Film a bout) and in the browser version (judge and spectator), reads `LINK_BOUT` once after its subscription succeeds, and again on `5 read`, or on a notification cut short, which the browser version already read. It takes what it reads as it takes a notification of that value, but an empty read changes nothing. It runs one request at a time, as a GATT client does: a `5 read` during a read gives one more read after it, a read that a notification overtook changes nothing, and a judge's call made during a read is written once the read is back. In Chrome a read also fires `characteristicvaluechanged`: there the notifications during a read wait for it, and the last of them with the read's value is the read itself, so an empty read drops nothing while an empty notification still lets the device go. `BoutReads` in the `bout` module does this for all three.

**The scoreboard's answer.** Every scoreboard answers a read of `LINK_BOUT` with what it would notify that device, worked out in the one place of `ScoreboardLink` that works out each notification: the bout to a judge holding a place or a spectator, `5 wait <code>` to a waiting judge, `5 full` to a waiting judge let go as full until its link drops, and nothing to any other device. The Android scoreboard goes on notifying each device its own value, and sends no `5 read`. The Linux scoreboard of #319 is what sends it.

**`JUDGE_LINK_VERSION` stays 5.** No v1.9 device misreads `5 read`: `waitingCode` needs three words and `judgedBout` does not read it, so a v1.9 Android device leaves the last bout showing, and a v1.9 browser reads the bout and takes it only where it is a bout. As ADR 0039 kept 5 for the readable `LINK_ROLES`, the link only gains something an older device ignores.

## Considered Options

- **A read for each `5 read`:** Android's GATT client and Web Bluetooth each run one request at a time, and refuse a second while one runs.
- **Every read taken as it comes back:** an older value would replace a newer notification.
- **Leaving an empty read to Chrome's event:** the read after subscribing would drop a judge or spectator that the scoreboard has not placed yet, as the Android scoreboard answers a read at once but places a device only once its subscription has been handled.
- **A call made during a read refused, as before:** the judge cannot see the read, and Confirm would seem to do nothing.
- **Raise `JUDGE_LINK_VERSION` to 6:** every v1.9 device would show every scoreboard as "Different release", for a text it already ignores.

## Consequences

- A v1.9 device on a Linux scoreboard is notified `5 read` and leaves the last bout showing: it follows nothing there.
- The Android app's judge and spectator now read the bout on a notification cut short too, as the browser version did.
- What a referee, judge or spectator sees is unchanged, so `docs/behaviour.md`, `README.md`, `manual.txt`, `privacy.txt` and `GLOSSARY.md` are.
