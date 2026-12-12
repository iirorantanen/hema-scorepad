# Judges see the fencers' names

ADR 0011 kept the fencers' names off the judges' phones, and the triage of #46 settled the judge's display with none: a judge told the fencers apart only as Red and Blue. The maintainer asked that judges see the fencers' names (#278), and chose the privacy text's wording ([answer](https://github.com/iirorantanen/hema-scorepad/issues/278#issuecomment-7582077610) to the [triage notes](https://github.com/iirorantanen/hema-scorepad/issues/278#issuecomment-7561137142)).

**Over the link.** The bout the referee's device sends a judge's device holds two lines before the settings, Red's name then Blue's, each empty for no name. The settings stay last, so a text cut short inside a name is no bout. A judge's device keeps a name it reads as the referee's device keeps a name entered. A text without those lines, as the referee's device wrote it before, is no bout. `JUDGE_LINK_VERSION` is unchanged: no release speaks a judge link yet.

**On the judge's phone.** Each half shows its fencer's name as the referee's half does, and a screen reader names the fencers as on the referee's device. The names are held only in the bout shown while joined: Leave returns the judge's own bout with its own names, and nothing of the referee's names is stored.

There is no setting to keep the names off the judges' phones: a referee who wants no name sent leaves the names empty. The privacy text says the judges' phones get the bout "with any fencer names the referee entered". ADR 0009's "Names are personal data on the device" holds for what is saved: the names are saved only on the referee's device.

## Considered Options

- **The names in the "Judging scoreboard" line.** Refused in triage: on the halves the judge sees the display the referee sees, and the halves already lay out a name.
- **A switch in the settings to keep the names off the judges' phones.** Refused in triage: the ticket asks for the names with no condition.
- **A new link version.** Refused: no release speaks the link, and the two lines already make a text of the old form unreadable.

## Consequences

- This supersedes ADR 0011's paragraph on names.
- The names add up to 146 bytes to each notification. A bout under a custom ruleset with a 24-character name and two 24-character names, in characters of three bytes each, still fits the 514 bytes of one notification at the MTU the judge's device asks for.
