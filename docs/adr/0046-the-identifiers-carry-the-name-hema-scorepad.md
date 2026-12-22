# The application ID and the Kotlin package carry the name HEMA Scorepad

The scoreboard is named HEMA Scorepad (ADR 0004), and until release 1.9 its identifiers carried the working title: the application ID `io.github.iirorantanen.hemascoreboard` (ADR 0003), the Play edition's `….play` (ADR 0008), the Kotlin package, the desktop app's identity (ADR 0041), the key aliases and the names in the certificates. ADR 0003 and ADR 0004 kept them because a new application ID makes the next release a different app. On 2026-12-21 the maintainer decided to rename them once, while that cost was still small (#366):

- every file of every release on GitHub Releases had between 1 and 5 downloads;
- the F-Droid submission (#53) was set for 2027-02-16 or later;
- nothing was registered with Google: no app in the Play Console (#43), and no developer verification (#83).

Each of those registrations fixes the identifier for good, so the rename came before all of them.

From release 1.10 every identifier carries the name HEMA Scorepad, by ADR 0003's scheme: the owner's GitHub Pages domain reversed, followed by the app's name in one lower-case word.

| | Until 1.9 | From 1.10 |
|---|---|---|
| Main edition | `io.github.iirorantanen.hemascoreboard` | `io.github.iirorantanen.hemascorepad` |
| Play edition | `….hemascoreboard.play` | `….hemascorepad.play` |
| Kotlin package, desktop identity | `io.github.iirorantanen.hemascoreboard` | `io.github.iirorantanen.hemascorepad` |
| Release key alias, certificate name | `hema-scoreboard-release-key`, `CN=HEMA Scoreboard` | `hema-scorepad-release-key`, `CN=HEMA Scorepad` |
| Play upload key alias, certificate name | `hema-scoreboard-play-upload-key`, `CN=HEMA Scoreboard Play upload` | `hema-scorepad-play-upload-key`, `CN=HEMA Scorepad Play upload` |

The test builds keep their suffixes, `.test` and `.play.test`. Release numbering carries on: 1.10, version code 19. The Windows installer keeps its upgrade code, so an `.msi` of 1.10 replaces an installed 1.9. The browser version already said `hema-scorepad`, and is untouched.

A certificate's name cannot change for a given key, and the new ID makes a new app anyway, so release 1.10 is signed with a new release key (#367). No Play upload key existed, so the first one is made under the new name.

## Considered Options

- **Keep the old identifiers**, as ADR 0003 and ADR 0004 decided: no new app, but every store listing, the info page of the Android app and the desktop app's folder carry a name the app does not have, for good once a store registers it.
- **Rename after a store registration**: impossible on Play and F-Droid without a second listing, and the developer verification registers the ID and the certificate with Google.
- **Move a referee's saved bout, settings and results across**: keeps a referee's work, but with between 1 and 5 downloads per file the code would outlive its use.

## Consequences

- Release 1.10 installs as a new app. On Android it sits next to an install of 1.9 or older, which stays until it is uninstalled by hand, and it does not see the bout, the settings or the results that install saved. On a computer the desktop app starts with an empty folder, and the old folder stays where it is. The `.deb` has a new package name, so it does not replace the package of 1.9 or older, which is removed by hand.
- The first test build after the rename installs next to the old test build as a second app.
- The ID is permanent from the first registration with F-Droid or Google, as ADR 0003 said of the old one.
- A search of the source for the old name finds only ADR 0003, ADR 0004, ADR 0008 and this ADR, which record the history.
