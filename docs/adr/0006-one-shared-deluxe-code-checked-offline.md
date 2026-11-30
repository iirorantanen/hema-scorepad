# One shared Deluxe code, checked offline against its hash

Deluxe (today the themes Light and Fencer colours) is unlocked by a Deluxe code a referee buys from a web shop. Every buyer gets the same code. The scoreboard checks it offline: the source holds only the SHA-256 hash of the code, and the scoreboard unlocks Deluxe when the hash of the entered code matches. The scoreboard has no internet permission and sends nothing ([docs/behaviour.md](../behaviour.md)), so no online check is possible. The sale is small and not a revenue to protect, so the code is not tied to a buyer.

## Considered Options

- **A unique code per buyer**, from a list of hashes in the source: a leaked code could be withdrawn, but it means generating and uploading a list and capping sales at its length. Not worth it for a code that the open source lets anyone bypass anyway.
- **A signed code per buyer**: no list, but a signature makes the code over 100 characters, too long to type and over the shop's key length.

## Consequences

- The code works for anyone who has it. A code posted publicly unlocks Deluxe for everyone, and that is accepted.
- Every later release keeps accepting the code: a buyer's code never stops working. A new code is added beside it, never in its place.
- The code itself is never committed. Only its hash is, and only the Deluxe app on Play carries the code, put into its build from a release secret ([ADR 0007](0007-deluxe-on-play-is-a-separate-paid-app.md)), so that buying it also gives the code.
