#!/bin/sh
# Tests the author rule of own-tickets.sh: gives it canned tickets in place of the tracker and compares what it prints.
# Each ticket's title says whether the ticket is printed. Exits non-zero, printing both texts, when they differ.
set -eu
tickets=$(mktemp)
trap 'rm -f "$tickets"' EXIT
cat > "$tickets" <<'EOF'
[
  {"number": 4, "state": "OPEN", "title": "out: written by another app", "body": "Body of 4.",
   "author": {"login": "app/dependabot"}},
  {"number": 3, "state": "OPEN", "title": "in: written by the Claude GitHub App", "body": "Body of 3.",
   "author": {"login": "app/claude"}},
  {"number": 2, "state": "OPEN", "title": "out: written by another account", "body": "Body of 2.",
   "author": {"login": "stranger"}},
  {"number": 1, "state": "CLOSED", "title": "in: closed, written by the owner", "body": "Body of 1.",
   "author": {"login": "owner"}}
]
EOF
# $1: what is tested, $2: the text expected, the rest: the arguments of own-tickets.sh
expect() {
    what=$1 expected=$2
    shift 2
    printed=$(GITHUB_REPOSITORY_OWNER=owner TICKETS=$tickets "$(dirname "$0")/own-tickets.sh" "$@")
    if [ "$printed" != "$expected" ]; then
        echo "own-tickets-test: $what: expected: $expected" >&2
        echo "own-tickets-test: $what: printed:  $printed" >&2
        exit 1
    fi
}
expect "the list" "1 CLOSED in: closed, written by the owner
3 OPEN in: written by the Claude GitHub App"
expect "a ticket of the Claude GitHub App's" "in: written by the Claude GitHub App (OPEN)

Body of 3." 3
expect "a ticket of another account's" "" 2
expect "a ticket of another app's" "" 4
