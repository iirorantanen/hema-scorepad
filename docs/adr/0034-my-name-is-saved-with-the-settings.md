# My name is saved with the settings

A judge was known on the referee's phone by a number only, "Judge 1" to "Judge 4". The maintainer asked that a judge can enter their name and that the referee sees it (#277), and chose that the name is a setting, "My name", saved on the phone and kept between app launches ([answer](https://github.com/iirorantanen/hema-scorepad/issues/277#issuecomment-7582072240) to the [triage notes](https://github.com/iirorantanen/hema-scorepad/issues/277#issuecomment-7558018403)). A judge's name is personal data, as a fencer's name is (ADR 0009), and the judge link stored nothing (ADR 0011), so where the name is kept and where it goes is recorded here.

**On the judge's phone.** My name is part of the settings, at most 16 characters, empty for none. It is saved as a line of its own at the end of the saved bout, `my name <name>`, written only when there is a name, and not in the settings line. That line is the one the judge link sends a judge's device, the one a pool stores and the one a shared pool carries, so My name goes into none of them. Settings saved by v1.8, which wrote no such line, read with My name empty.

**Over the link.** A judge's device writes My name, as it is at that join, on a second line after its identifier, at each join and each Join again, and writes the identifier alone when it has no name. The scoreboard cleans the name as My name is cleaned before it shows it. `JUDGE_LINK_VERSION` is unchanged: no release speaks a judge link yet.

**To the judges.** A referee's phone with Judges on sends My name, as it is then, to the judges holding a place, in the bout it sends them, on a line of its own after the fencers' names (#283). It sends a spectator the bout without it, and a waiting judge only its code. A change under My name reaches the judges with the next bout sent. The name goes nowhere else: not in the advertisement nor Judge a bout's list. A judge's phone shows it on its line, "Judging scoreboard 1234, refereed by Anna", holds it in memory only until the link drops, and saves it nowhere. To keep the longest names in one notification, the bout's first line gives the bout timer reading in seconds and each yes or no as 1 or 0. `JUDGE_LINK_VERSION` is unchanged: no release speaks a judge link yet.

**On the referee's phone.** A judge's name is held in memory with their place on the judge list, and only while the place is held. It shows in the settings and on the line under the bout timer. The point log, the shared text, the saved bout and the kept results name each call by the judge's number, as before: no judge's name is saved on the referee's phone.

ADR 0009's "Names are personal data on the device" holds: My name is saved only on the device whose owner entered it. ADR 0011's "Nothing of the link is stored" holds: the referee's phone remembers no judge, and the judge's phone stores a setting, not the link. The privacy text names My name and where it goes.

## Considered Options

- **The name held in memory only, entered in Judge a bout at each launch.** Refused by the maintainer's answer: the name is a setting kept between launches, so a judge enters it once.
- **My name in the settings line.** Refused: that line goes to every judge's device and into every stored pool and shared pool, so a referee's own name would leave the phone in each.
- **A judge's name in the point log, the shared text and the kept results.** Refused in triage: the name only helps the referee during the bout, and keeping it would store other people's names on the referee's phone.

## Consequences

- A device that goes back to v1.8 or earlier with a name under My name cannot read its saved bout, as for any line those releases do not know, and starts with an empty point log and the settings as saved, without My name.
- The browser version has no judges, shows no My name, and never writes the line.
  - Since ADR 0039 the browser version judges a scoreboard in Chrome, still with no My name: it joins with no name until #317.
  - Since #317 the browser version shows My name, sends it as a judge, and saves it as the Android app does.
- Since #368 the judge's line reads "Judging scoreboard 1234, run by Anna", as Anna can be at the table and referee nothing (ADR 0048).
- The same setting names a phone as a judge and as a referee: the line under it says "Shown to your judges, and sent to the scoreboard you judge."
