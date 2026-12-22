# App factory

Offline Android apps and games, built with coding agents and GitHub Actions. **The UI and UX must be the highest level possible:** the bar is in `docs/EXPERIENCE.md`. Set up once with `docs/SETUP.md`. To put a finished app on Google Play, follow `docs/PUBLISH.md`.

| Step | Command | Who |
| --- | --- | --- |
| Pick | `/pick-idea` | You paste Play results, Claude scores |
| Build | `/build-app <slug>` | Claude, you review the pull request |
| Phone run | Automatic in CI | An emulator plays `shots.txt`, takes the pictures and catches crashes |
| Fix | `/fix-ci` | Claude |
| List | `/store-listing <slug>` | Claude, screenshots included |
| Ship | `/ship-app <slug> closed-test` | Claude prepares, you submit |
| Review | `/weekly-review` | Both |

Tested on 22 Dec 2026: a test app made from the template passed lint, a debug build and a shrunk release build on GitHub Actions, in about five minutes. Not tested: the app on a phone, live ads, signing with a real key, and uploads to Google Play.
