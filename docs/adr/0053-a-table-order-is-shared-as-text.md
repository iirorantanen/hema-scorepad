# A table order is shared as text

A custom table order existed only on the device where it was made (ADR 0030), so a club entered its own on every scoreboard. Share sends one as text and Add shared table order adds it on another device, as a custom ruleset is shared (#387). The owner chose the form of the text on 2026-12-28 ([answer](https://github.com/iirorantanen/hema-scorepad/issues/387#issuecomment-8167100515) to the [triage notes](https://github.com/iirorantanen/hema-scorepad/issues/387#issuecomment-8085940998)). The triage named this record 0051, or the next free number.

A **Shared table order** is two lines:

```
Club order, a table order for HEMA Scorepad
HST1 3 1 0 HEAD_TO_HEAD DIFFERENCE NOTHING Club%20order
```

After the version mark come the words a device stores a table order in: the table points of a win, a tie and a loss, the three keys, then the name with "%" and plain spaces escaped. The first line is for the person who gets the text; the second alone is enough to add the table order.

Every later release reads `HST1`. A release that adds a key or a value writes `HST2` only for a table order that uses it, and this release then says that it needs a newer release. Every other table order stays `HST1`, so the releases before still add it.

A non-breaking space in a name is not escaped, as in a shared ruleset, so words after the keys are read into the name with non-breaking spaces between them. More than one word, the first of them a key's, is a key too many, and the text is no shared table order.

## Considered Options

- **Base64 after the mark**, as a shared pool has it (ADR 0025). A shared pool holds many names and lines that a messenger can change. A table order holds one name, already escaped into one word, and a person can read these words.
- **The next version for every table order once a release adds a key.** Earlier releases would refuse table orders they can read.

## Consequences

- v1.9 has table orders but can neither share one nor add a shared one.
- The stored words of a table order (`TableOrder.toWords`) are now also a form other releases read: a change to them takes `HST2` as well as what ADR 0030 says of the stored text.
- A table order whose name starts with a key's stored word and a non-breaking space, as "WINS", then a non-breaking space, then "club", cannot be added from its shared text.
