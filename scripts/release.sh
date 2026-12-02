#!/bin/sh
# Makes release <version name>, e.g. scripts/release.sh 1.7: raises the version code by one, sets the version name,
# commits on main, tags the commit v<version name> and pushes both, which runs .github/workflows/release.yml.
set -eu
cd "$(dirname "$0")/.."
NAME=${1:-}
FILE=app/build.gradle.kts

echo "$NAME" | grep -qE '^[0-9]+(\.[0-9]+)+$' || { echo "usage: scripts/release.sh <version name>, e.g. 1.7" >&2; exit 1; }
[ "$(git branch --show-current)" = main ] || { echo "not on main" >&2; exit 1; }
[ -z "$(git status --porcelain)" ] || { echo "the working tree has changes" >&2; exit 1; }
git fetch -q --tags origin main
[ "$(git rev-parse HEAD)" = "$(git rev-parse origin/main)" ] || { echo "main differs from origin/main" >&2; exit 1; }
! git rev-parse -q --verify "refs/tags/v$NAME" >/dev/null || { echo "tag v$NAME exists" >&2; exit 1; }

CODE=$(sed -n 's/^ *versionCode = \([0-9]*\)$/\1/p' "$FILE")
[ -n "$CODE" ] || { echo "$FILE has no versionCode literal" >&2; exit 1; }
# Literals, one per line: F-Droid reads them from the file without running Gradle (ADR 0005).
sed -i "s/^\( *versionCode = \)$CODE\$/\1$((CODE + 1))/; s/^\( *versionName = \)\".*\"\$/\1\"$NAME\"/" "$FILE"
[ "$(git diff --numstat -- "$FILE")" = "2	2	$FILE" ] || { git checkout -- "$FILE"; echo "$FILE did not take the new version" >&2; exit 1; }

git commit -q -m "build(app): set the version of release $NAME" -- "$FILE" || { git checkout -- "$FILE"; exit 1; }
git tag "v$NAME"
# Atomic: the tag never reaches GitHub without the commit it names on main.
git push --atomic origin main "v$NAME"
echo "released v$NAME, version code $((CODE + 1))"
