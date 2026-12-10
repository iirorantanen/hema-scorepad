# A double elimination beside the single one

A tournament's elimination can be a double elimination, in which a fencer goes out only at their second lost bout (#242). The owner chose on 2026-12-08 what the referee gets and what the scoreboard stores ([answer](https://github.com/iirorantanen/hema-scorepad/issues/242#issuecomment-7530699211), "As recommended", to the triage notes before it). The triage named this record 0019, the next free number then; later records took 0019 to 0030 first.

Under Elimination, a choice row "Format" with "Single" and "Double" comes before Start elimination, "Single" at first. "Single" is the elimination of ADR 0016, unchanged. "Double" keeps ADR 0016's tournament: pools, then the top 4, 8 or 16 of the ranking seeded in its order, paired in the first round as the single elimination pairs them. The fencers who have lost no bout fence the unbeaten rounds, under the single elimination's headings and then "Unbeaten final". The fencers who have lost one fence the second chance, "Second chance 1", "Second chance 2", … and "Second chance final". The final is between the unbeaten final's winner and the second-chance final's winner. If the fencer from the second chance wins it, both have lost once, and a second bout between the same two, "Final, second bout", decides. There is no bronze match.

Who meets whom in the second chance follows the usual crossed order. The first round's losers meet in pairs of neighbouring bouts. The losers of each later unbeaten round meet the second chance's winners in reverse order, so that a fencer meets one from the other half wherever the round allows, and the winners of that round then meet in neighbouring pairs. The unbeaten final's loser meets the last second-chance winner in the second-chance final.

A bout's place counts in the order Next bout takes the bouts: each unbeaten round, then the second-chance rounds it feeds, then the unbeaten final, the second-chance final, the final and its second bout. Each bout's fencers come from bouts at earlier places.

The tournament stores the format with its elimination: a line `format double` after the line of the bout on the scoreboard. A single elimination writes no such line, so its stored text is exactly as before, and an elimination stored with no format reads as single. Tournaments are not yet in a release, so no released data is touched.

## Considered Options

- **A tournament with no pools**, going straight to a double elimination seeded in the order the names were entered. It needs a seeding of its own, apart from the ranking.
- **The double elimination in place of the single one.** It takes away a format already built.
- **The second chance in a straight order**, in the order of the bouts. It brings back early bouts already fenced: with eight seeds and every bout won by the higher seed, 4 and 5, who met in the quarterfinals, would meet again in "Second chance 2".
- **No second final bout.** A fencer from the second chance who wins the final would win having lost once, against a fencer who would go out at their first lost bout.
- **A stored format for every elimination**, `format single` too. A stored single elimination would change for nothing, and one stored before the line would still need reading as single.

## Consequences

- A stored tournament can carry `format double`, which every later release must read.
- The kept-result codes of ADR 0029 gain the double elimination's rounds.
- Two bouts of a double elimination can have the same two fencers, as the final's two bouts always do. At launch the scoreboard looks first at the stored place of the bout on the scoreboard, and only then for another that opens with the same names.
