---
name: ship-app
description: Prepare a closed test or production release and list the steps only I can do. Use when an app is ready to upload.
argument-hint: "<slug> <closed-test|production>"
disable-model-invocation: true
---
App and target: $ARGUMENTS. Follow `docs/PUBLISH.md` from step 6.

1. Run `scripts/check_app.py $0 --store`, and add `--live` for production. Stop if anything fails.
2. Check that CI is green on `main`.
3. Fill in the facts in `docs/CONSOLE.md`'s tables from `facts.md` on the branch `shots/$0` and from this app's code, and leave the answers empty. I answer and submit. You never submit a declaration.
4. For production on a personal account, sum up what `private/testing/$0.md` really says for the "Apply for production" questions. If that file is thin, say so. Don't fill the gap.
5. Give me the exact `gh workflow run release.yml` command, and wait for my yes before you run it.
6. Update `private/apps.csv` and SPEC.md's status line.
