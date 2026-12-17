#!/bin/sh
# Tests the queue rule of triage-queue.sh: gives it canned tickets in place of the tracker and compares the numbers it prints.
# Each ticket's title names its case and says whether the ticket is in the queue. The tickets are listed highest number
# first, and the queue prints them lowest first. Exits non-zero, printing both lists, when the numbers differ.
set -eu
expected="1 4 6 9 10 14"
printed=$(GITHUB_REPOSITORY_OWNER=owner "$(dirname "$0")/triage-queue.sh" /dev/stdin <<'EOF'
[
  {"number": 16, "title": "out: needs-triage whose triage notes come after the comment of the Claude GitHub App's",
   "author": {"login": "owner"}, "labels": [{"name": "needs-triage"}], "comments": [
     {"author": {"login": "claude"}, "authorAssociation": "NONE", "body": "## Triage Notes", "createdAt": "2026-12-01T00:00:00Z"},
     {"author": {"login": "claude"}, "authorAssociation": "NONE", "body": "## Stopped", "createdAt": "2026-12-02T00:00:00Z"},
     {"author": {"login": "claude"}, "authorAssociation": "NONE", "body": "## Triage Notes", "createdAt": "2026-12-03T00:00:00Z"}]},
  {"number": 15, "title": "out: needs-info with triage notes and a later comment of the Claude GitHub App's",
   "author": {"login": "owner"}, "labels": [{"name": "needs-info"}], "comments": [
     {"author": {"login": "claude"}, "authorAssociation": "NONE", "body": "## Triage Notes", "createdAt": "2026-12-01T00:00:00Z"},
     {"author": {"login": "claude"}, "authorAssociation": "NONE", "body": "## Stopped", "createdAt": "2026-12-02T00:00:00Z"}]},
  {"number": 14, "title": "in: needs-triage with triage notes and a later comment of the Claude GitHub App's",
   "author": {"login": "app/claude"}, "labels": [{"name": "needs-triage"}], "comments": [
     {"author": {"login": "claude"}, "authorAssociation": "NONE", "body": "## Triage Notes", "createdAt": "2026-12-01T00:00:00Z"},
     {"author": {"login": "claude"}, "authorAssociation": "NONE", "body": "## Stopped", "createdAt": "2026-12-02T00:00:00Z"},
     {"author": {"login": "stranger"}, "authorAssociation": "NONE", "body": "Me too.", "createdAt": "2026-12-03T00:00:00Z"}]},
  {"number": 13, "title": "out: needs-triage with no comment, written by another app",
   "author": {"login": "app/dependabot"}, "labels": [{"name": "needs-triage"}], "comments": []},
  {"number": 12, "title": "out: needs-info with a comment of the owner's after the triage notes, written by another account",
   "author": {"login": "stranger"}, "labels": [{"name": "needs-info"}], "comments": [
     {"authorAssociation": "NONE", "body": "## Triage Notes", "createdAt": "2026-12-01T00:00:00Z"},
     {"authorAssociation": "OWNER", "body": "As recommended.", "createdAt": "2026-12-02T00:00:00Z"}]},
  {"number": 11, "title": "out: needs-triage with no comment, written by another account",
   "author": {"login": "stranger"}, "labels": [{"name": "needs-triage"}], "comments": []},
  {"number": 10, "title": "in: needs-triage with no comment, written by the Claude GitHub App",
   "author": {"login": "app/claude"}, "labels": [{"name": "needs-triage"}], "comments": []},
  {"number": 9, "title": "in: needs-triage with no triage notes and comments of any account",
   "author": {"login": "owner"}, "labels": [{"name": "needs-triage"}], "comments": [
     {"authorAssociation": "OWNER", "body": "One more thing.", "createdAt": "2026-12-01T00:00:00Z"},
     {"authorAssociation": "NONE", "body": "Me too.", "createdAt": "2026-12-02T00:00:00Z"}]},
  {"number": 8, "title": "out: needs-triage with triage notes and a later comment of another account's",
   "author": {"login": "owner"}, "labels": [{"name": "needs-triage"}], "comments": [
     {"authorAssociation": "NONE", "body": "## Triage Notes", "createdAt": "2026-12-01T00:00:00Z"},
     {"authorAssociation": "NONE", "body": "Me too.", "createdAt": "2026-12-02T00:00:00Z"}]},
  {"number": 7, "title": "out: needs-info with a comment of the owner's and a later comment of another account's",
   "author": {"login": "owner"}, "labels": [{"name": "needs-info"}], "comments": [
     {"authorAssociation": "NONE", "body": "## Triage Notes", "createdAt": "2026-12-01T00:00:00Z"},
     {"authorAssociation": "OWNER", "body": "As recommended.", "createdAt": "2026-12-02T00:00:00Z"},
     {"authorAssociation": "NONE", "body": "Me too.", "createdAt": "2026-12-03T00:00:00Z"}]},
  {"number": 6, "title": "in: needs-info with a comment of another account's and a later comment of the owner's",
   "author": {"login": "owner"}, "labels": [{"name": "needs-info"}], "comments": [
     {"authorAssociation": "NONE", "body": "## Triage Notes", "createdAt": "2026-12-01T00:00:00Z"},
     {"authorAssociation": "NONE", "body": "Me too.", "createdAt": "2026-12-02T00:00:00Z"},
     {"authorAssociation": "OWNER", "body": "As recommended.", "createdAt": "2026-12-03T00:00:00Z"}]},
  {"number": 5, "title": "out: needs-triage whose triage notes come after the owner's last comment",
   "author": {"login": "owner"}, "labels": [{"name": "needs-triage"}], "comments": [
     {"authorAssociation": "OWNER", "body": "One more thing.", "createdAt": "2026-12-01T00:00:00Z"},
     {"authorAssociation": "NONE", "body": "## Triage Notes", "createdAt": "2026-12-02T00:00:00Z"}]},
  {"number": 4, "title": "in: needs-info with a comment of the owner's after the triage notes",
   "author": {"login": "owner"}, "labels": [{"name": "needs-info"}], "comments": [
     {"authorAssociation": "NONE", "body": "## Triage Notes", "createdAt": "2026-12-01T00:00:00Z"},
     {"authorAssociation": "OWNER", "body": "As recommended.", "createdAt": "2026-12-02T00:00:00Z"}]},
  {"number": 3, "title": "out: needs-info whose last comment is triage notes",
   "author": {"login": "owner"}, "labels": [{"name": "needs-info"}], "comments": [
     {"authorAssociation": "OWNER", "body": "One more thing.", "createdAt": "2026-12-01T00:00:00Z"},
     {"authorAssociation": "NONE", "body": "## Triage Notes", "createdAt": "2026-12-02T00:00:00Z"}]},
  {"number": 2, "title": "out: needs-info with no comment",
   "author": {"login": "owner"}, "labels": [{"name": "needs-info"}], "comments": []},
  {"number": 1, "title": "in: needs-triage with no comment",
   "author": {"login": "owner"}, "labels": [{"name": "needs-triage"}], "comments": []}
]
EOF
)
printed=$(echo $printed) # the numbers on one line
if [ "$printed" != "$expected" ]; then
    echo "triage-queue-test: expected: $expected" >&2
    echo "triage-queue-test: printed:  $printed" >&2
    exit 1
fi
