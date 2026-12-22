# The Play edition is a separate app, signed with a key Google Play holds

Google Play signs every app it distributes, with a key it generates or with a copy of the publisher's own key. The Play edition therefore has its own application ID, `io.github.iirorantanen.hemascoreboard.play`, and Play generates and holds its signing key. Each upload is signed with an upload key made for Play, not with the release key. The release key ([ADR 0001](0001-dedicated-release-signing-key.md)) is never copied to Google, and the main edition on F-Droid and GitHub Releases ([ADR 0005](0005-fdroid-publishes-the-release-signed-apk.md)) stays as it is.

- ADR 0046 supersedes this ID: the Play edition's application ID is `io.github.iirorantanen.hemascorepad.play` (#366).

## Considered Options

- **The same application ID, with a copy of the release key uploaded to Play**: a referee moves between Play, F-Droid and GitHub Releases without an uninstall, but Google holds the release key for good.
- **The same application ID, with a key Play generates**: the release key stays private, but an install from Play and an install from elsewhere refuse to update each other, and a referee who moves meets a failed install.
- **The release key as the upload key**: no second keystore, and Google gets only its certificate, but the release key then has a part in Play.

## Consequences

- The two editions are two apps. A phone can hold both, and a referee who moves from one to the other starts with the default settings and no saved bout.
- The Play application ID is permanent after the first Play release, as the main edition's is ([ADR 0003](0003-minimum-android-version-and-application-id.md)).
- The editions can differ, and do: the Play edition has no Deluxe, no field for a Deluxe code and no link to the shop. Play's payments policy forbids an app to lead to another way to pay (https://support.google.com/googleplay/android-developer/answer/10281818), and an edition that sells nothing lets the publisher's account stay a non-trader, which shows no home address on the listing.
- A lost upload key is replaced through Play. The Play signing key cannot be lost by the publisher, and cannot be taken out of Play either.
- Deluxe on Play stays a separate paid app ([ADR 0007](0007-deluxe-on-play-is-a-separate-paid-app.md)). A paid app makes the account a trader, whose name, address and phone Play shows, so it waits for an organisation to publish under.
