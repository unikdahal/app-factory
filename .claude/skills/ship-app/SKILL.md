---
name: ship-app
description: Prepare a closed test or production release and list the steps only I can do. Use when an app is ready to upload.
argument-hint: "<slug> <closed-test|production>"
disable-model-invocation: true
---
App and target: $ARGUMENTS

1. Run `scripts/check_app.py $0 --store`, and add `--live` for production. Stop if anything fails.
2. Check that CI is green on `main`.
3. Draft answers for the Play Console forms from `docs/CONSOLE.md` and this app's code. I read them, correct them and submit them. You never submit a declaration.
4. For production on a personal account, draft the three "Apply for production" answers only from real entries in `private/testing/$0.md`. If that file is thin, say so. Don't fill the gap.
5. Give me the exact `gh workflow run release.yml` command, and wait for my yes before you run it.
6. Update `private/apps.csv` and SPEC.md's status line.
