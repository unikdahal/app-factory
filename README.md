# App factory

A starter for small Android apps built with Claude Code and GitHub Actions. Set up once with `docs/SETUP.md`. To put a finished app on Google Play, follow `docs/PUBLISH.md`.

| Step | Command | Who |
| --- | --- | --- |
| Pick | `/pick-idea` | You paste Play results, Claude scores |
| Build | `/build-app <slug>` | Claude, you review the pull request |
| Fix | `/fix-ci` | Claude |
| List | `/store-listing <slug>` | Claude, you take screenshots |
| Ship | `/ship-app <slug> closed-test` | Claude prepares, you submit |
| Review | `/weekly-review` | Both |

Tested on 22 Dec 2026: a test app made from the template passed lint, a debug build and a shrunk release build on GitHub Actions, in about five minutes. Not tested: the app on a phone, live ads, signing with a real key, and uploads to Google Play.
