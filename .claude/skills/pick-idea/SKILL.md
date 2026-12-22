---
name: pick-idea
description: Score app ideas against real Play Store results and write the winner's SPEC.md. Use when I ask what to build next.
argument-hint: "[idea or theme]"
disable-model-invocation: true
---
Goal: one app worth 10 hours, or an honest "none of these".

1. Read `private/apps.csv` and `docs/top-100/README.md`. Take $ARGUMENTS if I gave one, otherwise the next three unused ideas in its order.
2. For each idea, ask me to paste the top 5 Play results for two search phrases (name, installs, rating, last update, ads). Don't guess these numbers.
3. Score each 0 to 2, one line of reason each:
   - Demand: an app that does this job has 10K+ installs.
   - Gap: the top result is old, badly reviewed, or misses something I can name.
   - Money: users come from richer countries, or open the app every day.
   - Fit: works offline, no server, no special permission, and can meet `docs/EXPERIENCE.md`.
   - Different: does a job none of my apps does.
4. Under 7 of 10, or 0 on Demand or Different: say no.
5. For the winner, propose slug, package and name, wait for my yes, run `scripts/new-app.sh`, then fill in every TODO in SPEC.md. Mark guesses as guesses.
