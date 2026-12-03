#!/bin/sh
# Prints the numbers of the tickets an unattended triage run may take, lowest first. Empty output: nothing to triage.
# In the queue: an open ticket that the repository owner or the Claude GitHub App (`app/claude`) wrote, and no other
# account's, with no assignee, that is either
# - labelled needs-triage with no triage notes on it, or
# - labelled needs-triage or needs-info, where the owner has commented since the ticket was last asked about.
# Triage notes are a comment that holds the heading "## Triage Notes". A ticket was last asked about by its newest
# comment that is triage notes or that another account than the owner wrote, such as the comment of a work-ticket run
# that stopped early. A comment of the owner's is what puts a ticket back in the queue: an edit of its body does not.
# shortcut: a stranger's comment after the owner's answer also counts as asking, and holds the ticket until the owner
# comments again; tell the Claude GitHub App's comments from a stranger's once strangers comment on tickets.
# With a file as the first argument, the queue is worked out from that file in place of the tracker: the output of
# `gh issue list --json number,author,labels,comments`. The owner is $GITHUB_REPOSITORY_OWNER, or the owner of the clone's
# repository where that is not set.
set -eu
filter='
  def notes: .body | contains("## Triage Notes");
  def answer: .authorAssociation == "OWNER" and (notes | not);
  map(
    select(.author.login == env.GITHUB_REPOSITORY_OWNER or .author.login == "app/claude")
    | ((.comments | map(select(answer | not)) | last | .createdAt) // "") as $asked
    | ((.comments | map(select(answer)) | last | .createdAt) // "") as $answered
    | select($answered > $asked or (any(.labels[]; .name == "needs-triage") and (any(.comments[]; notes) | not)))
    | .number
  ) | sort | .[]'
# The filter reads the owner from the environment: `gh --jq` takes no variable. A ticket's author is matched by login,
# as gh gives the association with the repository for a comment and not for a ticket.
GITHUB_REPOSITORY_OWNER=${GITHUB_REPOSITORY_OWNER:-$(gh repo view --json owner --jq .owner.login)}
export GITHUB_REPOSITORY_OWNER
if [ $# -gt 0 ]; then
    exec jq "$filter" "$1"
fi
gh issue list --state open --limit 200 --search "no:assignee label:needs-triage,needs-info" \
    --json number,author,labels,comments --jq "$filter"
