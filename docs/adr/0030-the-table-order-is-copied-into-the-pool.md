# The table order is copied into the pool

A pool's table is ordered by a table order the referee chooses: the built-in "Wins", the order the pool table always had, or a custom table order made in an editor like the ruleset editor (#241). The owner chose on 2026-12-08 what the scoreboard stores ([answer](https://github.com/iirorantanen/hema-scorepad/issues/241#issuecomment-7530821915) to the [triage notes](https://github.com/iirorantanen/hema-scorepad/issues/241#issuecomment-7530622522)); [later notes](https://github.com/iirorantanen/hema-scorepad/issues/241#issuecomment-7530903778) settled where. The triage named this record 0026, the next free number then; later records took 0026 to 0029 first.

The custom table orders, in the order created, and the name of the chosen one are kept on the device in a text of their own, apart from the bout and its settings, the results and the pool: on Android under the key `table orders`, in the browser version under `hema-scorepad.table-orders`. Its first line is the chosen table order's name, and each line after it a custom table order: seven words, the table points of a win, a tie and a loss, the three keys, then the name with "%" and plain spaces escaped, as a custom ruleset's name is. A line of any other count of words, or that does not read, is left out of the choice and written back as it was, so a device that goes back a release keeps the table orders a later release saved; a chosen name that no custom table order has chooses Wins.

An open pool keeps a copy of its table order, taken at Start pool, as it keeps its fixed settings (ADR 0012, ADR 0013): a line `order` followed by the table order's words, after every other line of the pool's text. A pool under Wins writes no such line, so its text is exactly as before. A pool whose `order` line a release cannot read is no pool, as any stored pool a later release saved. A tournament's pools are under Wins and write no such line, until #243.

No release holds pools yet, so no released text changes.

## Considered Options

- **As lines of the bout's text beside the custom rulesets.** An earlier release reads no bout whose text holds a line it does not know (ADR 0012, Consequences), so a device that goes back a release would lose its bout in progress, its settings and its custom rulesets.
- **No list kept**, a custom table order lasting while the app runs. A referee sets an order up once for a club's format and uses it again, as with a ruleset.
- **A stored pool whose table order does not read taken under Wins.** The pool would rank its fencers another way with nothing to say so.

## Consequences

- Editing or deleting a custom table order changes no open pool, and a browser tab that does not hold the pool's custom table order still orders the table by the pool's copy and lists it as chosen, without saving it.
- A device that goes back to a release before table orders keeps its bout, its settings, its custom rulesets and its results, and leaves the table orders' text unread.
- A later field of a table order adds a word to its line, and a release that does not know it then reads no such table order: a pool under it is no pool there, and the line stays in the kept table orders unread.
