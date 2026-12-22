---
name: build-app
description: Build or change one app from its SPEC.md, logic first, then screens. Use for any feature work inside apps/<slug>.
argument-hint: "<slug>"
---
App: $ARGUMENTS. Read `docs/EXPERIENCE.md`, then `apps/$0/SPEC.md`.

**The UI and UX must be the highest level possible.** Design the look, motion and sound before the first screen. An average interface is a failed build, even when CI is green.

1. If SPEC.md has a TODO, fill it in from `docs/PORTFOLIO.md` or `docs/top-100/`, and decide what is open. Ask me only for facts that you can't look up.
2. Say in five lines or fewer what you'll build, and start.
3. Write failing tests in `logic/` for each rule, including empty input, huge input, zero, wrong format, and a date in a leap year if dates matter.
4. Write the logic. Run `scripts/g.sh -PlogicOnly :apps:$0:logic:test` until it passes.
5. Build the whole experience, with as many screens as it needs. At least:
   - The main job works on first launch, in under 10 seconds, with no intro screens.
   - Something useful is saved, and can be shared or exported.
   - Every delete can be undone. Every empty state says what to do.
   - Text scales to 200%, touch targets are 48dp or larger, icons have descriptions, and it works in dark mode and landscape.
6. Give the app its own seed color, icon path and layout. It must not look like the template.
7. Write `shots.txt`: the main job first, believable data, one `restart`, at least four shots.
8. Commit on the branch `app/$0`, push, and open a draft pull request. Fix CI until it's green.
9. `git fetch origin shots/$0` and look at every picture, the `check-` ones too. Improve what is weak and push again. Stop when the bar in `docs/EXPERIENCE.md` is met, not at the first green run.
