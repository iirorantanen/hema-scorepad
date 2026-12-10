# Where a kept result was fenced

A result kept from a bout of a pool or of the elimination keeps where the bout was fenced, and Results shows it after the ruleset, as "Nordic 3–2 · Semifinals" (#235). The owner chose on 2026-12-08 how a result's line stores it ([answer](https://github.com/iirorantanen/hema-scorepad/issues/235#issuecomment-7528981860) to the [triage notes](https://github.com/iirorantanen/hema-scorepad/issues/235#issuecomment-7527704700)). The stored result binds every later release, as ADR 0015 and ADR 0017 do. The triage named this record 0018, the next free number then; later records took 0018 to 0028 first.

A result of such a bout gets one more word at the end of its line, after `hitpoints` and the `warnings:` word where ADR 0015 and ADR 0017 put them: `fenced:` followed by a fixed code that is not the shown wording. The codes are `fenced:pool` for a single pool, `fenced:pool-A` to `fenced:pool-D` for a pool of a tournament, also one handed over and added as a shared pool on another scoreboard, whose title there names its letter, and `fenced:last-16`, `fenced:quarterfinals`, `fenced:semifinals`, `fenced:bronze-match` and `fenced:final` for the rounds of the elimination. A plain bout writes no such word, so its line is exactly as before. The reader finds the word by its `fenced:` prefix among the words after the seventh. A `fenced:` word with a code it does not know names nothing, and the result is still read.

A list saved by release 1.8 has no such word and reads back naming nothing. Release 1.8 reads the first seven words of a line and leaves the rest unread, so it reads a list saved by this release; if it then keeps a result and rewrites the list, it drops the word, as it drops `hitpoints` and `warnings:`.

## Considered Options

- **The shown words in the stored word**, as `fenced:Pool B` or `fenced:Semifinals`. A later change of wording, such as "Last 16" becoming "Round of 16", would leave the stored results naming a place no release shows.
- **Two prefixes**, `pool:` and `round:`. A reader would look for two words, and a line could name both a pool and a round.

## Consequences

- The words Results shows for a place can change in a later release; the codes cannot.
- A later release that keeps more in a result still adds a word of its own with its own prefix, at the end of the line.
- The double elimination (ADR 0031) adds the codes `fenced:unbeaten-final`, `fenced:second-chance-1` to `fenced:second-chance-5`, `fenced:second-chance-final` and `fenced:final-second-bout`. A release before it reads a result with one of them as naming nothing.
