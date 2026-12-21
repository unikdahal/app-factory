# App factory

A starter for small Android apps built with Claude Code and GitHub Actions. Start with `docs/SETUP.md`.

| Step | Command | Who |
| --- | --- | --- |
| Pick | `/pick-idea` | You paste Play results, Claude scores |
| Build | `/build-app <slug>` | Claude, you review the pull request |
| Fix | `/fix-ci` | Claude |
| List | `/store-listing <slug>` | Claude, you take screenshots |
| Ship | `/ship-app <slug> closed-test` | Claude prepares, you submit |
| Review | `/weekly-review` | Both |

First thing after you push this repo: run `/build-app` on one app and get CI green. The Android build has never run yet. Only the logic tests, scripts and workflow syntax were tested before you got this.
