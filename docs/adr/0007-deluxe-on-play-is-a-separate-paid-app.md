# Deluxe on Play is a separate paid app

On Google Play, Deluxe is sold as a second app, HEMA Scorepad Deluxe, with its own application ID and listing and Deluxe always unlocked. The free app on Play takes no Deluxe code. Play's payments policy requires Play Billing for digital features sold inside an app, and a paid app needs no billing code at all: it is the same scoreboard built with Deluxe on. Outside Play, Deluxe is unlocked by the Deluxe code ([ADR 0006](0006-one-shared-deluxe-code-checked-offline.md)).

## Considered Options

- **An in-app purchase through Play Billing** in the free app: one listing, and a referee keeps their bout and settings when upgrading, but it brings Google's billing library and a purchase flow to build and test into the Play edition.

## Consequences

- A referee who moves from the free app to the Deluxe app installs a second app and starts with its default settings.
- Two Play listings to keep: the free app and the Deluxe app.
- Once the Deluxe app has buyers, it stays: moving them to an in-app purchase would strand what they paid for.
