---
name: fix-ci
description: Fix a failed GitHub Actions build using the short error report. Use when CI is red.
argument-hint: "[run-id]"
---
1. Find the run: $ARGUMENTS, or `gh run list --branch "$(git branch --show-current)" --limit 1`.
2. The short report is an annotation on the failed job: `gh api repos/{owner}/{repo}/check-runs/<job-id>/annotations`. A failed phone run says which line of `shots.txt` stopped, and the branch `shots/<slug>` has `failed.png`.
   Or download it: `gh run download <run-id> --pattern 'errors-*' --dir /tmp/ci-errors`, then read those files.
   If there is none, use `gh run view <run-id> --log-failed > /tmp/ci.log` and `python3 scripts/ci_errors.py /tmp/ci.log`. Never print a full log.
3. Fix the first error first. Later ones are often its echo.
4. Don't silence lint, delete a test, loosen `check_app.py` or turn off shrinking to get green. If the rule itself is wrong, tell me.
5. After two failed fixes for the same error, stop. Tell me what you tried and what you think the cause is.
