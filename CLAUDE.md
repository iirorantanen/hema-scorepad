## What this is

HEMA Scorepad: a scoreboard for one bout of HEMA sparring, operated by a referee, as an Android app (`app/`), a desktop app (`desktop/`), which share one Compose screen (`screen/`), and a browser version (`browser/`), all over shared bout logic (`bout/`). `probe/` is Bluetooth test tooling the app does not depend on. What it does: `README.md`. Every behaviour: `docs/behaviour.md`. The terms: `GLOSSARY.md`.

## Agent skills

### Issue tracker

Issues live in this repo's GitHub Issues (via the `gh` CLI). See `docs/agents/issue-tracker.md`.

### Triage labels

The five canonical triage labels, used under their default names. See `docs/agents/triage-labels.md`.

### Domain docs

Single-context: one `GLOSSARY.md` and `docs/adr/` at the repo root. See `docs/agents/domain.md`.

## Branches

Commits go to `development`. `main`, the default branch, is the latest release and moves only when `scripts/release.sh` runs.

## npm lock

A Dependabot alert on an npm package: the override and the hand-set entry in `kotlin-js-store/package-lock.json`. See `docs/agents/npm-lock.md`.

## Emulator

Verifying behaviour on a device: launch, rotation, the display, the volume buttons, which vibration played. See `docs/agents/emulator.md`.

## Browser check

Verifying behaviour of the browser version in a browser: serving the built site, the service worker after a rebuild, reading the page. See `docs/agents/browser-check.md`.

## Pre-commit hook

Enable it once per clone with `git config core.hooksPath .githooks`. See `README.md`.

## README

A change that adds a feature or alters behaviour a referee can see updates the behaviour reference, `docs/behaviour.md`, in the same change, and updates `README.md` where it alters what the short list, the walkthrough, Install, Browser version or Development says, and the manual, `manual.txt`, where it alters what the manual says. See `CODING_STANDARDS.md`.
