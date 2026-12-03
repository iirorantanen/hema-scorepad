#!/bin/sh
# Makes release <version name>, e.g. scripts/release.sh 1.7, from development: raises the version code by one, sets the
# version name, commits on development, tags the commit v<version name> and pushes development, main and the tag
# together, main moved forward to the tagged commit. The tag runs .github/workflows/release.yml.
# Before it changes anything it lists the files changed since the latest version tag that run beside the signing key
# or on the maintainer's machine, and goes on only after a typed yes. scripts/release-test.sh tests it.
set -eu
cd "$(dirname "$0")/.."
NAME=${1:-}
FILE=app/build.gradle.kts

echo "$NAME" | grep -qE '^[0-9]+(\.[0-9]+)+$' || { echo "usage: scripts/release.sh <version name>, e.g. 1.7" >&2; exit 1; }
[ "$(git branch --show-current)" = development ] || { echo "not on development" >&2; exit 1; }
[ -z "$(git status --porcelain)" ] || { echo "the working tree has changes" >&2; exit 1; }
git fetch -q --tags origin development main
[ "$(git rev-parse HEAD)" = "$(git rev-parse origin/development)" ] || { echo "development differs from origin/development" >&2; exit 1; }
! git rev-parse -q --verify "refs/tags/v$NAME" >/dev/null || { echo "tag v$NAME exists" >&2; exit 1; }
git merge-base --is-ancestor origin/main HEAD || { echo "origin/main holds a commit development lacks" >&2; exit 1; }

# Worked out before the version commit, so the script's own change to the version literals is not listed.
LAST=$(git describe --tags --abbrev=0 --match 'v[0-9]*' HEAD 2>/dev/null) || LAST=
GUARDED='.github/ scripts/ gradle/ *.gradle.kts'
# shellcheck disable=SC2086 # the pathspecs are split on purpose; the shell does not expand them, as set -f is on
CHANGED=$(set -f; if [ -n "$LAST" ]; then git diff --no-renames --name-only "$LAST" HEAD -- $GUARDED; else git ls-files -- $GUARDED; fi)
if [ -n "$CHANGED" ]; then
    echo "Changed since ${LAST:-the first commit}, and run beside the signing key or on this machine:"
    echo "$CHANGED" | sed 's/^/  /'
    printf 'Type yes to release v%s with them: ' "$NAME"
    ANSWER=
    read -r ANSWER || true # keeps a yes typed with no newline before the end of input
    [ "$ANSWER" = yes ] || { echo "stopped, nothing changed" >&2; exit 1; }
fi

CODE=$(sed -n 's/^ *versionCode = \([0-9]*\)$/\1/p' "$FILE")
[ -n "$CODE" ] || { echo "$FILE has no versionCode literal" >&2; exit 1; }
# Literals, one per line: F-Droid reads them from the file without running Gradle (ADR 0005).
sed -i "s/^\( *versionCode = \)$CODE\$/\1$((CODE + 1))/; s/^\( *versionName = \)\".*\"\$/\1\"$NAME\"/" "$FILE"
[ "$(git diff --numstat -- "$FILE")" = "2	2	$FILE" ] || { git checkout -- "$FILE"; echo "$FILE did not take the new version" >&2; exit 1; }

git commit -q -m "build(app): set the version of release $NAME" -- "$FILE" || { git checkout -- "$FILE"; exit 1; }
git tag "v$NAME"
# Atomic: the tag never reaches GitHub without the commit it names on development and main. Not forced, so main only
# moves forward. When GitHub refused the push, the commit and the tag are taken back, so the release can be made again;
# when the script cannot tell, because the connection failed, they stay.
git push -q --atomic origin HEAD:refs/heads/development HEAD:refs/heads/main "refs/tags/v$NAME" || {
    if REMOTE=$(git ls-remote origin "refs/tags/v$NAME") && [ -z "$REMOTE" ]; then
        git tag -d "v$NAME" >/dev/null
        git reset -q --hard HEAD~1
        echo "the push was refused: development, main and the tag are as they were" >&2
    else
        echo "the push failed, and origin holds tag v$NAME or could not be asked: the local commit and tag stay" >&2
    fi
    exit 1
}
echo "released v$NAME, version code $((CODE + 1))"
