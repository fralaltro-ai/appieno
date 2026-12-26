#!/usr/bin/env bash
# Protects main and the release tags on GitHub: only the owner can change them.
# Needs a public repository (or GitHub Pro) and an authenticated gh. Safe to run again.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."

REPO="$(gh repo view --json nameWithOwner -q .nameWithOwner)"
if [[ "$(gh repo view --json visibility -q .visibility)" != "PUBLIC" ]]; then
  echo "ERRORE: $REPO è privato. Con il piano gratuito GitHub protegge solo i repository pubblici." >&2
  exit 1
fi

# Role 5 is the repository admin. In a personal repository only the owner has it.
OWNER='[{"actor_id": 5, "actor_type": "RepositoryRole", "bypass_mode": "always"}]'

# Arguments: name, target, ref pattern, rules, who can bypass them.
ruleset() {
  local id
  id="$(gh api "repos/$REPO/rulesets" -q ".[] | select(.name == \"$1\") | .id")"
  gh api --method "$([[ -n "$id" ]] && echo PUT || echo POST)" "repos/$REPO/rulesets${id:+/$id}" \
    --silent --input - <<JSON
{
  "name": "$1", "target": "$2", "enforcement": "active", "bypass_actors": $5,
  "conditions": {"ref_name": {"include": ["$3"], "exclude": []}},
  "rules": $4
}
JSON
  echo "Attiva: $1"
}

ruleset "main: only the owner updates" branch "~DEFAULT_BRANCH" '[{"type": "update"}]' "$OWNER"
ruleset "main: no deletion or force push" branch "~DEFAULT_BRANCH" '[{"type": "deletion"}, {"type": "non_fast_forward"}]' '[]'
ruleset "release tags: owner only" tag "refs/tags/v*" '[{"type": "creation"}, {"type": "update"}, {"type": "deletion"}]' "$OWNER"

# Workflows of pull requests from outside wait for the owner's approval.
gh api --method PUT "repos/$REPO/actions/permissions/fork-pr-contributor-approval" \
  -f approval_policy=all_external_contributors --silent
gh api --method PUT "repos/$REPO/actions/permissions/workflow" \
  -f default_workflow_permissions=read -F can_approve_pull_request_reviews=false --silent
gh api --method PUT "repos/$REPO/private-vulnerability-reporting" --silent
gh api --method PATCH "repos/$REPO" --silent --input - <<'JSON'
{"security_and_analysis": {"secret_scanning": {"status": "enabled"}, "secret_scanning_push_protection": {"status": "enabled"}}}
JSON
echo "Attivi: approvazione dei workflow esterni, segnalazioni private, blocco dei segreti nei push."
