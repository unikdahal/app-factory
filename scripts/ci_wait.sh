#!/usr/bin/env bash
# Wait for the newest CI run of a branch and print each job with its short error report.
# Usage: scripts/ci_wait.sh <branch> [minutes]
# It needs only the GitHub API, so it also works where logs and artifacts can't be downloaded.
set -euo pipefail
branch=${1:?branch} minutes=${2:-9}
repo=$(git config --get remote.origin.url | sed -E 's#(\.git)?$##; s#.*[:/]([^/]+/[^/]+)$#\1#')
head=$(git ls-remote origin "refs/heads/$branch" | cut -f1)
[[ -n $head ]] || { echo "No branch $branch on GitHub" >&2; exit 2; }
id='' status=none conclusion=none
for ((i = 0; i <= minutes * 2; i++)); do
  read -r id status conclusion < <(gh api "repos/$repo/actions/runs?branch=$branch&head_sha=$head&per_page=1" \
    --jq '.workflow_runs[0] // {} | "\(.id // "none") \(.status // "none") \(.conclusion // "none")"' 2>/dev/null || echo "none none none") || true
  [[ $status == completed ]] && break
  ((i < minutes * 2)) && sleep 30
done
echo "Run $id: $status, $conclusion (${head:0:7})"
[[ $id != none ]] || exit 2
gh api "repos/$repo/actions/runs/$id/jobs" --jq '.jobs[] | "\(.id) \(.status) \(.conclusion) \(.name)"' | while read -r job state result name; do
  echo "- $name: $state, $result"
  [[ $result == failure ]] && gh api "repos/$repo/check-runs/$job/annotations" \
    --jq '.[] | select(.annotation_level == "failure" and .title != "") | "  \(.title)\n\(.message)"' | cut -c1-600 || true
done
[[ $conclusion == success ]]
