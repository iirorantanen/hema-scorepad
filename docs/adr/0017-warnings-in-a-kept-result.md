# Warnings in a kept result

A result kept from a bout with warnings on keeps each fencer's count of warnings, and Results shows it (#160). The owner chose on 2026-12-08 how a result's line stores the counts ([answer](https://github.com/iirorantanen/hema-scorepad/issues/160#issuecomment-7500700954) to the [triage notes](https://github.com/iirorantanen/hema-scorepad/issues/160#issuecomment-7500678245)). The stored result binds every later release, as ADR 0009 and ADR 0015 do.

A result from a bout with the warnings switch on gets one more word at the end of its line, after the fencers' names and after `hitpoints` where ADR 0015 puts it: `warnings:` followed by Red's count, a comma and Blue's count, as in `warnings:1,0`. Counts of 0 are written too. A bout with warnings off writes no such word, so its line is exactly as release 1.8 writes it, and ADR 0015's "The result of any other bout is stored as on release 1.8" still holds. The reader finds the word by its `warnings:` prefix among the words after the seventh, and finds `hitpoints` as before. A `warnings:` word it cannot read gives that result no counts, and the result is still read, so keeping a result never drops the others.

A list saved by release 1.8 has no such word and reads back with no counts. Release 1.8 reads the first seven words of a line and leaves the rest unread, so it reads a list saved by this release; if it then keeps a result and rewrites the list, it drops the word, as it drops `hitpoints`.

## Considered Options

- **A fixed word in eighth place on every line**, `hitpoints` or `points`, with the counts in ninth place or `-` for warnings off. Every line would change, against ADR 0015's promise that a result without hit points is stored as on release 1.8.
- **Two bare number words, one per fencer**, after the names and after any `hitpoints`. They could be read only by position, and the position shifts with whether `hitpoints` is there.

## Consequences

- A later release that keeps more in a result can add a word of its own with its own prefix, at the end of the line, and releases before it leave it unread.
