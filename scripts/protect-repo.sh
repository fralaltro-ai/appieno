#!/usr/bin/env bash
# Applies every GitHub setting of this repository: who can change main and the release tags,
# merges, workflows, security features, the release environment, labels and public details.
# Change a setting here, not in the browser. Safe to run again.
# Needs a public repository (or GitHub Pro) and an authenticated gh. It never touches secrets.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."

REPO="$(gh repo view --json nameWithOwner -q .nameWithOwner)"
if [[ "$(gh repo view --json visibility -q .visibility)" != "PUBLIC" ]]; then
  echo "ERRORE: $REPO è privato. Con il piano gratuito GitHub protegge solo i repository pubblici." >&2
  exit 1
fi

# Sends the JSON read from standard input. Arguments: method, path.
send() { gh api --method "$1" "repos/$REPO$2" --silent --input -; }

# Role 5 is the repository admin. In a personal repository only the owner has it.
# "always" lets the owner break the rule on purpose; "exempt" does not apply it to the owner at all.
owner() { echo "[{\"actor_id\": 5, \"actor_type\": \"RepositoryRole\", \"bypass_mode\": \"$1\"}]"; }

# Arguments: name, target, ref pattern, rules, who can bypass them.
ruleset() {
  local id
  id="$(gh api "repos/$REPO/rulesets" -q ".[] | select(.name == \"$1\") | .id")"
  send "$([[ -n "$id" ]] && echo PUT || echo POST)" "/rulesets${id:+/$id}" <<JSON
{
  "name": "$1", "target": "$2", "enforcement": "active", "bypass_actors": $5,
  "conditions": {"ref_name": {"include": ["$3"], "exclude": []}},
  "rules": $4
}
JSON
  echo "Attiva: $1"
}

# 15368 is GitHub Actions: no other app can report these checks as passed.
REVIEWED='[
  {"type": "pull_request", "parameters": {
    "required_approving_review_count": 1, "require_code_owner_review": true,
    "dismiss_stale_reviews_on_push": true, "require_last_push_approval": false,
    "required_review_thread_resolution": true, "allowed_merge_methods": ["squash"]}},
  {"type": "required_status_checks", "parameters": {
    "strict_required_status_checks_policy": false, "do_not_enforce_on_create": false,
    "required_status_checks": [
      {"context": "verify", "integration_id": 15368},
      {"context": "dependency-review", "integration_id": 15368}]}}
]'
ruleset "main: only the owner updates" branch "~DEFAULT_BRANCH" '[{"type": "update"}]' "$(owner exempt)"
ruleset "main: approved pull request and green CI" branch "~DEFAULT_BRANCH" "$REVIEWED" "$(owner always)"
ruleset "main: no deletion or force push" branch "~DEFAULT_BRANCH" '[{"type": "deletion"}, {"type": "non_fast_forward"}]' '[]'
ruleset "release tags: owner only" tag "refs/tags/v*" '[{"type": "creation"}, {"type": "update"}, {"type": "deletion"}]' "$(owner always)"

# The title of a pull request becomes the commit, and bump-version.sh reads it.
# The description stays out: a line of the template could look like a breaking change.
send PATCH "" <<'JSON'
{
  "description": "Prezzi ufficiali dei carburanti in Italia, intorno a te o lungo il percorso. Official Italian fuel prices, around you or along a route. Free Android app, no account, ads or tracking.",
  "homepage": "https://github.com/fralaltro-ai/appieno/releases/latest",
  "pull_request_creation_policy": "all",
  "has_issues": true, "has_wiki": false, "has_projects": false,
  "allow_squash_merge": true, "allow_merge_commit": false, "allow_rebase_merge": false,
  "squash_merge_commit_title": "PR_TITLE", "squash_merge_commit_message": "COMMIT_MESSAGES",
  "delete_branch_on_merge": true, "allow_auto_merge": false,
  "security_and_analysis": {
    "secret_scanning": {"status": "enabled"},
    "secret_scanning_push_protection": {"status": "enabled"}
  }
}
JSON
send PUT "/topics" <<'JSON'
{"names": ["android", "kotlin", "jetpack-compose", "fuel-prices", "carburanti", "italy", "open-data", "openstreetmap", "maplibre", "osrm", "privacy", "foss"]}
JSON
gh repo edit "$REPO" --enable-discussions >/dev/null
echo "Attivi: pull request aperte a tutti, solo squash, Discussions, descrizione e topic."

gh label create needs-info --repo "$REPO" --force --color fbca04 --description "Waiting for details from the reporter"
gh label create upstream-data --repo "$REPO" --force --color c5def5 --description "Wrong in MIMIT or OpenStreetMap data, not in the app"
gh label create dependencies --repo "$REPO" --force --color 0366d6 --description "Library or GitHub Action update"

# Workflows of pull requests from outside wait for the owner's approval.
send PUT "/actions/permissions/fork-pr-contributor-approval" <<<'{"approval_policy": "all_external_contributors"}'
send PUT "/actions/permissions/workflow" <<<'{"default_workflow_permissions": "read", "can_approve_pull_request_reviews": false}'
send PUT "/actions/permissions" <<<'{"enabled": true, "allowed_actions": "selected", "sha_pinning_required": true}'
send PUT "/actions/permissions/selected-actions" <<<'{"github_owned_allowed": true, "verified_allowed": false, "patterns_allowed": ["gradle/actions/*"]}'
echo "Attivi: approvazione dei workflow esterni, sola lettura, action ammesse solo se fissate a uno SHA."

# The first call also turns on the dependency graph, which dependency-review needs.
gh api --method PUT "repos/$REPO/vulnerability-alerts" --silent
gh api --method PUT "repos/$REPO/automated-security-fixes" --silent
gh api --method PUT "repos/$REPO/private-vulnerability-reporting" --silent
echo "Attivi: avvisi e correzioni Dependabot, segnalazioni private, blocco dei segreti nei push."

# Only a job started by a release tag, and approved by the owner, can read the signing key.
OWNER_ID="$(gh api "repos/$REPO" -q .owner.id)"
send PUT "/environments/release" <<JSON
{
  "reviewers": [{"type": "User", "id": $OWNER_ID}], "prevent_self_review": false,
  "deployment_branch_policy": {"protected_branches": false, "custom_branch_policies": true}
}
JSON
POLICIES="repos/$REPO/environments/release/deployment-branch-policies"
if [[ -z "$(gh api "$POLICIES" -q '.branch_policies[] | select(.name == "v*" and .type == "tag") | .id')" ]]; then
  gh api --method POST "$POLICIES" -f name='v*' -f type=tag --silent
fi
echo "Attivo: environment release, solo da tag v* e con la tua approvazione."
