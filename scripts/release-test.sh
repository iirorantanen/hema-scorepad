#!/bin/sh
# Tests scripts/release.sh end to end: what the maintainer finds on the remote after running it. Each case makes a bare
# repository and a clone of it, with development one commit past release 1.0, main at 1.0 and the build file's two
# version literals, and copies the release script into the clone, as the script works on the repository it lies in.
# The root build's check task runs this. On a failure it prints what it expected and what it found, and exits non-zero.
set -eu
SCRIPT=$(cd "$(dirname "$0")" && pwd)/release.sh
WORK=$(mktemp -d)
trap 'rm -rf "$WORK"' EXIT
# The maintainer's own git settings, such as commit signing or a hook path, play no part. Nor do the variables git hands
# a hook, such as GIT_INDEX_FILE when the pre-commit hook runs this at a commit of named files, as the release makes.
unset GIT_DIR GIT_WORK_TREE GIT_INDEX_FILE GIT_PREFIX GIT_OBJECT_DIRECTORY GIT_ALTERNATE_OBJECT_DIRECTORIES GIT_CONFIG_PARAMETERS
export GIT_CONFIG_GLOBAL=/dev/null GIT_CONFIG_NOSYSTEM=1
export GIT_AUTHOR_NAME=test GIT_AUTHOR_EMAIL=test@example.com GIT_COMMITTER_NAME=test GIT_COMMITTER_EMAIL=test@example.com
FAILED=0

fail() { # <case> <what> <expected> <found>
    printf 'release-test: %s: %s\n  expected: %s\n  found:    %s\n' "$1" "$2" "$3" "$4" >&2
    FAILED=1
}

# Makes $WORK/<case>/remote.git and its clone $WORK/<case>/clone, on development, with no local main branch.
setup() {
    DIR=$WORK/$1
    mkdir -p "$DIR/seed/app" "$DIR/seed/scripts" && cd "$DIR/seed"
    git init -q -b main
    printf 'android {\n    defaultConfig {\n        versionCode = 7\n        versionName = "1.0"\n    }\n}\n' >app/build.gradle.kts
    cp "$SCRIPT" scripts/release.sh
    git add . && git commit -q -m "build(app): set the version of release 1.0" && git tag v1.0
    git checkout -q -b development
    echo "a change" >README.md && git add README.md && git commit -q -m "docs: a change"
    git init -q --bare -b main "$DIR/remote.git"
    git push -q "$DIR/remote.git" main development v1.0
    git clone -q -b development "$DIR/remote.git" "$DIR/clone"
    cd "$DIR/clone"
}

# What the remote and the clone hold: every branch and tag, and the clone's branch, commit and changes.
state() {
    git -C "$DIR/remote.git" for-each-ref --format='remote %(refname) %(objectname)'
    git -C "$DIR/clone" for-each-ref --format='clone %(refname) %(objectname)' refs/heads refs/tags
    echo "clone on $(git -C "$DIR/clone" branch --show-current) at $(git -C "$DIR/clone" rev-parse HEAD)"
    git -C "$DIR/clone" status --porcelain
}

remote() { git -C "$DIR/remote.git" rev-parse -q --verify "$1^{commit}" || echo none; }

# <answer>: runs the release of 1.1 in the clone with the answer as its input; sets STATUS and OUT.
release() {
    STATUS=0
    OUT=$(printf '%s\n' "$1" | sh "$DIR/clone/scripts/release.sh" 1.1 2>&1) || STATUS=$?
}

# <case>: development, main and v1.1 on the remote name one commit, the child of the former development, that raised
# the version code from 7 to 8 and set the version name to 1.1.
released() {
    [ "$STATUS" = 0 ] || fail "$1" "exit status" 0 "$STATUS, saying: $OUT"
    DEV=$(remote refs/heads/development) MAIN=$(remote refs/heads/main) TAG=$(remote refs/tags/v1.1)
    [ "$DEV $MAIN" = "$TAG $TAG" ] || fail "$1" "development, main and v1.1 on the remote" "one commit" "$DEV, $MAIN, $TAG"
    PARENT=$(git -C "$DIR/remote.git" rev-parse -q --verify "$TAG^" || echo none)
    [ "$PARENT" = "$BEFORE" ] || fail "$1" "the parent of the release commit" "$BEFORE, the former development" "$PARENT"
    FOUND=$(git -C "$DIR/remote.git" show "$TAG:app/build.gradle.kts" 2>&1 | grep -E 'version(Code|Name)' | tr -s ' ' | tr '\n' ' ')
    WANT=' versionCode = 8  versionName = "1.1" '
    [ "$FOUND" = "$WANT" ] || fail "$1" "the version literals of the release" "$WANT" "$FOUND"
}

# <case> <what it should say>: the release stopped, saying so, and the remote and the clone are as they were.
stopped() {
    [ "$STATUS" != 0 ] || fail "$1" "exit status" "not 0" "0, saying: $OUT"
    case $OUT in *"$2"*) ;; *) fail "$1" "the reason given" "$2" "$OUT" ;; esac
    AFTER=$(state)
    [ "$AFTER" = "$SNAPSHOT" ] || fail "$1" "the remote and the clone" "$SNAPSHOT" "$AFTER"
}

PROMPT='Type yes'

# 1. No guarded file changed since v1.0: released, and nothing was asked.
setup no-guarded-file
BEFORE=$(git rev-parse HEAD)
release ""
released 1
case $OUT in *"$PROMPT"*) fail 1 "the question" "none" "$OUT" ;; esac

# A guarded file changed since v1.0, on development and its remote.
setup_guarded() {
    setup "$1"
    mkdir -p .github/workflows && echo "on: push" >.github/workflows/new.yml
    git add .github && git commit -q -m "ci: a workflow" && git push -q origin development
}

# 2. Answered yes: released, and the file was listed.
setup_guarded guarded-file-yes
BEFORE=$(git rev-parse HEAD)
release yes
released 2
case $OUT in *".github/workflows/new.yml"*"$PROMPT"*) ;; *) fail 2 "the file listed, then the question" ".github/workflows/new.yml, then $PROMPT" "$OUT" ;; esac

# 3. Answered no: stopped with nothing changed.
setup_guarded guarded-file-no
SNAPSHOT=$(state)
release no
stopped 3 "stopped, nothing changed"

# 4. Started on another branch: stopped with nothing changed.
setup other-branch
git checkout -q -b topic
SNAPSHOT=$(state)
release yes
stopped 4 "not on development"

# 5. development behind its remote: stopped with nothing changed.
setup development-behind
git clone -q -b development "$DIR/remote.git" "$DIR/other"
(cd "$DIR/other" && echo "more" >>README.md && git commit -q -am "docs: more" && git push -q origin development)
SNAPSHOT=$(state)
release yes
stopped 5 "development differs from origin/development"

# 6. main on the remote holds a commit development lacks: stopped with nothing changed.
setup main-ahead
git clone -q -b main "$DIR/remote.git" "$DIR/other"
(cd "$DIR/other" && echo "fix" >FIX && git add FIX && git commit -q -m "fix: on main" && git push -q origin main)
SNAPSHOT=$(state)
release yes
stopped 6 "origin/main holds a commit development lacks"

# 7. GitHub refuses the push: the remote and the clone are as they were, so the release can be made again.
setup push-refused
printf '#!/bin/sh\nexit 1\n' >"$DIR/remote.git/hooks/pre-receive" && chmod +x "$DIR/remote.git/hooks/pre-receive"
SNAPSHOT=$(state)
release yes
stopped 7 "the push was refused"

# <arguments>: asks in the clone what release would be made, with no input to answer a question; sets STATUS and OUT.
plan() {
    STATUS=0
    OUT=$(sh "$DIR/clone/scripts/release.sh" --plan "$@" 2>&1 </dev/null) || STATUS=$?
}

# <case> <what it should print>: the plan was printed, and the remote and the clone are as they were.
planned() {
    [ "$STATUS" = 0 ] || fail "$1" "exit status" 0 "$STATUS"
    [ "$OUT" = "$2" ] || fail "$1" "the plan" "$2" "$OUT"
    AFTER=$(state)
    [ "$AFTER" = "$SNAPSHOT" ] || fail "$1" "the remote and the clone" "$SNAPSHOT" "$AFTER"
}

# 8. A plan with no version name, a guarded file changed: the number after v1.0, then the file, and nothing was asked.
setup_guarded plan-next
SNAPSHOT=$(state)
plan
planned 8 "1.1
.github/workflows/new.yml"

# 9. The highest tag is v1.10, above v1.9 by version order though below it by letter: the next number is 1.11.
setup plan-version-order
git tag v1.9 v1.0 && git tag v1.10 v1.0 && git push -q origin v1.9 v1.10
SNAPSHOT=$(state)
plan
planned 9 "1.11"

# 10. A plan with a version name: that name.
setup plan-named
SNAPSHOT=$(state)
plan 2.0
planned 10 "2.0"

# 11. A version name that is no release number: stopped with nothing changed.
for BAD in 2 v2.0; do
    setup "plan-bad-$BAD"
    SNAPSHOT=$(state)
    plan "$BAD"
    stopped 11 "usage"
done

# 12. The tag exists: stopped with nothing changed.
setup plan-tag-exists
SNAPSHOT=$(state)
plan 1.0
stopped 12 "tag v1.0 exists"

# 13. No version name and no --plan: stopped with nothing changed, so only a plan works out the number.
setup no-name
SNAPSHOT=$(state)
STATUS=0
OUT=$(sh "$DIR/clone/scripts/release.sh" 2>&1 </dev/null) || STATUS=$?
stopped 13 "usage"

# 14. A plan with no version name and no version tag to count from: stopped with nothing changed.
setup plan-no-tag
git tag -d v1.0 >/dev/null && git push -q origin :refs/tags/v1.0
SNAPSHOT=$(state)
plan
stopped 14 "no version tag to count from"

# 15. The clone holds an older test-build tag than the remote, which the Check workflow moves at each push to
# development: released.
setup moved-test-build-tag
git tag test-build
git push -q origin test-build
git tag -f test-build v1.0 >/dev/null
BEFORE=$(git rev-parse HEAD)
release ""
released 15

[ "$FAILED" = 0 ] && echo "release-test: the fifteen cases pass"
exit "$FAILED"
