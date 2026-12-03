#!/bin/sh
# Prints the tickets an unattended Propose ticket run may read: every ticket, open or closed, that the repository owner
# or the Claude GitHub App (`app/claude`) wrote, and no other account's. It prints no comment of any account.
# With no argument: the number, state and title of each ticket, lowest number first.
# With a ticket number: the title, state and body of that ticket, or nothing when another account wrote it or no
# ticket it reads has that number.
# The run writes a ticket as the Claude GitHub App, whose tickets the triage and work queues take: text of another
# account's that it never reads cannot reach the ticket it writes.
# With $TICKETS set to a file, the tickets are read from that file in place of the tracker: the output of
# `gh issue list --json number,state,title,body,author`. The owner is $GITHUB_REPOSITORY_OWNER, or the owner of the
# clone's repository where that is not set.
# shortcut: reads the 1000 newest tickets; page once the tracker holds more.
# shortcut: an ask the owner made in a comment is not printed; print the owner's comments once a proposal repeats one.
set -eu
filter='
  map(select(.author.login == env.GITHUB_REPOSITORY_OWNER or .author.login == "app/claude"))
  | sort_by(.number) | .[]
  | if env.TICKET == "" then "\(.number) \(.state) \(.title)"
    elif (.number | tostring) == env.TICKET then "\(.title) (\(.state))\n\n\(.body)"
    else empty end'
# The filter reads the owner and the number from the environment: `gh --jq` takes no variable.
GITHUB_REPOSITORY_OWNER=${GITHUB_REPOSITORY_OWNER:-$(gh repo view --json owner --jq .owner.login)}
TICKET=${1:-}
export GITHUB_REPOSITORY_OWNER TICKET
if [ -n "${TICKETS:-}" ]; then
    exec jq -r "$filter" "$TICKETS"
fi
gh issue list --state all --limit 1000 --json number,state,title,body,author --jq "$filter"
